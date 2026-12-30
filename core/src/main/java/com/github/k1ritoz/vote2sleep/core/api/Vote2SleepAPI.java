package com.github.k1ritoz.vote2sleep.core.api;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.core.api.events.Vote2SleepEventBus;
import com.github.k1ritoz.vote2sleep.core.spi.ModCommandSender;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

public final class Vote2SleepAPI {
    private final Vote2SleepCore core;

    public Vote2SleepAPI(Vote2SleepCore core) {
        this.core = core;
    }

    public boolean hasPlayerVoted(ModPlayer player) {
        return core.getVoteService().hasPlayerVoted(player);
    }

    public int getCurrentVotes(ModWorld world) {
        return core.getVoteService().getCurrentVotes(world);
    }

    public int getRequiredVotes(ModWorld world) {
        return core.getVoteService().getRequiredVotes(world);
    }

    public double getVoteProgress(ModWorld world) {
        int required = getRequiredVotes(world);
        if (required <= 0) {
            return 0.0;
        }
        return Math.min(1.0, (double) getCurrentVotes(world) / required);
    }

    public boolean canSleep(ModWorld world) {
        return core.getVoteService().canSleep(world);
    }

    public boolean isPlayerAfk(ModPlayer player) {
        return core.getVoteService().isPlayerAfk(player);
    }

    public boolean isWorldEnabled(ModWorld world) {
        return core.getConfigManager().isWorldEnabled(world.getKey());
    }

    public void startSleepVote(ModPlayer player) {
        core.getVoteService().startSleepVote(player);
    }

    public void removeSleepVote(ModPlayer player) {
        core.getVoteService().removeSleepVote(player);
    }

    public void clearVotes(ModWorld world) {
        core.getVoteService().clearVotes(world);
    }

    public void forceSkip(ModWorld world, ModCommandSender sender) {
        core.getVoteService().forceSkip(world, sender);
    }

    public Vote2SleepEventBus getEventBus() {
        return core.getEventBus();
    }
}
