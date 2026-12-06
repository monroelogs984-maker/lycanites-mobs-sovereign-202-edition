package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: the player pressed Pact key 1, 2 or 3 (slot 0-2). Runs on the server main thread. **/
public record PactCastPayload(byte slot) implements CustomPacketPayload {
    public static final Type<PactCastPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_cast"));
    public static final StreamCodec<ByteBuf, PactCastPayload> STREAM_CODEC = ByteBufCodecs.BYTE.map(PactCastPayload::new, PactCastPayload::slot);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PactCastPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Pacts.cast(player, payload.slot());
        }
    }
}
