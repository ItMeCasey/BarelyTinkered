package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.core.GearInstanceData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A read-only snapshot of a piece of modular gear, for scripts. Plain fields only, so any script engine can read it. */
public final class GearView {
    /** One part of the gear and the material it is made from. */
    public static final class PartRef {
        public final String partId;
        public final String materialId;

        PartRef(String partId, String materialId) {
            this.partId = partId;
            this.materialId = materialId;
        }
    }

    public final String gearType;
    public final String baseType;
    public final List<PartRef> parts = new ArrayList<>();
    /** Augment id to level. */
    public final Map<String, Integer> augments;
    public final int damage;
    public final int maxDurability;
    public final boolean broken;
    public final int totalSlots;
    public final double miningSpeed;
    public final int miningLevel;
    public final double attackDamage;
    public final double attackSpeed;
    public final double armor;
    public final double toughness;
    public final Map<String, Integer> traits;

    public GearView(GearInstanceData g) {
        this.gearType = g.effectiveGearId();
        this.baseType = g.gearType().itemId();
        g.parts().forEach(p -> parts.add(new PartRef(p.partId(), p.materialId())));
        this.augments = new LinkedHashMap<>(g.augments());
        this.damage = g.damage();
        this.maxDurability = g.stats().maxDurability();
        this.broken = g.broken();
        this.totalSlots = g.totalUpgradeSlots();
        this.miningSpeed = g.stats().miningSpeed();
        this.miningLevel = g.stats().miningLevel();
        this.attackDamage = g.stats().attackDamage();
        this.attackSpeed = g.stats().attackSpeed();
        this.armor = g.stats().armor();
        this.toughness = g.stats().toughness();
        this.traits = new LinkedHashMap<>(g.stats().traits());
    }

    /** The material of the first part with this part id, or an empty string. */
    public String materialOf(String partId) {
        for (PartRef p : parts) {
            if (p.partId.equals(partId)) {
                return p.materialId;
            }
        }
        return "";
    }

    public int augmentLevel(String augmentId) {
        return augments.getOrDefault(augmentId, 0);
    }
}
