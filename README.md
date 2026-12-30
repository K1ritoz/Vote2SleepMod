# Vote2SleepMod

[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3.0-blue.svg)](LICENSE.txt)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.17.1%20--%2026.1.2-orange.svg)](https://minecraft.net)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20NeoForge%20%7C%20Forge-brightgreen.svg)](#supported-versions)
[![Modrinth](https://img.shields.io/badge/Modrinth-Vote2Sleep-00AF5C?logo=modrinth&logoColor=white)](https://modrinth.com/mod/vote2sleep-mod)
[![GitHub Release](https://img.shields.io/github/v/release/K1ritoz/Vote2SleepMod?label=Release)](https://github.com/K1ritoz/Vote2SleepMod/releases)

**Vote2SleepMod** is a 100% server-side, cross-loader, multi-version sleep voting mod for Minecraft servers — bringing full feature parity with the [Vote2Sleep](https://github.com/K1ritoz/Vote2Sleep) plugin to **Fabric**, **NeoForge**, and **Forge** from **1.17.1 through 26.1.2**.

Vanilla clients can join without installing the mod.

## Supported Versions

27 production JARs are built from a single shared `:core` module + [Stonecutter](https://stonecutter.kikugie.dev/) adapter:

| Loader | Supported Minecraft Builds | Java |
| --- | --- | --- |
| **Fabric** *(also works on Quilt)* | `1.17.1`, `1.18.2`, `1.19.2`, `1.19.4`, `1.20.1`, `1.20.4`, `1.20.6`, `1.21.1`, `1.21.4`, `1.21.11`, `26.1.2` | 17 / 21 / 25 |
| **NeoForge** | `1.20.4`, `1.20.6`, `1.21.1`, `1.21.4`, `1.21.11`, `26.1.2` | 17 / 21 / 25 |
| **Forge** | `1.17.1`, `1.18.2`, `1.19.2`, `1.19.4`, `1.20.1`, `1.20.4`, `1.20.6`, `1.21.1`, `1.21.4`, `1.21.11` | 17 / 21 |

Each JAR is named `vote2sleep-<version>+<mc>-<loader>.jar` and declares compatible patch ranges in its metadata (`fabric.mod.json` / `META-INF/mods.toml` / `META-INF/neoforge.mods.toml`).

All **27 builds** are verified automatically on real dedicated servers (`-Dvote2sleep.selftest=true`) using [`scripts/verify-servers.ps1`](scripts/verify-servers.ps1) (27/27 passing).

## Installation

1. Download the matching `vote2sleep-<version>+<mc>-<loader>.jar` from [Modrinth](https://modrinth.com/mod/vote2sleep-mod) or [GitHub Releases](https://github.com/K1ritoz/Vote2SleepMod/releases).
2. Drop it into your server's `mods/` folder (**Fabric** servers also require [Fabric API](https://modrinth.com/mod/fabric-api)).
3. Start the server — `minecraft:overworld` is enabled out of the box and configs are generated in `config/vote2sleep/`. Vanilla clients do not need to install the mod.

## Features

- **100% server-side**: No client installation required
- **Night & storm voting**: Vote via beds or `/sleep` commands
- **Per-world settings**: `minecraft:overworld` is enabled automatically on first install; enable/disable worlds and override vote percentage in `config/vote2sleep/worlds.yml`
- **Rich displays**: BossBar progress, action bar, titles, sounds, particles, and clickable `/sleep` chat messages
- **Smooth dawn animation**: Tick-by-tick monotonic `fullTime` progression with `LINEAR`, `EASE_IN`, `EASE_OUT`, and `EASE_IN_OUT` easing
- **AFK, FakePlayer & vanish exclusion**: Detects Forge/NeoForge/Fabric `FakePlayer`, scoreboard tags (`NPC`, `vanished`, `afk`/`AFK`), **Melius Vanish** & **Vanishmod** APIs (reflection), plus internal inactivity timer refreshed by movement, chat, and commands
- **YAML configuration with auto-update**: Comments preserved, backups created only when updating (`config/vote2sleep/backups/`)
- **6 bundled languages**: `en`, `pt_br`, `de`, `es`, `fr`, `pl` (plus custom `messages_<lang>.yml` with English fallback)
- **Rich text formatting**: Legacy `&` / `§`, hex `&#RRGGBB`, MiniMessage tags (`<red>`, `<#RRGGBB>`, `<bold>`, `<gradient:#hex1:#hex2>...</gradient>`)
- **Optional SQLite stats**: Async skip & vote history (`config/vote2sleep/vote2sleep.db`) when SQLite JDBC is present on the server classpath
- **Permissions**:
  - Direct **LuckPerms** hook (Fabric, NeoForge, Forge) with safe retry if LuckPerms finishes booting later
  - **Fabric Permissions API v0** support (FTB Ranks, Player Roles, etc. on Fabric)
  - Native **Forge (`1.18.2+`) / NeoForge (`1.20.4+`) `PermissionAPI`** nodes registered via `PermissionGatherEvent.Nodes` (FTB Ranks, etc.)
  - Full permission hierarchy: `vote2sleep.use` (default `true`), `vote2sleep.exempt` (default `false`), `vote2sleep.admin` / `vote2sleep.*` grant all admin commands, explicit node negation takes precedence over wildcards, OP level 2+ fallback when no permission mod is installed
- **Developer API & events**: `PreSleepVoteEvent`, `SleepVoteEvent`, `SleepVoteRemovedEvent`, `PreNightSkipEvent`, `NightSkipEvent`

## Commands

Aliases: `/sleep`, `/v2s`, `/vote2sleep`, `/sleepvote`, `/nightskip`

| Command | Permission | Description |
| --- | --- | --- |
| `/sleep` / `/sleep vote` | `vote2sleep.use` | Vote to skip night or storm |
| `/sleep unvote` | `vote2sleep.use` | Remove your vote |
| `/sleep status [world]` | `vote2sleep.use` | Show current vote status |
| `/sleep help` | `vote2sleep.use` | Show help message |
| `/sleep enable [world]` | `vote2sleep.enable` | Enable Vote2Sleep in a world |
| `/sleep disable [world]` | `vote2sleep.disable` | Disable Vote2Sleep in a world |
| `/sleep reload` | `vote2sleep.reload` | Reload config, messages, and database |
| `/sleep stats` | `vote2sleep.stats` | Show mod stats and TPS |
| `/sleep debug [player]` | `vote2sleep.admin` | Inspect hooks, AFK, FakePlayer, vanish & vote state |
| `/sleep cancel [world]` | `vote2sleep.cancel` | Cancel active votes |
| `/sleep force [world]` | `vote2sleep.force` | Force skip night or storm |
| `/sleep config <setting> [value]` | `vote2sleep.config` | View or modify supported settings |
| `/sleep language <lang>` | `vote2sleep.admin` | Switch language (`en`, `pt_br`, `de`, `es`, `fr`, `pl`, or custom) |

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `vote2sleep.use` | `true` | Vote, unvote, check status/help, and trigger bed votes |
| `vote2sleep.exempt` | `false` | Excluded from the eligible voter count |
| `vote2sleep.enable` | OP 2+ | Enable Vote2Sleep in a world |
| `vote2sleep.disable` | OP 2+ | Disable Vote2Sleep in a world |
| `vote2sleep.reload` | OP 2+ | Reload configuration, messages, and database |
| `vote2sleep.stats` | OP 2+ | View mod statistics and TPS |
| `vote2sleep.cancel` | OP 2+ | Cancel active sleep votes |
| `vote2sleep.force` | OP 2+ | Force skip the night or storm |
| `vote2sleep.config` | OP 2+ | View or modify supported settings |
| `vote2sleep.admin` / `vote2sleep.*` | OP 2+ | Grants all admin commands (explicit child negation still overrides wildcards) |

## Configuration

Files are automatically generated in `config/vote2sleep/`:
- `config.yml` — Main settings (general, display, effects, dawn animation, AFK detection, advanced)
- `worlds.yml` — Per-world enablement and vote percentages (namespaced keys like `minecraft:overworld`)
- `messages_<lang>.yml` — Localized messages
- `backups/` — Automatic backups created only when schema updates occur

## Building from Source

Requirements: JDK 17, 21, and 25 (Gradle toolchains resolve them automatically if missing).

```bash
# Run pure Java core unit tests + build shaded core JAR
./gradlew :core:test :core:shadowJar

# Build a specific target
./gradlew :1.21.1-fabric:build
./gradlew :26.1.2-neoforge:build

# Collect all built production JARs into build/libs/
./gradlew :collectJars
```

> **Note:** On machines running Gradle with high parallelism, the very first artifact decompilation for `1.20.4-neoforge` is smoother with `--max-workers=4`.

## Automated Dedicated Server Verification

`scripts/verify-servers.ps1` downloads/caches official Fabric, NeoForge, and Forge dedicated server installers into `.test-servers/`, installs the actual production JARs from `build/libs/`, launches servers with `-Dvote2sleep.selftest=true --nogui`, validates runtime behavior and generated YAML files, and writes `build/reports/compatibility-matrix.md`.

```powershell
# Verify all built JARs (up to 6 servers concurrently)
./scripts/verify-servers.ps1 -MaxParallel 6

# Verify specific targets
./scripts/verify-servers.ps1 -Targets "1.21.1-fabric","26.1.2-neoforge"
```

## Architecture

- `:core` — Pure Java 17 engine (zero Minecraft dependencies), unit-tested with JUnit 5; SnakeYAML 2.3 is shaded & relocated to `com.github.k1ritoz.vote2sleep.lib.snakeyaml`.
- `src/` — Shared Stonecutter-preprocessed Minecraft server adapter + thin loader entrypoints (`Vote2SleepFabric`, `Vote2SleepNeoForge`, `Vote2SleepForge`).
- `versions/` — Per-target `gradle.properties` definitions for all 27 builds.
- `scripts/verify-servers.ps1` — Parallel dedicated-server self-test harness.

## License

Licensed under the [GNU General Public License v3.0](LICENSE.txt).
