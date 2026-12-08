package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.core.AugmentDef;
import com.itmecasey.barelytinkered.core.MaterialDef;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;

/**
 * The one scripting surface, exposed to ModJS and KubeJS scripts as {@code BarelyTinkered}. Methods take and return plain strings,
 * numbers, lists and small field objects.
 *
 * <p>Events: {@link #on}. Reads: {@link #gear}, {@link #partMaterial}, the id lists and {@link #material}. Content: the
 * {@code add...} and {@link #remove} methods take the same JSON as a datapack file; they apply at once and again after every reload.
 */
public final class TinkerApi {
    TinkerApi() {
        TinkerDataRegistry.instance().ensureLoadedFromClasspath();
    }

    /** Listens to an event: partCrafted, gearAssembled, gearRepaired, gearDisassembled, partSwapped, augmentSocketed, augmentExtracted or gearBroken. */
    public void on(String event, Consumer<ScriptEvents.Event> listener) {
        ScriptEvents.on(event, listener);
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

    /** Removes a definition. {@code kind} is material, part, augment or alloy. */
    public boolean remove(String kind, String id) {
        String group = switch (kind == null ? "" : kind) {
            case "material" -> ScriptContent.MATERIALS;
            case "part" -> ScriptContent.PARTS;
            case "augment" -> ScriptContent.AUGMENTS;
            case "alloy" -> ScriptContent.ALLOYS;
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
