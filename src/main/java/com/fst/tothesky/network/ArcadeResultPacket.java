package com.fst.tothesky.network;

import com.fst.tothesky.arcade.leaderboard.ArcadeGameId;
import com.fst.tothesky.arcade.leaderboard.ArcadeLeaderboardData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.fml.ModList;

import java.util.UUID;
import java.util.function.Supplier;

/** C2S arcade result submission. */
public record ArcadeResultPacket(UUID requestId, BlockPos cabinet, ArcadeGameId game,
                                int value, boolean completed) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(requestId);
        buf.writeBlockPos(cabinet);
        buf.writeEnum(game);
        buf.writeInt(value);
        buf.writeBoolean(completed);
    }

    public static ArcadeResultPacket decode(FriendlyByteBuf buf) {
        return new ArcadeResultPacket(buf.readUUID(), buf.readBlockPos(),
                buf.readEnum(ArcadeGameId.class), buf.readInt(), buf.readBoolean());
    }

    public static void handle(ArcadeResultPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.game == null || packet.value < 0
                    || !ModList.get().isLoaded("buildersaddition")
                    || !ArcadeMenuAccess.matches(player.containerMenu, packet.cabinet)) return;
            if (player.distanceToSqr(packet.cabinet.getX() + 0.5, packet.cabinet.getY() + 0.5,
                    packet.cabinet.getZ() + 0.5) > 64.0) return;
            int rank = 0;
            if (packet.completed) {
                rank = ArcadeLeaderboardData.get(player.getServer()).record(packet.game,
                        player.getUUID(), player.getGameProfile().getName(), packet.value);
            }
            java.util.List<com.fst.tothesky.arcade.leaderboard.LeaderboardEntry> entries =
                    ArcadeLeaderboardData.get(player.getServer()).leaderboard(packet.game);
            ModNetwork.sendArcadeLeaderboard(player, ArcadeLeaderboardPacket.create(packet.requestId,
                    packet.game, packet.value, rank, entries, 0, entries.size()));
        });
        context.setPacketHandled(true);
    }

    /** Isolated optional integration: only resolved after the loaded-mod guard succeeds. */
    private static final class ArcadeMenuAccess {
        private static boolean matches(AbstractContainerMenu menu, BlockPos cabinet) {
            return menu instanceof com.mrh0.buildersaddition.container.ArcadeContainer arcadeMenu
                    && arcadeMenu.pos.equals(cabinet);
        }
    }
}
