package com.itmecasey.barelytinkered.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.client.render.MaterialPalette;
import com.itmecasey.barelytinkered.script.ScriptContent;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Central data-driven registry for materials, parts, augments, and alloy recipes. */
public final class TinkerDataRegistry {
    private static final Gson GSON = new GsonBuilder().create();
    private static final TinkerDataRegistry INSTANCE = new TinkerDataRegistry();

    private final boolean applyScripts;

    private volatile Map<String, MaterialDef> materials = Map.of();
    private volatile Map<String, PartDef> parts = Map.of();
    private volatile Map<String, AugmentDef> augments = Map.of();
    private volatile Map<String, AlloyRecipeDef> alloys = Map.of();
    private volatile Map<String, GearTypeDef> gearTypes = Map.of();
    private volatile Map<String, AssemblyRecipeDef> assemblies = Map.of();

    public TinkerDataRegistry() {
        this(true);
    }

    private TinkerDataRegistry(boolean applyScripts) {
        this.applyScripts = applyScripts;
    }

    public static TinkerDataRegistry instance() {
        return INSTANCE;
    }

    /** A snapshot for item registration, where definitions must match across clients and servers. */
    public static TinkerDataRegistry bundledDefinitions() {
        TinkerDataRegistry bundled = new TinkerDataRegistry(false);
        bundled.reloadFromClasspath();
        return bundled;
    }

    public synchronized void ensureLoadedFromClasspath() {
        if (!materials.isEmpty() && !parts.isEmpty()) {
            return;
        }
        reloadFromClasspath();
    }

    public synchronized void reloadFromClasspath() {
        ClassLoader cl = TinkerDataRegistry.class.getClassLoader();
        try (InputStream manifestStream = cl.getResourceAsStream("data/barelytinkered/barely_tinkered/manifest.json")) {
            if (manifestStream == null) {
                BarelyTinkered.LOGGER.warn("Missing bundled barely_tinkered/manifest.json on classpath");
                return;
            }
            JsonObject manifest = GSON.fromJson(new InputStreamReader(manifestStream, StandardCharsets.UTF_8), JsonObject.class);
            Map<String, JsonObject> matJsons = readGroup(cl, manifest.getAsJsonArray("materials"), "materials");
            Map<String, JsonObject> partJsons = readGroup(cl, manifest.getAsJsonArray("parts"), "parts");
            Map<String, JsonObject> augJsons = readGroup(cl, manifest.getAsJsonArray("augments"), "augments");
            Map<String, JsonObject> alloyJsons = readGroup(cl, manifest.getAsJsonArray("alloy_recipes"), "alloy_recipes");
            Map<String, JsonObject> gearTypeJsons = readGroup(cl, manifest.getAsJsonArray("gear_types"), "gear_types");
            Map<String, JsonObject> assemblyJsons = readGroup(cl, manifest.getAsJsonArray("assemblies"), "assemblies");
            reloadFromJsonObjects(matJsons.values(), partJsons.values(), augJsons.values(), alloyJsons.values(),
                    gearTypeJsons.values(), assemblyJsons.values());
        } catch (Exception e) {
            BarelyTinkered.LOGGER.error("Failed loading bundled Barely Tinkered data", e);
        }
    }

