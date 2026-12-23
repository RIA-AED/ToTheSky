package com.fst.tothesky.network;

import com.fst.tothesky.ToTheSky;
import com.fst.tothesky.calendar.CalendarData;
import com.fst.tothesky.arcade.leaderboard.LeaderboardEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.time.LocalDate;
import java.util.List;

/**
 * 日历同步与街机结算共用的网络通道。
 */
public final class ModNetwork {
    private static final String PROTOCOL = "2";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ToTheSky.MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(CalendarDataPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CalendarDataPacket::encode)
                .decoder(CalendarDataPacket::decode)
                .consumerMainThread(CalendarDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(ArcadeResultPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ArcadeResultPacket::encode)
                .decoder(ArcadeResultPacket::decode)
                .consumerMainThread(ArcadeResultPacket::handle)
                .add();
        CHANNEL.messageBuilder(ArcadeLeaderboardPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ArcadeLeaderboardPacket::encode)
                .decoder(ArcadeLeaderboardPacket::decode)
                .consumerMainThread(ArcadeLeaderboardPacket::handle)
                .add();
    }

    /** Client-to-server arcade result submission. */
    public static void submitArcadeResult(ArcadeResultPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    /** Sends every leaderboard page for a single request, including one empty page for an empty board. */
    public static void sendArcadeLeaderboard(ServerPlayer player, ArcadeLeaderboardPacket packet) {
        List<LeaderboardEntry> entries = packet.entries();
        int total = entries.size();
        if (total == 0) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    ArcadeLeaderboardPacket.create(packet.requestId(), packet.game(), packet.value(),
                            packet.rank(), List.of(), 0, 0));
            return;
        }
        for (int offset = 0; offset < total; offset += ArcadeLeaderboardPacket.PAGE_SIZE) {
            int end = Math.min(offset + ArcadeLeaderboardPacket.PAGE_SIZE, total);
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    ArcadeLeaderboardPacket.create(packet.requestId(), packet.game(), packet.value(),
                            packet.rank(), entries.subList(offset, end), offset, total));
        }
    }

    /** 服务端组包发送：当前现实年月 + 今天 + 全量事件 */
    public static void sendCalendar(ServerPlayer player, boolean open) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        CalendarData data = CalendarData.get(server);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                CalendarDataPacket.create(open, today.getYear(), today.getMonthValue(),
                        today.getDayOfMonth(), data.all()));
    }

    /** 广播到所有在线玩家（REST 变更后刷新打开中的 GUI） */
    public static void broadcastCalendar(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now();
        CalendarData data = CalendarData.get(server);
        CalendarDataPacket packet = CalendarDataPacket.create(false, today.getYear(),
                today.getMonthValue(), today.getDayOfMonth(), data.all());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }
}
