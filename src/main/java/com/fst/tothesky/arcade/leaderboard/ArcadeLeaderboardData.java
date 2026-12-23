package com.fst.tothesky.arcade.leaderboard;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-wide arcade records, stored once in the overworld data directory. */
public final class ArcadeLeaderboardData extends SavedData {
    public static final String DATA_NAME = "tothesky_arcade_leaderboards";
    private final Map<ArcadeGameId, Map<UUID, ScoreRecord>> records = new HashMap<>();

    private record ScoreRecord(String name, int value) { }

    public static ArcadeLeaderboardData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                ArcadeLeaderboardData::load, ArcadeLeaderboardData::new, DATA_NAME);
    }

    private static ArcadeLeaderboardData load(CompoundTag tag) {
        ArcadeLeaderboardData data = new ArcadeLeaderboardData();
        ListTag games = tag.getList("games", Tag.TAG_COMPOUND);
        for (int i = 0; i < games.size(); i++) {
            CompoundTag gameTag = games.getCompound(i);
            ArcadeGameId game = ArcadeGameId.byKey(gameTag.getString("id"));
            if (game == null) continue;
            Map<UUID, ScoreRecord> gameRecords = data.records.computeIfAbsent(game, ignored -> new HashMap<>());
            ListTag entries = gameTag.getList("entries", Tag.TAG_COMPOUND);
            for (int j = 0; j < entries.size(); j++) {
                CompoundTag entry = entries.getCompound(j);
                try {
                    UUID player = entry.getUUID("player");
                    int value = entry.getInt("value");
                    String name = entry.getString("name");
                    if (value >= 0 && !name.isBlank()) gameRecords.put(player, new ScoreRecord(name, value));
                } catch (IllegalArgumentException ignored) { }
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag games = new ListTag();
        for (ArcadeGameId game : ArcadeGameId.values()) {
            Map<UUID, ScoreRecord> gameRecords = records.get(game);
            if (gameRecords == null || gameRecords.isEmpty()) continue;
            CompoundTag gameTag = new CompoundTag();
            gameTag.putString("id", game.key());
            ListTag entries = new ListTag();
            for (Map.Entry<UUID, ScoreRecord> record : gameRecords.entrySet()) {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("player", record.getKey());
                entry.putString("name", record.getValue().name());
                entry.putInt("value", record.getValue().value());
                entries.add(entry);
            }
            gameTag.put("entries", entries);
            games.add(gameTag);
        }
        tag.put("games", games);
        return tag;
    }

    /** Records a personal best and returns that player's rank for the submitted score. */
    public int record(ArcadeGameId game, UUID playerId, String playerName, int value) {
        Map<UUID, ScoreRecord> gameRecords = records.computeIfAbsent(game, ignored -> new HashMap<>());
        ScoreRecord previous = gameRecords.get(playerId);
        boolean improvement = previous == null || better(game, value, previous.value());
        if (improvement || !previous.name().equals(playerName)) {
            gameRecords.put(playerId, new ScoreRecord(playerName,
                    improvement ? value : previous.value()));
            setDirty();
        }
        int rank = 1;
        for (Map.Entry<UUID, ScoreRecord> entry : gameRecords.entrySet()) {
            if (entry.getKey().equals(playerId)) continue;
            if (better(game, entry.getValue().value(), value)) rank++;
        }
        return rank;
    }

    public List<LeaderboardEntry> leaderboard(ArcadeGameId game) {
        Map<UUID, ScoreRecord> gameRecords = records.getOrDefault(game, Map.of());
        List<Map.Entry<UUID, ScoreRecord>> sorted = new ArrayList<>(gameRecords.entrySet());
        Comparator<Map.Entry<UUID, ScoreRecord>> comparator = Comparator
                .comparingInt((Map.Entry<UUID, ScoreRecord> e) -> e.getValue().value());
        if (!game.ascending()) comparator = comparator.reversed();
        sorted.sort(comparator.thenComparing(e -> e.getValue().name(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(e -> e.getKey().toString()));
        List<LeaderboardEntry> result = new ArrayList<>(sorted.size());
        int rank = 0;
        int index = 0;
        int previousValue = 0;
        for (Map.Entry<UUID, ScoreRecord> entry : sorted) {
            int value = entry.getValue().value();
            if (index == 0 || value != previousValue) rank = index + 1;
            result.add(new LeaderboardEntry(entry.getKey(), entry.getValue().name(), value, rank));
            previousValue = value;
            index++;
        }
        return List.copyOf(result);
    }

    private static boolean better(ArcadeGameId game, int candidate, int current) {
        return game.ascending() ? candidate < current : candidate > current;
    }
}
