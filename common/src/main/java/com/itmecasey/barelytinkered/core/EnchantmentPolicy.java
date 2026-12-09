package com.itmecasey.barelytinkered.core;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Which enchantments Barely Tinkered gear may keep, from the mod's config file: vanilla enchantments can be switched off, and the
 * enchantments of other mods are controlled by a block list or an allow list of mod ids. The loaders read the standard config file and
 * hand the values over through {@link #install}; until then the defaults apply (everything allowed).
 */
public final class EnchantmentPolicy {
    /** The values of the config file. {@code mode} is "block" or "allow" (any case); {@code mods} are mod ids such as "apotheosis". */
    public record Settings(boolean vanilla, String mode, List<String> mods) {
        public static final Settings DEFAULT = new Settings(true, "block", List.of());
    }

    private static volatile Supplier<Settings> source = () -> Settings.DEFAULT;

    private EnchantmentPolicy() {}

    /** Called by each loader with a supplier that reads its config file, so edits to the file take effect without a restart. */
    public static void install(Supplier<Settings> settings) {
        source = settings;
    }

    /** True when an enchantment from this mod id (the part before the colon) may stay on Barely Tinkered gear. */
    public static boolean allowed(String modId) {
        Settings s;
        try {
            s = source.get();
        } catch (RuntimeException notLoadedYet) {
            s = Settings.DEFAULT;
        }
        return allowed(s, modId);
    }

    public static boolean allowed(Settings s, String modId) {
        String id = modId == null || modId.isEmpty() ? "minecraft" : modId.toLowerCase(Locale.ROOT);
        if (id.equals("minecraft")) {
            return s.vanilla();
        }
        if (id.equals("barelytinkered")) {
            return true;
        }
        boolean listed = s.mods().stream().anyMatch(m -> m != null && m.trim().toLowerCase(Locale.ROOT).equals(id));
        boolean allowList = "allow".equalsIgnoreCase(s.mode() == null ? "" : s.mode().trim());
        return allowList == listed;
    }

    /** The mod id of a registered enchantment name such as "minecraft:sharpness" or "zenith:crescendo". */
    public static String modIdOf(String registeredName) {
        int colon = registeredName.indexOf(':');
        return colon < 0 ? "minecraft" : registeredName.substring(0, colon);
    }
}
