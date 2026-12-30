package com.github.k1ritoz.vote2sleep.core.api.events;

import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

public final class SleepVoteRemovedEvent {
    private final ModPlayer player;
    private final ModWorld world;
    private final SleepVote vote;

    public SleepVoteRemovedEvent(ModPlayer player, ModWorld world, SleepVote vote) {
        this.player = player;
        this.world = world;
        this.vote = vote;
    }

    public ModPlayer getPlayer() { return player; }
    public ModWorld getWorld() { return world; }
    public SleepVote getVote() { return vote; }
}
