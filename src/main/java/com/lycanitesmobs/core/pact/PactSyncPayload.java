package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the player's whole Pact (PactData NBT), stored in their client-side attachment for the HUD and Beastiary. **/
public record PactSyncPayload(CompoundTag data) implements CustomPacketPayload {
    public static final Type<PactSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_sync"));
    public static final StreamCodec<ByteBuf, PactSyncPayload> STREAM_CODEC = ByteBufCodecs.COMPOUND_TAG.map(PactSyncPayload::new, PactSyncPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PactSyncPayload payload, IPayloadContext context) {
        if (context.player() != null) {
            PactData.get(context.player()).read(payload.data());
        }
    }
}
