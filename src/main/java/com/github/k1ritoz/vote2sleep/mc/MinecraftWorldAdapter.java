package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.spi.BossBarColor;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarStyle;
import com.github.k1ritoz.vote2sleep.core.spi.ModBossBar;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
//? if >=1.21.2 {
/*import net.minecraft.world.entity.EntitySpawnReason;*/
//?}

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MinecraftWorldAdapter implements ModWorld {
    private final ServerLevel level;
    private final String key;
    private final UUID stableId;

    public MinecraftWorldAdapter(ServerLevel level) {
        this.level = level;
        //? if >=1.21.11 {
        /*this.key = level.dimension().identifier().toString();*/
        //?} else {
        this.key = level.dimension().location().toString();
        //?}
        this.stableId = UUID.nameUUIDFromBytes(("vote2sleep:" + this.key).getBytes(StandardCharsets.UTF_8));
    }

    public ServerLevel handle() {
        return level;
    }

    @Override
    public String getKey() {
        return key;
    }

    @Override
    public UUID getId() {
        return stableId;
    }

    @Override
    public long getFullTime() {
        //? if >=26.1 {
        /*return level.dimensionType().defaultClock()
                .map(c -> level.clockManager().getTotalTicks(c))
                .orElse(0L);*/
        //?} else {
        return level.getDayTime();
        //?}
    }

    @Override
    public void setFullTime(long fullTime) {
        //? if >=26.1 {
        /*level.dimensionType().defaultClock()
                .ifPresent(c -> level.clockManager().setTotalTicks(c, fullTime));*/
        //?} else {
        level.setDayTime(fullTime);
        //?}
    }

    @Override
    public boolean isRaining() {
        return level.isRaining();
    }

    @Override
    public boolean isThundering() {
        return level.isThundering();
    }

    @Override
    public void clearWeather() {
        //? if >=26.1 {
        /*level.getServer().setWeatherParameters(6000, 0, false, false);*/
        //?} else {
        level.setWeatherParameters(6000, 0, false, false);
        //?}
    }

    @Override
    public List<ModPlayer> getPlayers() {
        List<ModPlayer> result = new ArrayList<>();
        for (ServerPlayer sp : level.players()) {
            result.add(new MinecraftPlayerAdapter(sp, this));
        }
        return result;
    }

    @Override
    public ModBossBar createBossBar(RichText title, BossBarColor color, BossBarStyle style) {
        return new MinecraftBossBarAdapter(title, color, style);
    }

    @Override
    public void spawnParticle(String particleId, double x, double y, double z,
                              int count, double dx, double dy, double dz, double speed) {
        ParticleOptions options = SoundAndParticleBridge.resolveParticle(particleId);
        if (options != null) {
            level.sendParticles(options, x, y, z, count, dx, dy, dz, speed);
        }
    }

    @Override
    public void strikeVisualLightning(double x, double y, double z) {
        //? if >=1.21.2 {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);*/
        //?} else {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        //?}
        if (bolt != null) {
            //? if >=1.21.5 {
            /*bolt.snapTo(x, y, z);*/
            //?} else {
            bolt.moveTo(x, y, z);
            //?}
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }
}
