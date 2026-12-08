package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.Map;
import java.util.function.Consumer;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Shared tooltip formatter for modular parts and assembled gear. */
public final class TinkerTooltips {
    private TinkerTooltips() {}

    public static void appendGearTooltip(ItemStack stack, Consumer<Component> out) {
        TinkerStacks.readGear(stack).ifPresent(gear -> {
            TinkerDataRegistry reg = TinkerDataRegistry.instance();
            if (gear.broken()) {
                out.accept(Component.literal("BROKEN — Repair at Assembly Table").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
            var s = gear.stats();
            if (!gear.gearType().isAmmo()) {
                out.accept(Component.literal("Durability: " + Math.max(0, s.maxDurability() - gear.damage()) + " / " + s.maxDurability())
                        .withStyle(ChatFormatting.GRAY));
            }
            if (gear.gearType().isArmor()) {
                out.accept(Component.literal("Armor: " + s.armor() + " | Toughness: " + s.toughness())
                        .withStyle(ChatFormatting.AQUA));
            } else {
                out.accept(Component.literal("Attack: " + s.attackDamage()
                        + (gear.gearType().isHarvestTool() ? " | Speed: " + s.miningSpeed() + " | Tier: " + s.miningLevel() : ""))
                        .withStyle(ChatFormatting.AQUA));
            }
            if (!gear.gearType().isAmmo()) {
                out.accept(Component.literal("Augment Slots: " + gear.remainingUpgradeSlots(reg) + " / " + gear.totalUpgradeSlots())
                        .withStyle(ChatFormatting.GOLD));
            }
            for (Map.Entry<String, Integer> aug : gear.augments().entrySet()) {
                out.accept(Component.literal(" + " + TinkerStacks.prettyId(aug.getKey()) + " " + roman(aug.getValue()))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            for (Map.Entry<String, Integer> tr : s.traits().entrySet()) {
                out.accept(Component.literal(" * " + TinkerStacks.prettyId(tr.getKey()) + " " + roman(tr.getValue()))
                        .withStyle(ChatFormatting.GREEN));
            }
            boolean sneaking = net.minecraft.client.gui.screens.Screen.hasShiftDown();       // a part's attributes show only while Shift is held
            out.accept(Component.literal("Parts:").withStyle(ChatFormatting.DARK_GRAY));
            for (GearInstanceData.PartInstance part : gear.parts()) {
                out.accept(Component.literal("  - ")
                        .append(TinkerStacks.formatPartName(part.partId(), part.materialId()))
                        .withStyle(ChatFormatting.DARK_GRAY));
                String bonus = sneaking ? partBonus(reg, part) : "";
                if (!bonus.isEmpty()) {
                    out.accept(Component.literal("      " + bonus).withStyle(ChatFormatting.GRAY));
                }
            }
        });
    }

    /** What one part adds to the piece: its material's numbers for the part's category, with the part's weights applied. */
    static String partBonus(TinkerDataRegistry reg, GearInstanceData.PartInstance part) {
        var partDef = reg.getPart(part.partId()).orElse(null);
        var mat = reg.getMaterial(part.materialId()).orElse(null);
        if (partDef == null || mat == null) {
            return "";
        }
        var cs = GearStatCalculator.resolveCategoryStats(mat, partDef.category());
        if (cs == null) {
            return "";
        }
        var w = partDef.statWeights();
        java.util.List<String> bits = new java.util.ArrayList<>();
        if (cs.durability() > 0) bits.add("+" + num(cs.durability() * w.durability()) + " Durability");
        if (cs.durabilityFlat() != 0) bits.add(signed(cs.durabilityFlat()) + " Durability");
        if (cs.durabilityMultiplier() > 0 && cs.durabilityMultiplier() != 1.0) bits.add("x" + num(cs.durabilityMultiplier()) + " Durability");
        if (cs.miningSpeed() > 0) bits.add("+" + num(cs.miningSpeed() * w.miningSpeed()) + " Speed");
        if (cs.miningSpeedMultiplier() > 0 && cs.miningSpeedMultiplier() != 1.0) bits.add("x" + num(cs.miningSpeedMultiplier()) + " Speed");
        if (cs.miningLevel() > 0) bits.add("Tier " + cs.miningLevel());
        if (cs.attackDamage() > 0) bits.add("+" + num(cs.attackDamage() * w.attackDamage()) + " Attack");
        if (cs.attackSpeed() != 0) bits.add(signed(cs.attackSpeed() * w.attackSpeed()) + " Attack Speed");
        if (cs.attackSpeedMultiplier() > 0 && cs.attackSpeedMultiplier() != 1.0) bits.add("x" + num(cs.attackSpeedMultiplier()) + " Attack Speed");
        if (cs.armor() != 0) bits.add(signed(cs.armor() * w.armor()) + " Armor");
        if (cs.toughness() != 0) bits.add(signed(cs.toughness() * w.toughness()) + " Toughness");
        if (cs.knockbackResistance() != 0) bits.add(signed(cs.knockbackResistance() * 100) + "% Knockback Resistance");
        if (cs.movementSpeed() != 0) bits.add(signed(cs.movementSpeed() * 100) + "% Move Speed");
        if (cs.projectileReduction() != 0) bits.add(signed(cs.projectileReduction() * 100) + "% Projectile Protection");
        if (cs.drawSpeed() > 0 && cs.drawSpeed() != 1.0) bits.add("x" + num(cs.drawSpeed()) + " Draw Speed");
        if (cs.projectileVelocity() > 0 && cs.projectileVelocity() != 1.0) bits.add("x" + num(cs.projectileVelocity()) + " Velocity");
        if (cs.upgradeSlots() != 0) bits.add(signed(cs.upgradeSlots()) + " Slots");
        for (var tr : cs.traits()) {
            bits.add(TinkerStacks.prettyId(tr.id()) + " " + roman(tr.level()));
        }
        bits.removeIf(b -> b.matches("^[+-]?0(%)? .*|^[+-]?0 .*"));        // values that round to nothing are not listed
        return String.join(", ", bits);
    }

    private static String num(double v) {
        double r = Math.round(v * 100.0) / 100.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r);
    }

    private static String signed(double v) {
        return (v > 0 ? "+" : "") + num(v);
    }

    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }
}
