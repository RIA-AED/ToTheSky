package com.fst.tothesky.arcade;

import com.fst.tothesky.arcade.leaderboard.ArcadeGameId;
import com.fst.tothesky.mixin.client.ArcadeSnakeAccessor;
import com.mrh0.buildersaddition.arcade.ArcadeManager;
import com.mrh0.buildersaddition.arcade.ArcadeScreen;
import com.mrh0.buildersaddition.arcade.games.ArcadeSnake;
import com.mrh0.buildersaddition.tileentity.ArcadeTileEntity;
import net.minecraft.network.chat.Component;

/** Replaces supported built-in games in place, preserving the upstream menu order and labels. */
public final class RankedBuiltinGames {
    private static final int SNAKE_INDEX = 0;
    private static final String SNAKE_NAME = "arcade.buildersaddition.game.snake";

    public static void register(ArcadeManager manager) {
        if (manager == null || manager.getGames().size() <= SNAKE_INDEX
                || !Component.translatable(SNAKE_NAME).getString().equals(manager.getGameName(SNAKE_INDEX))) {
            return;
        }

        manager.getGames().set(SNAKE_INDEX, RankedSnake::new);
    }

    private static final class RankedSnake extends RankedArcadeGame {
        private final ArcadeSnake original;
        private boolean finished;

        private RankedSnake(ArcadeScreen screen, ArcadeTileEntity tileEntity) {
            super(screen, tileEntity, ArcadeGameId.SNAKE);
            this.original = new ArcadeSnake(screen, tileEntity);
        }

        @Override
        public void start() {
            resetLeaderboard();
            finished = false;
            original.start();
        }

        @Override
        public void frame(long time) {
            if (leaderboardFrame(time) || finished) {
                return;
            }

            original.frame(time);
            ArcadeSnakeAccessor accessor = (ArcadeSnakeAccessor) original;
            if (accessor.tothesky$isDead()) {
                finished = true;
                finishLeaderboard(accessor.tothesky$getScore(), true);
            }
        }

        @Override
        public void onKeyPressed(int key) {
            if (finished) {
                if (!leaderboardKeyPressed(key)) {
                    start();
                }
                return;
            }
            original.onKeyPressed(key);
        }

        @Override
        public void onKeyReleased(int key) {
            if (!finished) {
                original.onKeyReleased(key);
            }
        }

        @Override
        public void onMousePressed(int button) {
            if (!finished) {
                original.onMousePressed(button);
            }
        }

        @Override
        public void onMouseReleased(int button) {
            if (!finished) {
                original.onMouseReleased(button);
            }
        }

        @Override
        public int getBestScore() {
            return original.getBestScore();
        }
    }

    private RankedBuiltinGames() {
    }
}
