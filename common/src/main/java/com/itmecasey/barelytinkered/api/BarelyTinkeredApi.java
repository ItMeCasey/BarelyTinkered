package com.itmecasey.barelytinkered.api;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Consumer;

/**
 * Public Java API entrypoint for addon mods integrating with Barely Tinkered.
 *
 * <p>All registration calls are load-order safe: calls made before Barely Tinkered finishes initializing
 * are buffered and applied automatically once its backend is installed.
 */
public final class BarelyTinkeredApi {
    private static final Object LOCK = new Object();
    private static final List<Consumer<BarelyTinkeredRegistry>> PENDING = new ArrayList<>();
    private static volatile ApiBackend backend;
    private static boolean pluginsDiscovered;

    private static final BarelyTinkeredRegistry REGISTRY = new BarelyTinkeredRegistry() {
        @Override public String registerMaterial(MaterialBuilder builder) { return add(ApiBackend.GROUP_MATERIALS, builder.toJson()); }
        @Override public String registerMaterialJson(String json) { return add(ApiBackend.GROUP_MATERIALS, json); }
        @Override public String registerPart(PartBuilder builder) { return add(ApiBackend.GROUP_PARTS, builder.toJson()); }
        @Override public String registerPartJson(String json) { return add(ApiBackend.GROUP_PARTS, json); }
        @Override public String registerGearType(GearTypeBuilder builder) { return add(ApiBackend.GROUP_GEAR_TYPES, builder.toJson()); }
        @Override public String registerGearTypeJson(String json) { return add(ApiBackend.GROUP_GEAR_TYPES, json); }
        @Override public String registerAssembly(AssemblyBuilder builder) { return add(ApiBackend.GROUP_ASSEMBLIES, builder.toJson()); }
        @Override public String registerAssemblyJson(String json) { return add(ApiBackend.GROUP_ASSEMBLIES, json); }
        @Override public String registerAugment(AugmentBuilder builder) { return add(ApiBackend.GROUP_AUGMENTS, builder.toJson()); }
        @Override public String registerAugmentJson(String json) { return add(ApiBackend.GROUP_AUGMENTS, json); }
        @Override public String registerAlloy(AlloyBuilder builder) { return add(ApiBackend.GROUP_ALLOYS, builder.toJson()); }
        @Override public String registerAlloyJson(String json) { return add(ApiBackend.GROUP_ALLOYS, json); }

        @Override public boolean removeMaterial(String id) { return remove(ApiBackend.GROUP_MATERIALS, id); }
        @Override public boolean removePart(String id) { return remove(ApiBackend.GROUP_PARTS, id); }
        @Override public boolean removeGearType(String id) { return remove(ApiBackend.GROUP_GEAR_TYPES, id); }
        @Override public boolean removeAssembly(String id) { return remove(ApiBackend.GROUP_ASSEMBLIES, id); }
        @Override public boolean removeAugment(String id) { return remove(ApiBackend.GROUP_AUGMENTS, id); }
        @Override public boolean removeAlloy(String id) { return remove(ApiBackend.GROUP_ALLOYS, id); }

        @Override
        public void onTrait(String traitId, HookType hook, Consumer<HookContext> listener) {
            ApiBackend b = backend;
            if (b != null) {
                b.onTrait(traitId, hook, listener);
                return;
            }
            synchronized (LOCK) {
                if (backend != null) {
                    backend.onTrait(traitId, hook, listener);
                } else {
                    PENDING.add(r -> r.onTrait(traitId, hook, listener));
                }
            }
        }

        @Override
        public void onAugment(String augmentId, HookType hook, Consumer<HookContext> listener) {
            ApiBackend b = backend;
            if (b != null) {
                b.onAugment(augmentId, hook, listener);
                return;
            }
            synchronized (LOCK) {
                if (backend != null) {
                    backend.onAugment(augmentId, hook, listener);
                } else {
                    PENDING.add(r -> r.onAugment(augmentId, hook, listener));
                }
            }
        }

        @Override
        public void onEvent(TinkerEventType type, Consumer<TinkerEvent> listener) {
            ApiBackend b = backend;
            if (b != null) {
                b.onEvent(type, listener);
                return;
            }
            synchronized (LOCK) {
                if (backend != null) {
                    backend.onEvent(type, listener);
                } else {
                    PENDING.add(r -> r.onEvent(type, listener));
                }
            }
        }
    };

    private BarelyTinkeredApi() {}

    /** True once Barely Tinkered has initialized its runtime backend. */
    public static boolean isAvailable() {
        return backend != null;
    }

    /** Returns the registry handle for registering content and hooks. */
    public static BarelyTinkeredRegistry registry() {
        return REGISTRY;
    }

    /** Registers a plugin imperatively, or queues it until Barely Tinkered finishes initializing. */
    public static void registerPlugin(BarelyTinkeredPlugin plugin) {
        if (plugin == null) {
            return;
        }
        synchronized (LOCK) {
            if (backend != null) {
                invokePlugin(plugin);
            } else {
                PENDING.add(r -> invokePlugin(plugin));
            }
        }
    }

