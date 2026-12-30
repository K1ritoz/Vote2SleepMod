package com.github.k1ritoz.vote2sleep.core.data;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldVoteState {
    private final String worldKey;
    private final UUID worldId;
    private final Map<UUID, SleepVote> votes = new ConcurrentHashMap<>();

    public WorldVoteState(String worldKey, UUID worldId) {
        this.worldKey = worldKey;
        this.worldId = worldId;
    }

    public String getWorldKey() {
        return worldKey;
    }

    public UUID getWorldId() {
        return worldId;
    }

    public void addVote(SleepVote vote) {
        votes.put(vote.getPlayerUuid(), vote);
    }

    public SleepVote getVote(UUID playerUuid) {
        return votes.get(playerUuid);
    }

    public SleepVote removeVote(UUID playerUuid) {
        return votes.remove(playerUuid);
    }

    public boolean hasPlayerVoted(UUID playerUuid) {
        return votes.containsKey(playerUuid);
    }

    public Collection<SleepVote> getVotes() {
        return Collections.unmodifiableCollection(votes.values());
    }

    public boolean isEmpty() {
        return votes.isEmpty();
    }

    public int size() {
        return votes.size();
    }

    public void clear() {
        votes.clear();
    }
}
