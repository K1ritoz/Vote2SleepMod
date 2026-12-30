package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
//? if >=1.21.11 {
/*import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;*/
//?}
//? if <=1.18.2 {
/*import net.minecraft.Util;*/
//?}

import java.util.Locale;
import java.util.UUID;

public final class MinecraftPlayerAdapter implements ModPlayer {
    private final ServerPlayer player;
    private final ModWorld world;

    public MinecraftPlayerAdapter(ServerPlayer player) {
        this(player, new MinecraftWorldAdapter(resolveLevel(player)));
    }

    public MinecraftPlayerAdapter(ServerPlayer player, ModWorld world) {
        this.player = player;
        this.world = world;
    }

    public static ServerLevel resolveLevel(ServerPlayer player) {
        //? if >=1.21.6 {
        /*return player.level();*/
        //?} else if >=1.20 {
        return player.serverLevel();
        //?} else {
        /*return player.getLevel();*/
        //?}
    }

    public ServerPlayer handle() {
        return player;
    }

    @Override
    public UUID getUuid() {
        return player.getUUID();
    }

    @Override
    public String getName() {
        return player.getScoreboardName();
    }

    @Override
    public boolean isOnline() {
        return !player.hasDisconnected();
    }

    @Override
    public ModWorld getWorld() {
        return world;
    }

    @Override
    public String getGameModeName() {
        return player.gameMode.getGameModeForPlayer().getName().toUpperCase(Locale.ROOT);
    }

    @Override
    public double getX() {
        return player.getX();
    }

    @Override
    public double getY() {
        return player.getY();
    }

    @Override
    public double getZ() {
        return player.getZ();
    }

    @Override
    public float getYaw() {
        return player.getYRot();
    }

    @Override
    public float getPitch() {
        return player.getXRot();
    }

    @Override
    public boolean hasPermission(String permission) {
        return PermissionBridge.hasPlayerPermission(player, permission);
    }

    @Override
    public boolean hasTag(String tag) {
        //? if >=26.1 {
        /*return player.entityTags().contains(tag);*/
        //?} else {
        return player.getTags().contains(tag);
        //?}
    }

    @Override
    public void sendChat(RichText text) {
        //? if <=1.18.2 {
        /*player.sendMessage(TextComponentConverter.toComponent(text), Util.NIL_UUID);*/
        //?} else {
        player.sendSystemMessage(TextComponentConverter.toComponent(text));
        //?}
    }

    @Override
    public void sendActionBar(RichText text) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(TextComponentConverter.toComponent(text));*/
        //?} else {
        player.displayClientMessage(TextComponentConverter.toComponent(text), true);
        //?}
    }

    @Override
    public void sendTitle(RichText title, RichText subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeInTicks, stayTicks, fadeOutTicks));
        player.connection.send(new ClientboundSetTitleTextPacket(TextComponentConverter.toComponent(title)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(TextComponentConverter.toComponent(subtitle)));
    }

    @Override
    public void playSound(String soundId, float volume, float pitch) {
        SoundEvent sound = SoundAndParticleBridge.resolveSound(soundId);
        if (sound != null) {
            //? if >=1.21.11 {
            /*player.connection.send(new ClientboundSoundPacket(
                    Holder.direct(sound), SoundSource.MASTER,
                    player.getX(), player.getY(), player.getZ(), volume, pitch, 0L));*/
            //?} else {
            player.playNotifySound(sound, SoundSource.MASTER, volume, pitch);
            //?}
        }
    }

    @Override
    public void resetTimeSinceRest() {
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
    }

    @Override
    public void healFull() {
        player.setHealth(player.getMaxHealth());
    }

    @Override
    public void feedFull() {
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0f);
    }
}
