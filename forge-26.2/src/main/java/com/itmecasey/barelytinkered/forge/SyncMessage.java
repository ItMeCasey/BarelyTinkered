package com.itmecasey.barelytinkered.forge;

import com.itmecasey.barelytinkered.data.TinkerSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** The server's definitions, gzipped JSON, sent to each client on join and after every data reload. */
public record SyncMessage(byte[] data) {
    static final StreamCodec<FriendlyByteBuf, SyncMessage> CODEC =
            ByteBufCodecs.byteArray(1 << 21).map(SyncMessage::new, SyncMessage::data).cast();

    static void handle(SyncMessage message, CustomPayloadEvent.Context context) {
        TinkerSync.applyOnClient(message.data());
    }
}
