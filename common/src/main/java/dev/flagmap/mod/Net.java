package dev.flagmap.mod;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import io.netty.buffer.ByteBuf;

/** Two packets, each an NBT compound with a "type" field. */
public final class Net {
    private Net() {}

    public record ToServer(NbtCompound data) implements CustomPayload {
        public static final Id<ToServer> ID = new Id<>(FlagMapMod.id("to_server"));
        public static final PacketCodec<ByteBuf, ToServer> CODEC =
            PacketCodecs.NBT_COMPOUND.xmap(ToServer::new, ToServer::data);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ToClient(NbtCompound data) implements CustomPayload {
        public static final Id<ToClient> ID = new Id<>(FlagMapMod.id("to_client"));
        public static final PacketCodec<ByteBuf, ToClient> CODEC =
            PacketCodecs.NBT_COMPOUND.xmap(ToClient::new, ToClient::data);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
