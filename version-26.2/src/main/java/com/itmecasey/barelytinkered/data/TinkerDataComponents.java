package com.itmecasey.barelytinkered.data;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Custom Codec + StreamCodec DataComponentTypes for modular parts and assembled gear. */
public final class TinkerDataComponents {
    private TinkerDataComponents() {}

    public record PartEntry(String partId, String materialId) {
        public static final Codec<PartEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("part_id").forGetter(PartEntry::partId),
                Codec.STRING.fieldOf("material_id").forGetter(PartEntry::materialId)
        ).apply(inst, PartEntry::new));

        public static final StreamCodec<ByteBuf, PartEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, PartEntry::partId,
                ByteBufCodecs.STRING_UTF8, PartEntry::materialId,
                PartEntry::new
        );
    }

    public record GearComponentData(
            String gearType,
            List<PartEntry> parts,
            Map<String, Integer> augments,
            int bonusSlots,
            boolean broken
    ) {
        public static final GearComponentData EMPTY = new GearComponentData("pickaxe", List.of(), Map.of(), 0, false);

        public static final Codec<GearComponentData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.optionalFieldOf("gear_type", "").forGetter(GearComponentData::gearType),
                PartEntry.CODEC.listOf().fieldOf("parts").forGetter(GearComponentData::parts),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("augments", Map.of()).forGetter(GearComponentData::augments),
                Codec.INT.optionalFieldOf("bonus_slots", 0).forGetter(GearComponentData::bonusSlots),
                Codec.BOOL.optionalFieldOf("broken", false).forGetter(GearComponentData::broken)
        ).apply(inst, GearComponentData::new));

        public static final StreamCodec<ByteBuf, GearComponentData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, GearComponentData::gearType,
                PartEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), GearComponentData::parts,
                ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), GearComponentData::augments,
                ByteBufCodecs.VAR_INT, GearComponentData::bonusSlots,
                ByteBufCodecs.BOOL, GearComponentData::broken,
                GearComponentData::new
        );
    }

    public static final DataComponentType<PartEntry> PART_DATA = DataComponentType.<PartEntry>builder()
            .persistent(PartEntry.CODEC)
            .networkSynchronized(PartEntry.STREAM_CODEC)
            .build();

    public static final DataComponentType<GearComponentData> GEAR_DATA = DataComponentType.<GearComponentData>builder()
            .persistent(GearComponentData.CODEC)
            .networkSynchronized(GearComponentData.STREAM_CODEC)
            .build();

    public static final DataComponentType<String> MATERIAL = DataComponentType.<String>builder()
            .persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            .build();

    public static void register(BiConsumer<String, DataComponentType<?>> out) {
        out.accept("part_data", PART_DATA);
        out.accept("gear_data", GEAR_DATA);
        out.accept("material", MATERIAL);
        BarelyTinkered.LOGGER.debug("Registered Barely Tinkered data components");
    }
}
