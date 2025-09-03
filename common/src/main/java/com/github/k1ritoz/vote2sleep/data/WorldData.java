package com.github.k1ritoz.vote2sleep.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WorldData {
    private final Map<UUID, SleepVote> votes = new ConcurrentHashMap<>();
    private long lastSkipTime = 0;

    public void addVote(SleepVote vote) {
        votes.put(vote.getPlayerUuid(), vote);
    }

    public void removeVote(UUID playerUuid) {
        votes.remove(playerUuid);
    }

    public boolean hasPlayerVoted(UUID playerUuid) {
        return votes.containsKey(playerUuid);
    }

    public SleepVote getVote(UUID playerUuid) {
        return votes.get(playerUuid);
    }

    public Map<UUID, SleepVote> getVotes() {
        return new ConcurrentHashMap<>(votes);
    }

    public int getVoteCount() {
        return votes.size();
    }

    public void clearVotes() {
        votes.clear();
    }

    public long getLastSkipTime() { return lastSkipTime; }
    public void setLastSkipTime(long lastSkipTime) { this.lastSkipTime = lastSkipTime; }
}