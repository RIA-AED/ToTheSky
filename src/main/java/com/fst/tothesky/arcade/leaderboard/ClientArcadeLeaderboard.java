package com.fst.tothesky.arcade.leaderboard;

import com.fst.tothesky.arcade.RankedArcadeGame;
import com.fst.tothesky.network.ArcadeLeaderboardPacket;

import java.lang.ref.WeakReference;

/** Routes replies only to the current run; old replies never reopen an arcade GUI. */
public final class ClientArcadeLeaderboard {
    private static WeakReference<RankedArcadeGame> pending = new WeakReference<>(null);

    private ClientArcadeLeaderboard() {
    }

    public static void expect(RankedArcadeGame game) {
        pending = new WeakReference<>(game);
    }

    public static void receive(ArcadeLeaderboardPacket packet) {
        RankedArcadeGame game = pending.get();
        if (game != null && game.acceptsLeaderboard(packet)) {
            game.receiveLeaderboard(packet);
        }
    }
}
