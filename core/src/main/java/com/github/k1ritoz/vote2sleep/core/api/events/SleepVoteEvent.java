package com.github.k1ritoz.vote2sleep.core.api.events;

import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

public final class SleepVoteEvent {
    private final ModPlayer player;
    private final ModWorld world;
    private final SleepVote vote;
    private final int currentVotes;

    public SleepVoteEvent(ModPlayer player, ModWorld world, SleepVote vote, int currentVotes) {
        this.player = player;
        this.world = world;
        this.vote = vote;
        this.currentVotes = currentVotes;
    }

    public ModPlayer getPlayer() { return player; }
    public ModWorld getWorld() { return world; }
    public SleepVote getVote() { return vote; }
    public int getCurrentVotes() { return currentVotes; }
}
