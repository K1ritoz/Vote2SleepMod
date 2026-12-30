package com.github.k1ritoz.vote2sleep.core.api.events;

import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

import java.util.Collections;
import java.util.List;

public final class PreNightSkipEvent {
    private final ModWorld world;
    private final List<SleepVote> votes;
    private boolean cancelled;

    public PreNightSkipEvent(ModWorld world, List<SleepVote> votes) {
        this.world = world;
        this.votes = Collections.unmodifiableList(votes);
    }

    public ModWorld getWorld() { return world; }
    public List<SleepVote> getVotes() { return votes; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
}
