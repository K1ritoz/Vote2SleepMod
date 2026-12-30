package com.github.k1ritoz.vote2sleep.core.api.events;

import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

import java.util.Collections;
import java.util.List;

public final class NightSkipEvent {
    private final ModWorld world;
    private final List<SleepVote> votes;

    public NightSkipEvent(ModWorld world, List<SleepVote> votes) {
        this.world = world;
        this.votes = Collections.unmodifiableList(votes);
    }

    public ModWorld getWorld() { return world; }
    public List<SleepVote> getVotes() { return votes; }
}
