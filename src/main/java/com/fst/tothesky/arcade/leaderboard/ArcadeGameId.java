package com.fst.tothesky.arcade.leaderboard;

/** Stable identifiers and score ordering for arcade games. */
public enum ArcadeGameId {
    TETRIS("tothesky_tetris", false),
    MINESWEEPER("tothesky_minesweeper", true),
    GAME_2048("tothesky_2048", false),
    PACMAN("tothesky_pacman", false),
    SNAKE("tothesky_snake", false);

    private final String key;
    private final boolean ascending;

    ArcadeGameId(String key, boolean ascending) {
        this.key = key;
        this.ascending = ascending;
    }

    public String key() { return key; }
    public boolean ascending() { return ascending; }

    public static ArcadeGameId byKey(String key) {
        for (ArcadeGameId game : values()) if (game.key.equals(key)) return game;
        return null;
    }
}