    /** Internal bootstrap called by Barely Tinkered on startup. Do not call from addon mods. */
    public static void installBackend(ApiBackend impl) {
        List<Consumer<BarelyTinkeredRegistry>> queued;
        boolean discover;
        synchronized (LOCK) {
            backend = impl;
            queued = new ArrayList<>(PENDING);
            PENDING.clear();
            discover = !pluginsDiscovered;
            pluginsDiscovered = true;
        }
        for (Consumer<BarelyTinkeredRegistry> action : queued) {
            try {
                action.accept(REGISTRY);
            } catch (Throwable t) {
                System.err.println("[BarelyTinkered API] Queued registration failed: " + t);
            }
        }
        if (discover) {
            ServiceLoader<BarelyTinkeredPlugin> loader = ServiceLoader.load(
                    BarelyTinkeredPlugin.class, BarelyTinkeredApi.class.getClassLoader());
            for (BarelyTinkeredPlugin plugin : loader) {
                invokePlugin(plugin);
            }
        }
    }

    private static void invokePlugin(BarelyTinkeredPlugin plugin) {
        try {
            plugin.register(REGISTRY);
        } catch (Throwable t) {
            String pid = "<unknown>";
            try {
                pid = plugin.id();
            } catch (Throwable ignored) {}
            System.err.println("[BarelyTinkered API] Plugin '" + pid + "' failed during registration: " + t);
        }
    }

    private static String add(String group, String json) {
        ApiBackend b = backend;
        if (b != null) {
            return b.add(group, json);
        }
        synchronized (LOCK) {
            if (backend != null) {
                return backend.add(group, json);
            }
            PENDING.add(r -> backend.add(group, json));
            return "";
        }
    }

    private static boolean remove(String group, String id) {
        ApiBackend b = backend;
        if (b != null) {
            return b.remove(group, id);
        }
        synchronized (LOCK) {
            if (backend != null) {
                return backend.remove(group, id);
            }
            PENDING.add(r -> backend.remove(group, id));
            return true;
        }
    }

    // --- Convenience static delegates ---

    public static String registerMaterial(MaterialBuilder builder) { return REGISTRY.registerMaterial(builder); }
    public static String registerPart(PartBuilder builder) { return REGISTRY.registerPart(builder); }
    public static String registerGearType(GearTypeBuilder builder) { return REGISTRY.registerGearType(builder); }
    public static String registerAssembly(AssemblyBuilder builder) { return REGISTRY.registerAssembly(builder); }
    public static String registerAugment(AugmentBuilder builder) { return REGISTRY.registerAugment(builder); }
    public static String registerAlloy(AlloyBuilder builder) { return REGISTRY.registerAlloy(builder); }

    public static boolean removeMaterial(String id) { return REGISTRY.removeMaterial(id); }
    public static boolean removePart(String id) { return REGISTRY.removePart(id); }
    public static boolean removeGearType(String id) { return REGISTRY.removeGearType(id); }
    public static boolean removeAssembly(String id) { return REGISTRY.removeAssembly(id); }
    public static boolean removeAugment(String id) { return REGISTRY.removeAugment(id); }
    public static boolean removeAlloy(String id) { return REGISTRY.removeAlloy(id); }

    public static void onTrait(String traitId, HookType hook, Consumer<HookContext> listener) { REGISTRY.onTrait(traitId, hook, listener); }
    public static void onAugment(String augmentId, HookType hook, Consumer<HookContext> listener) { REGISTRY.onAugment(augmentId, hook, listener); }
    public static void onEvent(TinkerEventType type, Consumer<TinkerEvent> listener) { REGISTRY.onEvent(type, listener); }

    // --- Queries ---

    public static List<String> materials() { return backend == null ? List.of() : backend.list(ApiBackend.GROUP_MATERIALS); }
    public static List<String> parts() { return backend == null ? List.of() : backend.list(ApiBackend.GROUP_PARTS); }
    public static List<String> gearTypes() { return backend == null ? List.of() : backend.list(ApiBackend.GROUP_GEAR_TYPES); }
    public static List<String> assemblies() { return backend == null ? List.of() : backend.list(ApiBackend.GROUP_ASSEMBLIES); }
    public static List<String> augments() { return backend == null ? List.of() : backend.list(ApiBackend.GROUP_AUGMENTS); }
    public static List<String> alloys() { return backend == null ? List.of() : backend.list(ApiBackend.GROUP_ALLOYS); }

    public static boolean hasMaterial(String id) { return backend != null && backend.has(ApiBackend.GROUP_MATERIALS, id); }
    public static boolean hasPart(String id) { return backend != null && backend.has(ApiBackend.GROUP_PARTS, id); }
    public static boolean hasGearType(String id) { return backend != null && backend.has(ApiBackend.GROUP_GEAR_TYPES, id); }
    public static boolean hasAssembly(String id) { return backend != null && backend.has(ApiBackend.GROUP_ASSEMBLIES, id); }
    public static boolean hasAugment(String id) { return backend != null && backend.has(ApiBackend.GROUP_AUGMENTS, id); }
    public static boolean hasAlloy(String id) { return backend != null && backend.has(ApiBackend.GROUP_ALLOYS, id); }
    public static int materialTier(String id) { return backend == null ? -1 : backend.materialTier(id); }

    /** Clears state between unit tests. Do not call at runtime. */
    public static void resetForTests() {
        synchronized (LOCK) {
            backend = null;
            PENDING.clear();
            pluginsDiscovered = false;
        }
    }
}