    private Map<String, JsonObject> readGroup(ClassLoader cl, JsonArray names, String folder) {
        Map<String, JsonObject> map = new LinkedHashMap<>();
        if (names == null) {
            return map;
        }
        for (JsonElement el : names) {
            String file = el.getAsString();
            String path = "data/barelytinkered/barely_tinkered/" + folder + "/" + file + ".json";
            try (InputStream in = cl.getResourceAsStream(path)) {
                if (in != null) {
                    map.put(file, GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class));
                }
            } catch (Exception e) {
                BarelyTinkered.LOGGER.warn("Failed reading {}", path, e);
            }
        }
        return map;
    }

    /** The definitions as loaded (datapacks), before script changes are laid over them. */
    private volatile List<List<JsonObject>> loadedJson = List.of(List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    /** The definitions the registry was built from, script changes included; what multiplayer clients receive. */
    private volatile List<List<JsonObject>> effectiveJson = List.of(List.of(), List.of(), List.of(), List.of(), List.of(), List.of());

    /** Rebuilds the registry from the last loaded definitions, so changed script content takes effect. */
    public synchronized void refresh() {
        List<List<JsonObject>> l = loadedJson;
        if (l.get(0).isEmpty() && l.get(1).isEmpty()) {
            reloadFromClasspath();      // nothing has been loaded yet (a startup script ran first): load the bundled data with the script changes on top
            return;
        }
        reloadFromJsonObjects(l.get(0), l.get(1), l.get(2), l.get(3), l.get(4), l.get(5));
    }

    /** Materials, parts, augments, alloys, gear types and assemblies as JSON after script changes: the lists clients are sent. */
    public List<List<JsonObject>> effectiveJson() {
        return effectiveJson;
    }

    public synchronized void reloadFromJsonObjects(
            Collection<JsonObject> loadedMaterials,
            Collection<JsonObject> loadedParts,
            Collection<JsonObject> loadedAugments,
            Collection<JsonObject> loadedAlloys
    ) {
        reloadFromJsonObjects(loadedMaterials, loadedParts, loadedAugments, loadedAlloys, List.of(), List.of());
    }

    public synchronized void reloadFromJsonObjects(
            Collection<JsonObject> loadedMaterials,
            Collection<JsonObject> loadedParts,
            Collection<JsonObject> loadedAugments,
            Collection<JsonObject> loadedAlloys,
            Collection<JsonObject> loadedGearTypes,
            Collection<JsonObject> loadedAssemblies
    ) {
        this.loadedJson = List.of(
                List.copyOf(loadedMaterials),
                List.copyOf(loadedParts),
                List.copyOf(loadedAugments),
                List.copyOf(loadedAlloys),
                List.copyOf(loadedGearTypes),
                List.copyOf(loadedAssemblies)
        );
        List<JsonObject> materialObjs = applyScriptChanges(ScriptContent.MATERIALS, loadedMaterials);
        List<JsonObject> partObjs = applyScriptChanges(ScriptContent.PARTS, loadedParts);
        List<JsonObject> augmentObjs = applyScriptChanges(ScriptContent.AUGMENTS, loadedAugments);
        List<JsonObject> alloyObjs = applyScriptChanges(ScriptContent.ALLOYS, loadedAlloys);
        List<JsonObject> gearTypeObjs = applyScriptChanges(ScriptContent.GEAR_TYPES, loadedGearTypes);
        List<JsonObject> assemblyObjs = applyScriptChanges(ScriptContent.ASSEMBLIES, loadedAssemblies);
        Map<String, MaterialDef> newMats = new LinkedHashMap<>();
        for (JsonObject obj : materialObjs) {
            MaterialDef m = parseMaterial(obj);
            newMats.put(m.id(), m);
        }
        Map<String, PartDef> newParts = new LinkedHashMap<>();
        for (JsonObject obj : partObjs) {
            PartDef p = parsePart(obj);
            newParts.put(p.id(), p);
        }
        Map<String, AugmentDef> newAugs = new LinkedHashMap<>();
        for (JsonObject obj : augmentObjs) {
            AugmentDef a = parseAugment(obj);
            newAugs.put(a.id(), a);
        }
        Map<String, AlloyRecipeDef> newAlloys = new LinkedHashMap<>();
        for (JsonObject obj : alloyObjs) {
            AlloyRecipeDef r = parseAlloy(obj);
            newAlloys.put(r.id(), r);
        }
        Map<String, GearTypeDef> newGearTypes = new LinkedHashMap<>();
        for (JsonObject obj : gearTypeObjs) {
            GearTypeDef g = parseGearType(obj);
            newGearTypes.put(g.id(), g);
        }
        Map<String, AssemblyRecipeDef> newAssemblies = new LinkedHashMap<>();
        for (JsonObject obj : assemblyObjs) {
            AssemblyRecipeDef a = parseAssembly(obj);
            newAssemblies.put(a.id(), a);
        }
        this.materials = Collections.unmodifiableMap(newMats);
        this.parts = Collections.unmodifiableMap(newParts);
        this.augments = Collections.unmodifiableMap(newAugs);
        this.alloys = Collections.unmodifiableMap(newAlloys);
        this.gearTypes = Collections.unmodifiableMap(newGearTypes);
        this.assemblies = Collections.unmodifiableMap(newAssemblies);
        this.effectiveJson = List.of(materialObjs, partObjs, augmentObjs, alloyObjs, gearTypeObjs, assemblyObjs);
    }

    private List<JsonObject> applyScriptChanges(String group, Collection<JsonObject> definitions) {
        return applyScripts ? ScriptContent.apply(group, definitions) : List.copyOf(definitions);
    }

    public Optional<MaterialDef> getMaterial(String id) {
        return Optional.ofNullable(materials.get(id));
    }

    public Optional<PartDef> getPart(String id) {
        return Optional.ofNullable(parts.get(id));
    }

    public Optional<AugmentDef> getAugment(String id) {
        return Optional.ofNullable(augments.get(id));
    }

    public Optional<AlloyRecipeDef> getAlloy(String id) {
        return Optional.ofNullable(alloys.get(id));
    }

    public Optional<GearTypeDef> getGearType(String id) {
        if (id == null || id.isEmpty()) {
            return Optional.empty();
        }
        GearTypeDef direct = gearTypes.get(id);
        if (direct != null) {
            return Optional.of(direct);
        }
        return id.contains(":") ? Optional.empty() : Optional.ofNullable(gearTypes.get(BarelyTinkered.MODID + ":" + id));
    }

    public Optional<AssemblyRecipeDef> getAssembly(String id) {
        return Optional.ofNullable(assemblies.get(id));
    }

    public Collection<GearTypeDef> allGearTypes() {
        return gearTypes.values();
    }

    public Collection<AssemblyRecipeDef> allAssemblies() {
        return assemblies.values();
    }

    public Optional<AugmentDef> findAugmentByItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return Optional.empty();
        }
        for (AugmentDef a : augments.values()) {
            if (itemId.equals(a.displayItem())) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    public Collection<MaterialDef> allMaterials() {
        return materials.values();
    }

    public Collection<PartDef> allParts() {
        return parts.values();
    }

    public List<PartDef> partsForStation(StationType station) {
        return parts.values().stream().filter(p -> p.station() == station).toList();
    }

    public Collection<AugmentDef> allAugments() {
        return augments.values();
    }

    public Collection<AlloyRecipeDef> allAlloys() {
        return alloys.values();
    }

    public Optional<MaterialDef> findMaterialForItem(String itemId, Set<String> itemTags) {
        for (MaterialDef m : materials.values()) {
            if (!m.craftable()) {
                continue;
            }
            if (m.ingredientItems().contains(itemId)) {
                return Optional.of(m);
            }
            for (String tag : m.ingredientTags()) {
                if (itemTags.contains(tag)) {
                    return Optional.of(m);
                }
            }
        }
        return Optional.empty();
    }

    public static MaterialDef parseMaterial(JsonObject obj) {
        String id = obj.get("id").getAsString();
        int tier = getInt(obj, "tier", 1);
        JsonObject palObj = obj.getAsJsonObject("color_palette");
        MaterialPalette palette = new MaterialPalette(
                id,
                MaterialPalette.parseHexRgb(palObj.get("shadow").getAsString()),
                MaterialPalette.parseHexRgb(palObj.get("primary").getAsString()),
                MaterialPalette.parseHexRgb(palObj.get("highlight").getAsString())
        );

        List<String> items = new ArrayList<>();
        List<String> tags = new ArrayList<>();
        if (obj.has("ingredient")) {
            collectIngredient(obj.get("ingredient"), items, tags);
        }
        if (obj.has("ingredients") && obj.get("ingredients").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("ingredients")) {
                collectIngredient(el, items, tags);
            }
        }
        boolean craftable = !obj.has("craftable") || obj.get("craftable").getAsBoolean();
        boolean requiresExternal = obj.has("requires_external_tag") && obj.get("requires_external_tag").getAsBoolean();

        Map<String, MaterialDef.CategoryStats> partMap = new LinkedHashMap<>();
        if (obj.has("parts") && obj.get("parts").isJsonObject()) {
            JsonObject partsObj = obj.getAsJsonObject("parts");
            for (Map.Entry<String, JsonElement> entry : partsObj.entrySet()) {
                partMap.put(entry.getKey(), parseCategoryStats(entry.getValue().getAsJsonObject()));
            }
        }
        return new MaterialDef(id, tier, palette, List.copyOf(items), List.copyOf(tags), craftable, requiresExternal, Collections.unmodifiableMap(partMap));
    }

    private static void collectIngredient(JsonElement el, List<String> items, List<String> tags) {
        if (el == null || !el.isJsonObject()) {
            return;
        }
        JsonObject ing = el.getAsJsonObject();
        if (ing.has("item")) {
            items.add(ing.get("item").getAsString());
        }
        if (ing.has("tag")) {
            tags.add(ing.get("tag").getAsString());
        }
    }

    private static MaterialDef.CategoryStats parseCategoryStats(JsonObject s) {
        List<TraitInstance> traits = new ArrayList<>();
        if (s.has("traits") && s.get("traits").isJsonArray()) {
            for (JsonElement el : s.getAsJsonArray("traits")) {
                JsonObject t = el.getAsJsonObject();
                traits.add(new TraitInstance(t.get("id").getAsString(), getInt(t, "level", 1)));
            }
        }
        return new MaterialDef.CategoryStats(
                getInt(s, "durability", 0),
                getDouble(s, "durability_multiplier", 0.0),
                getInt(s, "durability_flat", 0),
                getDouble(s, "mining_speed", 0.0),
                getDouble(s, "mining_speed_multiplier", 0.0),
                parseMiningLevel(s.get("mining_level")),
                getDouble(s, "attack_damage", 0.0),
                getDouble(s, "attack_speed", 0.0),
                getDouble(s, "attack_speed_multiplier", 0.0),
                getDouble(s, "armor", 0.0),
                getDouble(s, "toughness", 0.0),
                getDouble(s, "knockback_resistance", 0.0),
                getDouble(s, "movement_speed", 0.0),
                getDouble(s, "projectile_reduction", 0.0),
                getDouble(s, "draw_speed", 0.0),
                getDouble(s, "projectile_velocity", 0.0),
                getInt(s, "upgrade_slots", 0),
                List.copyOf(traits)
        );
    }

    private static int parseMiningLevel(JsonElement el) {
        if (el == null || el.isJsonNull()) {
            return 0;
        }
        if (el.getAsJsonPrimitive().isNumber()) {
            return el.getAsInt();
        }
        return switch (el.getAsString()) {
            case "minecraft:wood", "wood" -> 0;
            case "minecraft:stone", "stone" -> 1;
            case "minecraft:iron", "iron" -> 2;
            case "minecraft:diamond", "diamond" -> 3;
            case "minecraft:netherite", "netherite" -> 4;
            default -> 2;
        };
    }

    public static PartDef parsePart(JsonObject obj) {
        String id = obj.get("id").getAsString();
        StationType station = StationType.fromId(obj.has("station") ? obj.get("station").getAsString() : "part_bench");
        String category = obj.get("category").getAsString();
        String armorSlot = obj.has("armor_slot") ? obj.get("armor_slot").getAsString() : "";
        int materialCost = getInt(obj, "material_cost", 1);
        int renderLayer = getInt(obj, "render_layer", 1);
        int baseSlots = getInt(obj, "base_upgrade_slots", 0);

        PartDef.StatWeights weights = PartDef.StatWeights.IDENTITY;
        if (obj.has("stat_weights") && obj.get("stat_weights").isJsonObject()) {
            JsonObject w = obj.getAsJsonObject("stat_weights");
            weights = new PartDef.StatWeights(
                    getDouble(w, "durability", 1.0),
                    getDouble(w, "mining_speed", 1.0),
                    getDouble(w, "attack_damage", 1.0),
                    getDouble(w, "attack_speed", 1.0),
                    getDouble(w, "armor", 1.0),
                    getDouble(w, "toughness", 1.0)
            );
        }
        PartDef.InnateProperties innate = PartDef.InnateProperties.NONE;
        if (obj.has("innate_properties") && obj.get("innate_properties").isJsonObject()) {
            JsonObject p = obj.getAsJsonObject("innate_properties");
            innate = new PartDef.InnateProperties(
                    getInt(p, "native_aoe_width", 1),
                    getInt(p, "native_aoe_height", 1),
                    getInt(p, "native_aoe_depth", 1),
                    getInt(p, "batch_size", 1)
            );
        }
        String modelTemplate = obj.has("model_template") && !obj.get("model_template").isJsonNull()
                ? obj.get("model_template").getAsString() : "";
        return new PartDef(id, station, category, armorSlot, materialCost, renderLayer, baseSlots, weights, innate, modelTemplate);
    }

    public static AugmentDef parseAugment(JsonObject obj) {
        String id = obj.get("id").getAsString();
        String displayItem = obj.get("display_item").getAsString();
        int maxLevel = getInt(obj, "max_level", 1);
        int slotCost = getInt(obj, "slot_cost_per_level", 1);
        List<String> cats = stringList(obj.getAsJsonArray("applicable_categories"));
        List<String> inc = stringList(obj.getAsJsonArray("incompatible_with"));

        JsonObject eff = obj.getAsJsonObject("effect");
        String effectType = eff.get("type").getAsString();
        String ench = eff.has("enchantment_equivalent") ? eff.get("enchantment_equivalent").getAsString() : "";
        List<Map<String, Double>> levels = new ArrayList<>();
        if (eff.has("levels") && eff.get("levels").isJsonArray()) {
            for (JsonElement el : eff.getAsJsonArray("levels")) {
                Map<String, Double> map = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> kv : el.getAsJsonObject().entrySet()) {
                    if (kv.getValue().isJsonPrimitive() && kv.getValue().getAsJsonPrimitive().isNumber()) {
                        map.put(kv.getKey(), kv.getValue().getAsDouble());
                    }
                }
                levels.add(Collections.unmodifiableMap(map));
            }
        }
        boolean permanent = obj.has("permanent") && obj.get("permanent").getAsBoolean();
        boolean randomLevel = obj.has("random_level") && obj.get("random_level").getAsBoolean();
        int bonusSlots = getInt(obj, "bonus_slots", 0);
        boolean flatSlotCost = obj.has("flat_slot_cost") && obj.get("flat_slot_cost").getAsBoolean();
        return new AugmentDef(id, displayItem, maxLevel, slotCost, cats, inc, effectType, ench, List.copyOf(levels), permanent, randomLevel, bonusSlots, flatSlotCost);
    }

    public static AlloyRecipeDef parseAlloy(JsonObject obj) {
        String id = obj.get("id").getAsString();
        String resultItem = obj.get("result_item").getAsString();
        int resultCount = getInt(obj, "result_count", 1);
        String resultMaterial = obj.has("result_material") ? obj.get("result_material").getAsString() : "";
        boolean requiresFlux = !obj.has("requires_flux") || obj.get("requires_flux").getAsBoolean();
        int duration = Math.max(20, getInt(obj, "duration", 200));
        List<AlloyRecipeDef.IngredientSpec> inputs = new ArrayList<>();
        for (JsonElement el : obj.getAsJsonArray("inputs")) {
            JsonObject in = el.getAsJsonObject();
            inputs.add(new AlloyRecipeDef.IngredientSpec(
                    in.has("item") ? in.get("item").getAsString() : "",
                    in.has("tag") ? in.get("tag").getAsString() : "",
                    getInt(in, "count", 1)
            ));
        }
        return new AlloyRecipeDef(id, resultItem, resultCount, resultMaterial, List.copyOf(inputs), requiresFlux, duration);
    }

    public static GearTypeDef parseGearType(JsonObject obj) {
        String id = obj.get("id").getAsString();
        String baseStr = obj.has("base_type") && !obj.get("base_type").isJsonNull()
                ? obj.get("base_type").getAsString() : "sword";
        GearType base = GearType.fromItemId(baseStr);
        String displayName = obj.has("display_name") && !obj.get("display_name").isJsonNull()
                ? obj.get("display_name").getAsString() : "";
        Set<String> cats = obj.has("categories") && obj.get("categories").isJsonArray()
                ? Set.copyOf(stringList(obj.getAsJsonArray("categories")))
                : base.categories();
        int outputCount = getInt(obj, "output_count", base.outputCount());
        double damageBonus = getDouble(obj, "damage_bonus", 0.0);
        double attackSpeedBonus = getDouble(obj, "attack_speed_bonus", 0.0);
        double durabilityMult = getDouble(obj, "durability_multiplier", 1.0);
        double miningSpeedMult = getDouble(obj, "mining_speed_multiplier", 1.0);
        double armorBonus = getDouble(obj, "armor_bonus", 0.0);
        double toughnessBonus = getDouble(obj, "toughness_bonus", 0.0);
        int aoeW = getInt(obj, "aoe_width", 1);
        int aoeH = getInt(obj, "aoe_height", 1);
        int aoeD = getInt(obj, "aoe_depth", 1);
        int bonusSlots = getInt(obj, "bonus_upgrade_slots", 0);
        String group = obj.has("group") && !obj.get("group").isJsonNull()
                ? obj.get("group").getAsString() : GearTypeDef.defaultGroup(base);
        return new GearTypeDef(id, displayName, base, cats, outputCount, damageBonus, attackSpeedBonus,
                durabilityMult, miningSpeedMult, armorBonus, toughnessBonus, aoeW, aoeH, aoeD, bonusSlots, group);
    }

    public static AssemblyRecipeDef parseAssembly(JsonObject obj) {
        String id = obj.get("id").getAsString();
        String gearType = obj.get("gear_type").getAsString();
        String label = obj.has("label") && !obj.get("label").isJsonNull() ? obj.get("label").getAsString() : "";
        String group = obj.has("group") && !obj.get("group").isJsonNull() ? obj.get("group").getAsString() : "";
        List<List<String>> required = new ArrayList<>();
        if (obj.has("required_slots") && obj.get("required_slots").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("required_slots")) {
                if (el.isJsonArray()) {
                    List<String> slot = new ArrayList<>();
                    for (JsonElement alt : el.getAsJsonArray()) {
                        slot.add(AssemblyRecipeDef.normalizePartId(alt.getAsString()));
                    }
                    if (!slot.isEmpty()) {
                        required.add(List.copyOf(slot));
                    }
                } else if (el.isJsonPrimitive()) {
                    required.add(List.of(AssemblyRecipeDef.normalizePartId(el.getAsString())));
                }
            }
        }
        List<String> optional = new ArrayList<>();
        if (obj.has("optional_parts") && obj.get("optional_parts").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("optional_parts")) {
                optional.add(AssemblyRecipeDef.normalizePartId(el.getAsString()));
            }
        }
        if (required.isEmpty()) {
            throw new IllegalArgumentException("assembly recipe " + id + " needs at least one required_slots entry");
        }
        int outputCount = getInt(obj, "output_count", 0);
        return new AssemblyRecipeDef(id, gearType, label, group, List.copyOf(required), List.copyOf(optional), outputCount);
    }

    private static List<String> stringList(JsonArray arr) {
        if (arr == null) {
            return List.of();
        }
        List<String> list = new ArrayList<>(arr.size());
        for (JsonElement el : arr) {
            list.add(el.getAsString());
        }
        return List.copyOf(list);
    }

    private static int getInt(JsonObject obj, String key, int def) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsInt() : def;
    }

    private static double getDouble(JsonObject obj, String key, double def) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsDouble() : def;
    }
}
