import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.MaterialDef;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class GeneratePartItems26 {
    private static final String[] DEFAULT_MATERIALS = {"iron", "wood", "leather", "string", "flint", "wool"};

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        Path itemDefs = root.resolve("assets").resolve("barelytinkered").resolve("items");
        Path legacyParts = itemDefs.resolve("parts");
        TinkerDataRegistry registry = TinkerDataRegistry.bundledDefinitions();
        if (registry.allParts().isEmpty() || registry.allMaterials().isEmpty()) {
            throw new IllegalStateException("Bundled part and material definitions are required to generate item definitions");
        }
        List<String> legacyEntries = new ArrayList<>();
        legacyEntries.add("    \"barelytinkered:modular_part\"");
        for (GearType gt : GearType.values()) {
            legacyEntries.add("    {\"id\":\"barelytinkered:" + gt.legacyItemId() + "\",\"required\":false}");
        }
        for (var part : registry.allParts()) {
            String partPath = part.id().substring(part.id().indexOf(':') + 1);
            MaterialDef defaultMat = defaultMaterial(part, registry);
            int defaultTint = defaultMat == null ? 0xFFFFFF : brightenTint(defaultMat.palette().highlightRgb());
            Path shapeDef = itemDefs.resolve(partPath + ".json");
            Files.createDirectories(shapeDef.getParent());
            Files.writeString(shapeDef,
                    "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"barelytinkered:item/part/" + partPath
                    + "\",\"tints\":[{\"type\":\"minecraft:custom_model_data\",\"index\":0,\"default\":" + defaultTint + "}]}}\n");
            for (var material : registry.allMaterials()) {
                if (!GearStatCalculator.supportsPart(material, part)) {
                    continue;
                }
                String materialPath = material.id().substring(material.id().indexOf(':') + 1);
                int tint = brightenTint(material.palette().highlightRgb());
                Path def = legacyParts.resolve(materialPath).resolve(partPath + ".json");
                Files.createDirectories(def.getParent());
                Files.writeString(def,
                        "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"barelytinkered:item/part/" + partPath
                        + "\",\"tints\":[{\"type\":\"minecraft:custom_model_data\",\"index\":0,\"default\":" + tint + "}]}}\n");
                legacyEntries.add("    \"barelytinkered:parts/" + materialPath + "/" + partPath + "\"");
            }
        }
        Path legacyTag = root.resolve("data").resolve("barelytinkered").resolve("tags").resolve("item").resolve("legacy_items.json");
        Files.createDirectories(legacyTag.getParent());
        Files.writeString(legacyTag, "{\n  \"replace\": false,\n  \"values\": [\n" + String.join(",\n", legacyEntries) + "\n  ]\n}\n");
    }

    private static MaterialDef defaultMaterial(PartDef part, TinkerDataRegistry registry) {
        for (String name : DEFAULT_MATERIALS) {
            var mat = registry.getMaterial("barelytinkered:" + name).orElse(null);
            if (mat != null && GearStatCalculator.supportsPart(mat, part)) {
                return mat;
            }
        }
        for (var mat : registry.allMaterials()) {
            if (GearStatCalculator.supportsPart(mat, part)) {
                return mat;
            }
        }
        return null;
    }

    private static int brightenTint(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(1, Math.max(r, Math.max(g, b)));
        float scale = 255.0F / max;
        return (Math.min(255, Math.round(r * scale)) << 16)
                | (Math.min(255, Math.round(g * scale)) << 8)
                | Math.min(255, Math.round(b * scale));
    }
}
