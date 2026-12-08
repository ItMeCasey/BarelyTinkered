package com.itmecasey.barelytinkered.neoforge;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.data.TinkerSync;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The server's definitions, gzipped JSON, sent to each client on join and after every data reload. */
public record SyncPayload(byte[] data) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final Type<SyncPayload> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC =
            ByteBufCodecs.byteArray(1 << 21).map(SyncPayload::new, SyncPayload::data).cast();

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> TinkerSync.applyOnClient(payload.data()));
    }
}
