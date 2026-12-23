package com.fst.tothesky.arcade;

import com.fst.tothesky.arcade.leaderboard.ArcadeGameId;
import com.fst.tothesky.arcade.leaderboard.ClientArcadeLeaderboard;
import com.fst.tothesky.arcade.leaderboard.LeaderboardEntry;
import com.fst.tothesky.network.ArcadeLeaderboardPacket;
import com.fst.tothesky.network.ArcadeResultPacket;
import com.fst.tothesky.network.ModNetwork;
import com.mrh0.buildersaddition.arcade.ArcadeGame;
import com.mrh0.buildersaddition.arcade.ArcadeScreen;
import com.mrh0.buildersaddition.blocks.Arcade;
import com.mrh0.buildersaddition.gui.ArcadeGui;
import com.mrh0.buildersaddition.tileentity.ArcadeTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Client-only game lifecycle and passive, automatically paged leaderboard. */
public abstract class RankedArcadeGame extends ArcadeGame {
    private static final int FIRST_ENTRY_ROW = 3;
    private static final long PAGE_TICKS = 160;
    private final ArcadeGameId leaderboardGame;
    private UUID requestId;
    private String playerName = "";
    private int result;
    private boolean completed;
    private int resultRank;
    private List<LeaderboardEntry> entries = List.of();
    private boolean received;
    private long resultTick;
    private long receivedTick;

    protected RankedArcadeGame(ArcadeScreen s, ArcadeTileEntity te, ArcadeGameId game) {
        super(s, te);
        this.leaderboardGame = game;
    }

    protected final void resetLeaderboard() {
        requestId = null;
        entries = List.of();
        received = false;
    }

    /** Also pauses old cabinet instances when another screen is open. */
    protected final boolean leaderboardFrame(long time) {
        if (!isActiveArcade()) {
            return true;
        }
        if (requestId == null) {
            return false;
        }
        renderLeaderboard(time);
        return true;
    }

    protected final boolean leaderboardKeyPressed(int key) {
        return requestId != null && key != 82;
    }

    protected final void finishLeaderboard(int value, boolean completed) {
        Minecraft minecraft = Minecraft.getInstance();
        if (requestId != null || !isActiveArcade() || minecraft.player == null) {
            return;
        }
        requestId = UUID.randomUUID();
        playerName = minecraft.player.getGameProfile().getName();
        result = value;
        this.completed = completed;
        resultTick = te.time;
        ClientArcadeLeaderboard.expect(this);
        // BuildersAddition 客户端使用点击的半部，服务端始终由下半部创建菜单。
        BlockPos cabinet = te.getBlockPos();
        if (te.getBlockState().getValue(Arcade.HALF) == DoubleBlockHalf.UPPER) {
            cabinet = cabinet.below();
        }
        ModNetwork.submitArcadeResult(new ArcadeResultPacket(
                requestId, cabinet, leaderboardGame, value, completed));
        renderLeaderboard(te.time);
    }

    public final boolean acceptsLeaderboard(ArcadeLeaderboardPacket packet) {
        return requestId != null && requestId.equals(packet.requestId())
                && packet.game() == leaderboardGame && isActiveArcade();
    }

    public final void receiveLeaderboard(ArcadeLeaderboardPacket packet) {
        if (!acceptsLeaderboard(packet)) {
            return;
        }
        if (packet.offset() == 0) {
            entries = new ArrayList<>();
            received = false;
        }
        // Packets for one snapshot are sent in order on the same channel.
        if (packet.offset() != entries.size()) {
            return;
        }
        entries.addAll(packet.entries());
        resultRank = packet.rank();
        if (entries.size() == packet.total()) {
            received = true;
            receivedTick = te.time;
        }
        renderLeaderboard(te.time);
    }

    private boolean isActiveArcade() {
        return Minecraft.getInstance().screen instanceof ArcadeGui gui
                && gui.getTE() == te && te.game == this;
    }

    private void renderLeaderboard(long time) {
        s.setColors(0, 0);
        s.clear();
        // The first row always refers to this run, even when an older personal best is better.
        String rank = completed ? (received ? Integer.toString(resultRank) : "?") : "--";
        row(0, "#" + rank + " " + playerName, completed ? formatValue(result) : "DNF", 14);
        s.setColors(0, 8);
        s.print(0, 1, "THIS RUN ABOVE | SERVER BESTS BELOW");
        s.setColors(0, 11);
        s.print(0, 2, "RANK PLAYER");
        String label = leaderboardGame == ArcadeGameId.MINESWEEPER ? "TIME" : "SCORE";
        s.print(s.width - label.length(), 2, label);

        int pageSize = Math.max(1, s.height - FIRST_ENTRY_ROW - 2);
        int pages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
        int page = received ? (int) (Math.max(0, time - receivedTick) / PAGE_TICKS % pages) : 0;
        if (!received) {
            s.setColors(0, 7);
            s.print(0, FIRST_ENTRY_ROW, time - resultTick < 200 ? "Loading server leaderboard..."
                    : "Leaderboard unavailable");
        } else if (entries.isEmpty()) {
            s.setColors(0, 7);
            s.print(0, FIRST_ENTRY_ROW, "No completed runs yet");
        } else {
            UUID playerId = Minecraft.getInstance().player.getUUID();
            for (int i = page * pageSize; i < Math.min(entries.size(), (page + 1) * pageSize); i++) {
                LeaderboardEntry entry = entries.get(i);
                row(FIRST_ENTRY_ROW + i % pageSize, "#" + entry.rank() + " " + entry.playerName(),
                        formatValue(entry.value()), entry.playerId().equals(playerId) ? 10 : 15);
            }
        }
        s.setColors(0, 7);
        String footer = pages > 1 ? "AUTO " + (page + 1) + "/" + pages + "  R RESTART  ESC CLOSE"
                : "R RESTART  ESC CLOSE";
        s.print(0, s.height - 1, footer.substring(0, Math.min(s.width, footer.length())));
    }

    private String formatValue(int value) {
        return value + (leaderboardGame == ArcadeGameId.MINESWEEPER ? "s" : "");
    }

    private void row(int y, String left, String right, int color) {
        s.setColors(0, color);
        int leftWidth = Math.max(0, s.width - right.length() - 1);
        s.print(0, y, left.substring(0, Math.min(leftWidth, left.length())));
        s.print(s.width - right.length(), y, right);
    }
}
