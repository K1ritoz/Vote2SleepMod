package com.github.k1ritoz.vote2sleep.events;

import com.github.k1ritoz.vote2sleep.data.SleepVote;

public class SleepVoteEvent {
    private final Object player;
    private final Object world;
    private final SleepVote vote;
    private boolean cancelled = false;

    public SleepVoteEvent(Object player, Object world, SleepVote vote) {
        this.player = player;
        this.world = world;
        this.vote = vote;
    }

    public Object getPlayer() { return player; }
    public Object getWorld() { return world; }
    public SleepVote getVote() { return vote; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
}