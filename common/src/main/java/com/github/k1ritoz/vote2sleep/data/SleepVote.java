package com.github.k1ritoz.vote2sleep.data;

import java.util.UUID;

public class SleepVote {
    private final UUID playerUuid;
    private final String playerName;
    private final long timestamp;
    private final double[] position; // [x, y, z]

    public SleepVote(UUID playerUuid, String playerName, long timestamp, double[] position) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.timestamp = timestamp;
        this.position = position.clone();
    }

    public UUID getPlayerUuid() { return playerUuid; }
    public String getPlayerName() { return playerName; }
    public long getTimestamp() { return timestamp; }
    public double[] getPosition() { return position.clone(); }
}