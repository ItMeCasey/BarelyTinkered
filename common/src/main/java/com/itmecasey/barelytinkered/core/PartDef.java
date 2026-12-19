package com.itmecasey.barelytinkered.core;

/** Data-driven modular part definition bound to a workstation, category, cost, and stat weights. */
public record PartDef(
        String id,
        StationType station,
        String category,
        String armorSlot,
        int materialCost,
        int renderLayer,
        int baseUpgradeSlots,
        StatWeights statWeights,
        InnateProperties innateProperties,
        String modelTemplate
) {
    public PartDef {
        modelTemplate = modelTemplate == null ? "" : modelTemplate;
    }

    public PartDef(
            String id,
            StationType station,
            String category,
            String armorSlot,
            int materialCost,
            int renderLayer,
            int baseUpgradeSlots,
            StatWeights statWeights,
            InnateProperties innateProperties
    ) {
        this(id, station, category, armorSlot, materialCost, renderLayer, baseUpgradeSlots, statWeights, innateProperties, "");
    }
    public record StatWeights(
            double durability,
            double miningSpeed,
            double attackDamage,
            double attackSpeed,
            double armor,
            double toughness
    ) {
        public static final StatWeights IDENTITY = new StatWeights(1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
    }

    public record InnateProperties(
            int nativeAoeWidth,
            int nativeAoeHeight,
            int nativeAoeDepth,
            int batchSize
    ) {
        public static final InnateProperties NONE = new InnateProperties(1, 1, 1, 1);
    }
}
