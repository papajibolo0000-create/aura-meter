package com.aurameter;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AuraPayload(long total, int delta, String reason) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AuraPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AuraMeter.MOD_ID, "update"));

    public static final StreamCodec<ByteBuf, AuraPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, AuraPayload::total,
            ByteBufCodecs.VAR_INT, AuraPayload::delta,
            ByteBufCodecs.STRING_UTF8, AuraPayload::reason,
            AuraPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
