package com.fst.tothesky.network;

import com.fst.tothesky.arcade.leaderboard.ArcadeGameId;
import com.fst.tothesky.arcade.leaderboard.LeaderboardEntry;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** S2C response page; the server sends every page for a request in order. */
public record ArcadeLeaderboardPacket(UUID requestId, ArcadeGameId game, int value, int rank,
                                      List<LeaderboardEntry> entries, int offset, int total) {
    public static final int PAGE_SIZE = 128;

    public ArcadeLeaderboardPacket {
        entries = List.copyOf(entries);
    }

    public static ArcadeLeaderboardPacket create(UUID requestId, ArcadeGameId game, int value,
                                                   int rank, List<LeaderboardEntry> entries,
                                                   int offset, int total) {
        return new ArcadeLeaderboardPacket(requestId, game, value, rank, entries, offset, total);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(requestId);
        buf.writeEnum(game);
        buf.writeInt(value);
        buf.writeInt(rank);
        buf.writeVarInt(entries.size());
        for (LeaderboardEntry entry : entries) {
            buf.writeUUID(entry.playerId());
            buf.writeUtf(entry.playerName(), 64);
            buf.writeInt(entry.value());
            buf.writeInt(entry.rank());
        }
        buf.writeInt(offset);
        buf.writeInt(total);
    }

    public static ArcadeLeaderboardPacket decode(FriendlyByteBuf buf) {
        UUID requestId = buf.readUUID();
        ArcadeGameId game = buf.readEnum(ArcadeGameId.class);
        int value = buf.readInt();
        int rank = buf.readInt();
        int size = buf.readVarInt();
        if (size < 0 || size > PAGE_SIZE) throw new DecoderException("Invalid arcade leaderboard page size: " + size);
        List<LeaderboardEntry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new LeaderboardEntry(buf.readUUID(), buf.readUtf(64), buf.readInt(), buf.readInt()));
        }
        return new ArcadeLeaderboardPacket(requestId, game, value, rank, entries,
                buf.readInt(), buf.readInt());
    }

    public static void handle(ArcadeLeaderboardPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.fst.tothesky.arcade.leaderboard.ClientArcadeLeaderboard.receive(packet)));
        context.setPacketHandled(true);
    }
}
