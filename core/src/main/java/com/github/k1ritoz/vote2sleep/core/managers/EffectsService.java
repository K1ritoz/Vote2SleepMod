package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.data.VotePosition;
import com.github.k1ritoz.vote2sleep.core.i18n.MessageManager;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

import java.util.List;

public final class EffectsService {
    private final ConfigManager config;
    private final MessageManager messages;
    private final ModHooks hooks;

    public EffectsService(ConfigManager config, MessageManager messages, ModHooks hooks) {
        this.config = config;
        this.messages = messages;
        this.hooks = hooks;
    }

    public void playVoteEffects(ModWorld world, ModPlayer voter) {
        if (config.areSoundsEnabled()) {
            String voteSound = config.getVoteSound();
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    p.playSound(voteSound, 1.0f, 1.0f);
                }
            }
        }
        if (config.areParticleEffectsEnabled() && voter.isOnline() && !isNpc(voter)) {
            world.spawnParticle("minecraft:happy_villager",
                    voter.getX(), voter.getY() + 1.0, voter.getZ(),
                    10, 0.5, 0.5, 0.5, 0.1);
        }
    }

    public void playSkipEffects(ModWorld world, List<SleepVote> votes, boolean wasNight) {
        if (config.areSoundsEnabled()) {
            String skipSound = config.getSkipSound();
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    p.playSound(skipSound, 1.0f, 1.0f);
                }
            }
        }

        if (config.areTitlesEnabled()) {
            int fadeIn = config.getTitleFadeIn();
            int stay = config.getTitleStay();
            int fadeOut = config.getTitleFadeOut();
            String titleKey = wasNight ? "skip-title" : "storm-skip-title";
            String subtitleKey = wasNight ? "skip-subtitle" : "storm-skip-subtitle";
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    messages.sendTitle(p, titleKey, subtitleKey, fadeIn, stay, fadeOut);
                }
            }
        }

        if (config.areParticleEffectsEnabled()) {
            for (SleepVote vote : votes) {
                VotePosition pos = vote.getPosition();
                if (pos != null && world.getKey().equals(pos.worldKey())) {
                    world.spawnParticle("minecraft:end_rod",
                            pos.x(), pos.y() + 2.0, pos.z(),
                            20, 1.0, 1.0, 1.0, 0.1);
                }
            }
        }

        if (config.isLightningOnSkipEnabled()) {
            double chance = config.getLightningChance();
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p) && Math.random() < chance) {
                    world.strikeVisualLightning(p.getX(), p.getY(), p.getZ());
                }
            }
        }
    }

    private boolean isNpc(ModPlayer player) {
        return config.shouldIgnoreNpcs() && hooks != null && hooks.isNpcOrFakePlayer(player);
    }
}
