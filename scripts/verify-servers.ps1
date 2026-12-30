param(
    [string[]]$Targets = @(),
    [int]$TimeoutSeconds = 180,
    [int]$MaxParallel = 6,
    [string]$ReportPath = "build/reports/compatibility-matrix.md",
    [switch]$KeepWorlds
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $RepoRoot

function Read-Properties([string]$Path) {
    $props = @{}
    foreach ($line in Get-Content $Path) {
        $t = $line.Trim()
        if ($t -eq "" -or $t.StartsWith("#")) { continue }
        $idx = $t.IndexOf("=")
        if ($idx -gt 0) {
            $props[$t.Substring(0, $idx).Trim()] = $t.Substring($idx + 1).Trim()
        }
    }
    return $props
}

$rootProps = Read-Properties (Join-Path $RepoRoot "gradle.properties")
$modVersion = $rootProps["mod_version"]

if ($Targets.Count -gt 0) {
    $Targets = $Targets | ForEach-Object { $_ -split "," } | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne "" }
}
if ($Targets.Count -eq 0) {
    $Targets = Get-ChildItem (Join-Path $RepoRoot "build\libs") -Filter "vote2sleep-*.jar" -ErrorAction SilentlyContinue |
        ForEach-Object {
            if ($_.Name -match '^vote2sleep-[^+]+?\+(.+)\.jar$') { $Matches[1] }
        } | Sort-Object
}

if ($Targets.Count -eq 0) {
    throw "No targets specified and no JARs found in build/libs/."
}

# Pre-fetch Fabric stable installer version once before spawning parallel runspaces
$fabricInstallerMeta = $null
if ($Targets | Where-Object { $_ -like "*-fabric" }) {
    $installers = Invoke-RestMethod "https://meta.fabricmc.net/v2/versions/installer"
    $fabricInstallerMeta = ($installers | Where-Object { $_.stable } | Select-Object -First 1).version
}

$effectiveParallel = [Math]::Max(1, [Math]::Min($MaxParallel, $Targets.Count))
Write-Host "Running automated server verification for $($Targets.Count) targets (MaxParallel=$effectiveParallel, Timeout=${TimeoutSeconds}s)..." -ForegroundColor Cyan

