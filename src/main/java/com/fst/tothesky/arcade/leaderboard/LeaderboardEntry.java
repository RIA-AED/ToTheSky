package com.fst.tothesky.arcade.leaderboard;

import java.util.UUID;

public record LeaderboardEntry(UUID playerId, String playerName, int value, int rank) {
}
