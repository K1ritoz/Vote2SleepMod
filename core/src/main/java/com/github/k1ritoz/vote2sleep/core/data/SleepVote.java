package com.github.k1ritoz.vote2sleep.core.data;

import java.time.LocalDateTime;
import java.util.UUID;

public final class SleepVote {
    private final UUID playerUuid;
    private final String playerName;
    private final LocalDateTime timestamp;
    private final VotePosition position;

    public SleepVote(UUID playerUuid, String playerName, LocalDateTime timestamp, VotePosition position) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.timestamp = timestamp;
        this.position = position;
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public VotePosition getPosition() {
        return position;
    }
}
