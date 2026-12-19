package com.itmecasey.barelytinkered.script;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.compat.ViewerData;
import com.itmecasey.barelytinkered.core.AssemblyRecipeDef;
import com.itmecasey.barelytinkered.core.AugmentDef;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearInstanceData.ComputedGearStats;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.GearTypeDef;
import com.itmecasey.barelytinkered.core.MaterialDef;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The one scripting surface, exposed to ModJS and KubeJS scripts as {@code BarelyTinkered}. Methods take and return plain strings,
 * numbers, lists, maps, ItemStacks and small field objects.
 *
 * <p>Events: {@link #on}, {@link #onTrait}, {@link #onAugment}. Reads: {@link #gear}, {@link #partMaterial}, {@link #partId},
 * id lists and lookups. Builders: {@link #makePart}, {@link #makeAugment}, {@link #makeGear}, {@link #makeGearFromJson}.
 * Content: {@code add...} and {@link #remove} take the same JSON as a datapack file; they apply at once and survive every reload.
 */
public final class TinkerApi {
    private static final Gson GSON = new Gson();

    TinkerApi() {
        TinkerDataRegistry.instance().ensureLoadedFromClasspath();
    }

    /** Listens to an event: partCrafted, gearAssembled, gearRepaired, gearDisassembled, partSwapped, augmentSocketed, augmentExtracted or gearBroken. */
    public void on(String event, Consumer<ScriptEvents.Event> listener) {
        ScriptEvents.on(event, listener);
    }

    /** Listens to a gameplay hook ({@code attack}, {@code mine}, {@code kill}, {@code tick}, {@code hurt}) for a trait id. */
    public void onTrait(String traitId, String hook, Consumer<ScriptGameplayHooks.Context> listener) {
        ScriptGameplayHooks.onTrait(traitId, hook, listener);
    }

    /** Listens to a gameplay hook ({@code attack}, {@code mine}, {@code kill}, {@code tick}, {@code hurt}) for an augment id. */
    public void onAugment(String augmentId, String hook, Consumer<ScriptGameplayHooks.Context> listener) {
        ScriptGameplayHooks.onAugment(augmentId, hook, listener);
    }

    /** The gear data of a stack, or null when the stack is not modular gear. */
    public GearView gear(Object stack) {
        if (stack instanceof ItemStack s) {
            return TinkerStacks.readGear(s).map(GearView::new).orElse(null);
        }
        return null;
    }

    /** The material id of a part item stack, or an empty string when the stack is not a part. */
    public String partMaterial(Object stack) {
        return stack instanceof ItemStack s ? TinkerStacks.readPart(s).map(p -> p.materialId()).orElse("") : "";
    }

    /** The part id of a part item stack, or an empty string when the stack is not a part. */
    public String partId(Object stack) {
        return stack instanceof ItemStack s ? TinkerStacks.readPart(s).map(p -> p.partId()).orElse("") : "";
    }

    /** Builds a hydrated part stack for a built-in or script-defined part and material. */
    public ItemStack makePart(String partId, String materialId) {
        return TinkerStacks.createPartStack(partId, materialId);
    }

    /** Builds the catalyst/display item stack for a built-in or script-defined augment, or empty if unknown. */
    public ItemStack makeAugment(String augmentId) {
        String id = TinkerStacks.normalizeId(augmentId);
        AugmentDef def = TinkerDataRegistry.instance().getAugment(id).orElse(null);
        if (def == null) {
            return ItemStack.EMPTY;
        }
        ResourceLocation key = ResourceLocation.tryParse(def.displayItem());
        if (key == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(key).orElse(Items.AIR);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Builds a fully hydrated modular gear stack (built-in or custom gear type). */
    public ItemStack makeGear(String gearType, Object parts) {
        return makeGear(gearType, parts, Map.of());
    }

    /** Builds a fully hydrated modular gear stack with optional augments (map of augmentId -> level). */
    public ItemStack makeGear(String gearType, Object parts, Object augments) {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        List<PartInstance> partList = parsePartInstances(parts);
        if (partList.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Map<String, Integer> augMap = parseAugmentMap(augments);
        GearTypeDef custom = reg.getGearType(gearType).orElse(null);
        GearType base = custom != null ? custom.baseType() : GearType.fromItemId(gearType);
        String customId = custom != null ? custom.id() : "";
        ComputedGearStats stats = GearStatCalculator.compute(base, custom, partList, augMap, reg);
        GearInstanceData gear = new GearInstanceData(base, partList, augMap, 0, 0, false, stats, customId);
        return TinkerStacks.createGearStack(gear, 1);
    }

    /** Builds a fully hydrated modular gear stack from a JSON string ({gear_type, parts, augments}). */
    public ItemStack makeGearFromJson(String json) {
        try {
            JsonObject obj = GSON.fromJson(json, JsonObject.class);
            if (obj == null || !obj.has("parts")) {
                return ItemStack.EMPTY;
            }
            String gearType = obj.has("gear_type") ? obj.get("gear_type").getAsString() : "pickaxe";
            List<PartInstance> parts = new ArrayList<>();
            for (JsonElement el : obj.getAsJsonArray("parts")) {
                JsonObject p = el.getAsJsonObject();
                String pid = p.has("part_id") ? p.get("part_id").getAsString() : "";
                String mid = p.has("material_id") ? p.get("material_id").getAsString() : "iron";
                if (!pid.isBlank()) {
                    parts.add(new PartInstance(TinkerStacks.normalizeId(pid), TinkerStacks.normalizeMaterialId(mid)));
                }
            }
            Map<String, Integer> augs = new LinkedHashMap<>();
            if (obj.has("augments") && obj.get("augments").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("augments").entrySet()) {
                    augs.put(TinkerStacks.normalizeId(e.getKey()), e.getValue().getAsInt());
                }
            }
            return makeGear(gearType, parts, augs);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    private static List<PartInstance> parsePartInstances(Object raw) {
        List<PartInstance> out = new ArrayList<>();
        if (raw instanceof Iterable<?> it) {
            for (Object elem : it) {
                addPartEntry(out, elem);
            }
        } else if (raw instanceof Object[] arr) {
            for (Object elem : arr) {
                addPartEntry(out, elem);
            }
        }
        return out;
    }

    private static void addPartEntry(List<PartInstance> out, Object elem) {
        if (elem instanceof PartInstance pi) {
            out.add(new PartInstance(TinkerStacks.normalizeId(pi.partId()), TinkerStacks.normalizeMaterialId(pi.materialId())));
        } else if (elem instanceof ItemStack s) {
            TinkerStacks.readPart(s).ifPresent(out::add);
        } else if (elem instanceof Map<?, ?> m) {
            Object p = m.containsKey("part_id") ? m.get("part_id") : m.get("partId");
            Object mat = m.containsKey("material_id") ? m.get("material_id") : m.get("materialId");
            if (p != null) {
                out.add(new PartInstance(TinkerStacks.normalizeId(String.valueOf(p)),
                        TinkerStacks.normalizeMaterialId(mat == null ? "iron" : String.valueOf(mat))));
            }
        }
    }

    private static Map<String, Integer> parseAugmentMap(Object raw) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (e.getKey() == null || e.getValue() == null) continue;
                int lvl = e.getValue() instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(e.getValue()));
                out.put(TinkerStacks.normalizeId(String.valueOf(e.getKey())), lvl);
            }
        }
        return out;
    }

    public List<String> materials() {
        return ids(TinkerDataRegistry.instance().allMaterials().stream().map(MaterialDef::id).toList());
    }

    public List<String> parts() {
        return ids(TinkerDataRegistry.instance().allParts().stream().map(PartDef::id).toList());
    }

    public List<String> augments() {
        return ids(TinkerDataRegistry.instance().allAugments().stream().map(AugmentDef::id).toList());
    }

    public List<String> alloys() {
        return ids(TinkerDataRegistry.instance().allAlloys().stream().map(a -> a.id()).toList());
    }

    public List<String> gearTypes() {
        return ids(TinkerDataRegistry.instance().allGearTypes().stream().map(GearTypeDef::id).toList());
    }

    public List<String> assemblies() {
        return ids(TinkerDataRegistry.instance().allAssemblies().stream().map(AssemblyRecipeDef::id).toList());
    }

    /** Tier of a material, or -1 when it does not exist. */
    public int materialTier(String id) {
        return TinkerDataRegistry.instance().getMaterial(id).map(MaterialDef::tier).orElse(-1);
    }

    public boolean hasMaterial(String id) {
        return TinkerDataRegistry.instance().getMaterial(id).isPresent();
    }

    public boolean hasPart(String id) {
        return TinkerDataRegistry.instance().getPart(id).isPresent();
    }

    public boolean hasAugment(String id) {
        return TinkerDataRegistry.instance().getAugment(id).isPresent();
    }

    public boolean hasGearType(String id) {
        return TinkerDataRegistry.instance().getGearType(id).isPresent();
    }

    public boolean hasAssembly(String id) {
        return TinkerDataRegistry.instance().getAssembly(id).isPresent();
    }

    /** Adds or replaces a material from datapack-format JSON text. Returns an empty string, or why it was rejected. */
    public String addMaterial(String json) {
        return change(ScriptContent.add(ScriptContent.MATERIALS, json));
    }

    public String addPart(String json) {
        return change(ScriptContent.add(ScriptContent.PARTS, json));
    }

    public String addAugment(String json) {
        return change(ScriptContent.add(ScriptContent.AUGMENTS, json));
    }

    public String addAlloy(String json) {
        return change(ScriptContent.add(ScriptContent.ALLOYS, json));
    }

    public String addGearType(String json) {
        return change(ScriptContent.add(ScriptContent.GEAR_TYPES, json));
    }

    public String addAssembly(String json) {
        return change(ScriptContent.add(ScriptContent.ASSEMBLIES, json));
    }

    /** Removes a definition. {@code kind} is material, part, augment, alloy, gear_type or assembly. */
    public boolean remove(String kind, String id) {
        String group = switch (kind == null ? "" : kind) {
            case "material" -> ScriptContent.MATERIALS;
            case "part" -> ScriptContent.PARTS;
            case "augment" -> ScriptContent.AUGMENTS;
            case "alloy" -> ScriptContent.ALLOYS;
            case "gear_type" -> ScriptContent.GEAR_TYPES;
            case "assembly" -> ScriptContent.ASSEMBLIES;
            default -> "";
        };
        boolean done = !group.isEmpty() && ScriptContent.remove(group, id);
        if (done) {
            change("");
        }
        return done;
    }

    private static String change(String error) {
        if (error.isEmpty()) {
            try {
                TinkerDataRegistry.instance().refresh();
                com.itmecasey.barelytinkered.data.TinkerSync.rememberCurrent();
                ViewerData.reset();
            } catch (RuntimeException e) {
                return String.valueOf(e.getMessage());
            }
        }
        return error;
    }

    private static List<String> ids(List<String> in) {
        return new ArrayList<>(in);
    }
}
