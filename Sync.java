package com.galang.incursion;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record Sync(int ticks, BlockPos origin, int seed) implements CustomPayload {
    public static final CustomPayload.Id<Sync> ID = new CustomPayload.Id<>(Identifier.of("incursion", "sync"));
    public static final PacketCodec<RegistryByteBuf, Sync> CODEC =
        PacketCodec.tuple(PacketCodecs.INTEGER, Sync::ticks, BlockPos.PACKET_CODEC, Sync::origin, PacketCodecs.INTEGER, Sync::seed, Sync::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}
