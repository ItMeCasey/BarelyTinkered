package com.itmecasey.barelytinkered.neoforge;

import com.itmecasey.barelytinkered.core.EnchantmentPolicy;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The mod's standard NeoForge config file (config/barelytinkered-common.toml): which enchantments Barely Tinkered gear may keep. */
final class NeoForgeConfig {
    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue VANILLA;
    private static final ModConfigSpec.ConfigValue<String> MODE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> MODS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Enchantments on Barely Tinkered gear. Enchantments that are not allowed are removed from the gear a player carries.").push("enchantments");
        VANILLA = b.comment("Set to false to turn off vanilla (minecraft) enchantments on Barely Tinkered gear.")
                .define("vanillaEnchantments", true);
        MODE = b.comment("How modList is used. \"block\": enchantments from the listed mods are removed and every other mod is fine.",
                        "\"allow\": only enchantments from the listed mods are kept.")
                .define("modListMode", "block", o -> o instanceof String s && (s.equalsIgnoreCase("block") || s.equalsIgnoreCase("allow")));
        MODS = b.comment("Mod ids for modListMode, for example [\"apotheosis\", \"renchanted\"] with \"block\", or [\"zenith\", \"enchancement\"] with \"allow\".")
                .defineListAllowEmpty("modList", List.of(), () -> "", o -> o instanceof String);
        b.pop();
        SPEC = b.build();
    }

    private NeoForgeConfig() {}

    /** Hands the values to the shared enchantment policy; they are read on every use, so edits to the file apply when it reloads. */
    static void install() {
        EnchantmentPolicy.install(() -> new EnchantmentPolicy.Settings(VANILLA.get(), MODE.get(), new ArrayList<>(MODS.get())));
    }
}