$workerScript = {
    param(
        [string]$Target,
        [string]$RepoRoot,
        [string]$ModVersion,
        [int]$TimeoutSeconds,
        [bool]$KeepWorlds,
        [string]$FabricInstallerMeta
    )

    $ErrorActionPreference = "Stop"

    function Get-JavaExe([int]$Version) {
        foreach ($envName in @("JAVA_HOME_${Version}_X64", "JAVA_HOME_${Version}_ARM64", "JDK_${Version}_HOME", "JAVA_${Version}_HOME")) {
            $envDir = [Environment]::GetEnvironmentVariable($envName)
            if ($envDir) {
                $envExe = Join-Path $envDir "bin\java.exe"
                if (Test-Path $envExe) { return $envExe }
            }
        }
        $candidates = @{
            17 = @("C:\Program Files\Java\jdk-17\bin\java.exe")
            21 = @("C:\Program Files\Java\jdk-21.0.12.1\bin\java.exe")
            25 = @("C:\Program Files\Java\jdk-25.0.5.1\bin\java.exe")
        }
        foreach ($p in $candidates[$Version]) {
            if (Test-Path $p) { return $p }
        }
        $hostedCache = "C:\hostedtoolcache\windows\Java_Temurin-Hotspot_jdk"
        if (Test-Path $hostedCache) {
            $foundHosted = Get-ChildItem $hostedCache -Directory -ErrorAction SilentlyContinue |
                Where-Object { $_.Name -match "^$Version(\.|$)" } |
                Sort-Object Name -Descending |
                ForEach-Object { Join-Path $_.FullName "x64\bin\java.exe" } |
                Where-Object { Test-Path $_ } |
                Select-Object -First 1
            if ($foundHosted) { return $foundHosted }
        }
        $found = Get-ChildItem "C:\Program Files\Java","C:\Program Files\Eclipse Adoptium","$env:USERPROFILE\.jdks" -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -match "(^|[-_])$Version([\.-]|$)" } |
            ForEach-Object { Join-Path $_.FullName "bin\java.exe" } |
            Where-Object { Test-Path $_ } |
            Select-Object -First 1
        if ($found) { return $found }
        if ($env:JAVA_HOME) {
            $fallback = Join-Path $env:JAVA_HOME "bin\java.exe"
            if (Test-Path $fallback) { return $fallback }
        }
        throw "JDK $Version not found on this machine."
    }

    function Read-Props([string]$Path) {
        $props = @{}
        foreach ($line in Get-Content $Path) {
            $t = $line.Trim()
            if ($t -eq "" -or $t.StartsWith("#")) { continue }
            $idx = $t.IndexOf("=")
            if ($idx -gt 0) {
                $props[$t.Substring(0, $idx).Trim()] = $t.Substring($idx + 1).Trim()
            }
        }
        return $props
    }

    function Download-File([string]$Url, [string]$OutFile) {
        if (Test-Path $OutFile) { return }
        $dir = Split-Path -Parent $OutFile
        if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
        $tmp = "$OutFile.tmp.$PID"
        Invoke-WebRequest -Uri $Url -OutFile $tmp -UseBasicParsing
        Move-Item -Force $tmp $OutFile
    }

    function Invoke-ProcessWithTimeout {
        param(
            [string]$Exe,
            [string[]]$Arguments,
            [string]$WorkingDir,
            [string]$LogFile,
            [int]$TimeoutSec
        )
        $psi = New-Object System.Diagnostics.ProcessStartInfo
        $psi.FileName = $Exe
        $psi.Arguments = ($Arguments | ForEach-Object { if ($_ -match '\s') { "`"$_`"" } else { $_ } }) -join " "
        $psi.WorkingDirectory = $WorkingDir
        $psi.UseShellExecute = $false
        $psi.RedirectStandardOutput = $true
        $psi.RedirectStandardError = $true
        $psi.RedirectStandardInput = $true
        $psi.CreateNoWindow = $true

        $proc = New-Object System.Diagnostics.Process
        $proc.StartInfo = $psi

        $outLog = "$LogFile.out"
        $errLog = "$LogFile.err"
        $outTask = $null
        $errTask = $null
        try {
            [void]$proc.Start()
            $outStream = [System.IO.StreamWriter]::new($outLog, $false, [System.Text.Encoding]::UTF8)
            $errStream = [System.IO.StreamWriter]::new($errLog, $false, [System.Text.Encoding]::UTF8)
            $outTask = $proc.StandardOutput.BaseStream.CopyToAsync($outStream.BaseStream)
            $errTask = $proc.StandardError.BaseStream.CopyToAsync($errStream.BaseStream)

            $finished = $proc.WaitForExit($TimeoutSec * 1000)
            if (-not $finished) {
                try { $proc.StandardInput.WriteLine("stop") } catch {}
                if (-not $proc.WaitForExit(10000)) {
                    try { $proc.Kill() } catch {}
                }
            } else {
                $proc.WaitForExit()
            }

            if ($outTask) { $null = $outTask.Wait(5000) }
            if ($errTask) { $null = $errTask.Wait(5000) }
            $outStream.Dispose()
            $errStream.Dispose()

            $combined = ""
            if (Test-Path $outLog) { $combined += [System.IO.File]::ReadAllText($outLog, [System.Text.Encoding]::UTF8) }
            if (Test-Path $errLog) {
                $errText = [System.IO.File]::ReadAllText($errLog, [System.Text.Encoding]::UTF8)
                if ($errText.Length -gt 0) {
                    $combined += "`n--- STDERR ---`n" + $errText
                }
            }
            [System.IO.File]::WriteAllText($LogFile, $combined, [System.Text.Encoding]::UTF8)
            Remove-Item -Force -ErrorAction SilentlyContinue $outLog, $errLog

            return @{
                TimedOut = (-not $finished)
                ExitCode = if ($finished) { $proc.ExitCode } else { -1 }
                Output = $combined
            }
        } finally {
            if ($null -ne $proc) { $proc.Dispose() }
        }
    }

    $stopwatch = [System.Diagnostics.Stopwatch]::StartNew()
    $propsPath = Join-Path $RepoRoot "versions\$Target\gradle.properties"
    if (-not (Test-Path $propsPath)) {
        return [PSCustomObject]@{
            Target = $Target; MC = "?"; Loader = "?"; Java = "?"; JarSize = "-"
            Build = "MISSING"; ServerTest = "SKIP"; Duration = "0s"; Notes = "Missing gradle.properties"
        }
    }

    $props = Read-Props $propsPath
    $mc = $props["mc_version"]
    $loader = $props["loader"]
    $javaVer = [int]$props["java_version"]
    $javaExe = Get-JavaExe $javaVer

    $jarPath = Join-Path $RepoRoot "build\libs\vote2sleep-$ModVersion+$mc-$loader.jar"
    if (-not (Test-Path $jarPath)) {
        return [PSCustomObject]@{
            Target = $Target; MC = $mc; Loader = $loader; Java = $javaVer; JarSize = "-"
            Build = "FAIL"; ServerTest = "SKIP"; Duration = "0s"; Notes = "JAR not found in build/libs/"
        }
    }

    $jarSizeKb = "{0:N0} KB" -f ((Get-Item $jarPath).Length / 1KB)
    $serverDir = Join-Path $RepoRoot ".test-servers\$Target"
    $modsDir = Join-Path $serverDir "mods"
    New-Item -ItemType Directory -Force -Path $modsDir | Out-Null

    Get-ChildItem $modsDir -Filter "vote2sleep-*.jar" -ErrorAction SilentlyContinue | Remove-Item -Force
    Copy-Item $jarPath -Destination $modsDir -Force
    $cfgDir = Join-Path $serverDir "config\vote2sleep"
    if (Test-Path $cfgDir) { Remove-Item -Recurse -Force $cfgDir }
    if (-not $KeepWorlds) {
        $worldDir = Join-Path $serverDir "world"
        if (Test-Path $worldDir) { Remove-Item -Recurse -Force $worldDir }
    }

    Set-Content -Path (Join-Path $serverDir "eula.txt") -Value "eula=true" -Encoding ASCII
    @"
server-port=0
online-mode=false
level-type=minecraft\:flat
spawn-protection=0
max-tick-time=-1
view-distance=2
simulation-distance=2
motd=Vote2Sleep SelfTest
generate-structures=false
allow-nether=false
"@ | Set-Content -Path (Join-Path $serverDir "server.properties") -Encoding ASCII

    $launchArgs = @()
    $setupError = $null
    try {
        if ($loader -eq "fabric") {
            $flVer = $props["fabric_loader_version"]
            $serverJar = Join-Path $serverDir "fabric-server.jar"
            $url = "https://meta.fabricmc.net/v2/versions/loader/$mc/$flVer/$FabricInstallerMeta/server/jar"
            Download-File $url $serverJar

            $fapiVer = $props["fabric_api_version"]
            $fapiJar = Join-Path $modsDir "fabric-api-$fapiVer.jar"
            if ((Test-Path $fapiJar) -and ((Get-Item $fapiJar).Length -lt 100KB)) {
                Remove-Item -Force $fapiJar
            }
            if (-not (Test-Path $fapiJar)) {
                $fapiUrl = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$fapiVer/fabric-api-$fapiVer.jar"
                Download-File $fapiUrl $fapiJar
                if ((Get-Item $fapiJar).Length -lt 100KB) {
                    Remove-Item -Force $fapiJar
                    $mrVersions = Invoke-RestMethod "https://api.modrinth.com/v2/project/fabric-api/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22$mc%22%5D"
                    $mrFile = ($mrVersions | Select-Object -First 1).files | Where-Object { $_.primary } | Select-Object -First 1
                    if (-not $mrFile) { $mrFile = ($mrVersions | Select-Object -First 1).files[0] }
                    Download-File $mrFile.url $fapiJar
                }
            }

            $launchArgs = @("-Xmx1024M", "-Dvote2sleep.selftest=true", "-jar", "fabric-server.jar", "--nogui")
        }
        elseif ($loader -eq "neoforge") {
            $nfVer = $props["neoforge_version"]
            $winArgs = Join-Path $serverDir "libraries\net\neoforged\neoforge\$nfVer\win_args.txt"
            if (-not (Test-Path $winArgs)) {
                $installer = Join-Path $serverDir "neoforge-installer.jar"
                Download-File "https://maven.neoforged.net/releases/net/neoforged/neoforge/$nfVer/neoforge-$nfVer-installer.jar" $installer
                $instLog = Join-Path $serverDir "install.log"
                $inst = Invoke-ProcessWithTimeout -Exe $javaExe -Arguments @("-jar", "neoforge-installer.jar", "--installServer") -WorkingDir $serverDir -LogFile $instLog -TimeoutSec 240
                if ($inst.ExitCode -ne 0 -or -not (Test-Path $winArgs)) {
                    throw "NeoForge installer failed (exit=$($inst.ExitCode)). See $instLog"
                }
            }
            $launchArgs = @("-Xmx1024M", "-Dvote2sleep.selftest=true", "@libraries/net/neoforged/neoforge/$nfVer/win_args.txt", "--nogui")
        }
        elseif ($loader -eq "forge") {
            $fgVer = $props["forge_version"]
            $fullVer = "$mc-$fgVer"
            $winArgs = Join-Path $serverDir "libraries\net\minecraftforge\forge\$fullVer\win_args.txt"
            $legacyJar = Join-Path $serverDir "forge-$fullVer.jar"
            if (-not (Test-Path $winArgs) -and -not (Test-Path $legacyJar)) {
                $installer = Join-Path $serverDir "forge-installer.jar"
                Download-File "https://maven.minecraftforge.net/net/minecraftforge/forge/$fullVer/forge-$fullVer-installer.jar" $installer
                $instLog = Join-Path $serverDir "install.log"
                $inst = Invoke-ProcessWithTimeout -Exe $javaExe -Arguments @("-jar", "forge-installer.jar", "--installServer") -WorkingDir $serverDir -LogFile $instLog -TimeoutSec 240
                if ($inst.ExitCode -ne 0) {
                    throw "Forge installer failed (exit=$($inst.ExitCode)). See $instLog"
                }
            }
            if (Test-Path $winArgs) {
                $launchArgs = @("-Xmx1024M", "-Dvote2sleep.selftest=true", "@libraries/net/minecraftforge/forge/$fullVer/win_args.txt", "--nogui")
            } elseif (Test-Path $legacyJar) {
                $launchArgs = @("-Xmx1024M", "-Dvote2sleep.selftest=true", "-jar", "forge-$fullVer.jar", "--nogui")
            } else {
                throw "Could not locate Forge server launcher after install."
            }
        }
    } catch {
        $setupError = $_.Exception.Message
    }

    if ($setupError) {
        $stopwatch.Stop()
        return [PSCustomObject]@{
            Target = $Target; MC = $mc; Loader = $loader; Java = $javaVer; JarSize = $jarSizeKb
            Build = "PASS"; ServerTest = "FAIL"; Duration = "$([int]$stopwatch.Elapsed.TotalSeconds)s"; Notes = $setupError
        }
    }

    $logFile = Join-Path $serverDir "selftest.log"
    $run = Invoke-ProcessWithTimeout -Exe $javaExe -Arguments $launchArgs -WorkingDir $serverDir -LogFile $logFile -TimeoutSec $TimeoutSeconds
    $stopwatch.Stop()
    $dur = "$([int]$stopwatch.Elapsed.TotalSeconds)s"

    $logText = if (Test-Path $logFile) { [System.IO.File]::ReadAllText($logFile, [System.Text.Encoding]::UTF8) } else { "" }
    $passedMarker = $logText -match "\[Vote2Sleep SelfTest\] ALL CHECKS PASSED"
    $filteredLog = ($logText -split '\r?\n' | Where-Object { $_ -notmatch 'io\.netty\.channel\.(kqueue|epoll)\.Native' }) -join "`n"
    $fatalMatch = [regex]::Match($filteredLog, "(NoSuchMethodError|NoClassDefFoundError|AbstractMethodError|LinkageError|\[Vote2Sleep SelfTest\] FAILED[^\r\n]*|MixinApplyError|Failed to load mod[^\r\n]*)")
    $cfgOk = (Test-Path (Join-Path $cfgDir "config.yml")) -and (Test-Path (Join-Path $cfgDir "worlds.yml")) -and (Test-Path (Join-Path $cfgDir "messages_en.yml")) -and (Test-Path (Join-Path $cfgDir "messages_pt_br.yml"))

    $notes = @()
    if ($run.TimedOut) { $notes += "TIMEOUT" }
    if ($fatalMatch.Success) { $notes += $fatalMatch.Value }
    if (-not $passedMarker) { $notes += "Missing SelfTest PASS marker" }
    if (-not $cfgOk) { $notes += "Missing generated YAML configs" }
    if ($run.ExitCode -ne 0 -and -not $run.TimedOut) { $notes += "ExitCode=$($run.ExitCode)" }

    $status = if ($passedMarker -and $cfgOk -and -not $fatalMatch.Success -and -not $run.TimedOut -and $run.ExitCode -eq 0) { "PASS" } else { "FAIL" }
    return [PSCustomObject]@{
        Target = $Target; MC = $mc; Loader = $loader; Java = $javaVer; JarSize = $jarSizeKb
        Build = "PASS"; ServerTest = $status; Duration = $dur; Notes = if ($notes.Count -eq 0) { "All checks passed" } else { $notes -join "; " }
    }
}

$pool = [runspacefactory]::CreateRunspacePool(1, $effectiveParallel)
$pool.Open()
$jobs = @()
$results = @()

try {
    foreach ($t in $Targets) {
        $ps = [powershell]::Create()
        $ps.RunspacePool = $pool
        $null = $ps.AddScript($workerScript).
            AddArgument($t).
            AddArgument($RepoRoot).
            AddArgument($modVersion).
            AddArgument($TimeoutSeconds).
            AddArgument([bool]$KeepWorlds).
            AddArgument($fabricInstallerMeta)
        $jobs += [PSCustomObject]@{ Target = $t; Pipe = $ps; Handle = $ps.BeginInvoke() }
    }

    $pending = [System.Collections.Generic.List[object]]::new()
    foreach ($j in $jobs) { $pending.Add($j) }

    while ($pending.Count -gt 0) {
        $completed = @()
        foreach ($j in $pending) {
            if ($j.Handle.IsCompleted) {
                $completed += $j
            }
        }
        if ($completed.Count -eq 0) {
            Start-Sleep -Milliseconds 300
            continue
        }
        foreach ($j in $completed) {
            $null = $pending.Remove($j)
            try {
                $res = $j.Pipe.EndInvoke($j.Handle)
                foreach ($r in $res) {
                    $results += $r
                    $color = if ($r.ServerTest -eq "PASS") { "Green" } else { "Red" }
                    Write-Host ("  [{0,2}/{1}] {2,-18} {3,-4} ({4,4}) {5}" -f $results.Count, $Targets.Count, $r.Target, $r.ServerTest, $r.Duration, $r.Notes) -ForegroundColor $color
                }
            } catch {
                $errMsg = $_.Exception.Message
                $r = [PSCustomObject]@{
                    Target = $j.Target; MC = "?"; Loader = "?"; Java = "?"; JarSize = "-"
                    Build = "PASS"; ServerTest = "FAIL"; Duration = "?"; Notes = "Worker error: $errMsg"
                }
                $results += $r
                Write-Host ("  [{0,2}/{1}] {2,-18} FAIL {3}" -f $results.Count, $Targets.Count, $j.Target, $errMsg) -ForegroundColor Red
            } finally {
                $j.Pipe.Dispose()
            }
        }
    }
} finally {
    $pool.Close()
    $pool.Dispose()
}

$results = $results | Sort-Object Target

$reportDir = Split-Path -Parent (Join-Path $RepoRoot $ReportPath)
if (-not (Test-Path $reportDir)) { New-Item -ItemType Directory -Force -Path $reportDir | Out-Null }

$md = [System.Text.StringBuilder]::new()
$null = $md.AppendLine("# Vote2SleepMod Compatibility & Verification Matrix")
$null = $md.AppendLine("")
$null = $md.AppendLine("Generated: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')")
$null = $md.AppendLine("")
$null = $md.AppendLine("| Target | MC Version | Loader | Java | JAR Size | Build | Server Boot + SelfTest | Duration | Notes |")
$null = $md.AppendLine("| --- | --- | --- | --- | --- | --- | --- | --- | --- |")
foreach ($r in $results) {
    $safeNotes = ($r.Notes -replace '\|', '\\|' -replace '\r?\n', ' ').Trim()
    $null = $md.AppendLine("| ``$($r.Target)`` | ``$($r.MC)`` | $($r.Loader) | $($r.Java) | $($r.JarSize) | $($r.Build) | $($r.ServerTest) | $($r.Duration) | $safeNotes |")
}
Set-Content -Path (Join-Path $RepoRoot $ReportPath) -Value $md.ToString() -Encoding UTF8

$passed = @($results | Where-Object { $_.ServerTest -eq "PASS" }).Count
$failed = @($results | Where-Object { $_.ServerTest -eq "FAIL" }).Count
Write-Host ""
Write-Host "Summary: $passed PASS, $failed FAIL (report: $ReportPath)" -ForegroundColor $(if ($failed -eq 0) { "Green" } else { "Yellow" })
if ($failed -gt 0) { exit 1 }
