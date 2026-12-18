import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GeneratePartItems26 {
    public static void main(String[] args) throws IOException {
        Path items = Path.of(args[0], "assets", "barelytinkered", "items", "parts");
        TinkerDataRegistry registry = TinkerDataRegistry.bundledDefinitions();
        if (registry.allParts().isEmpty() || registry.allMaterials().isEmpty()) {
            throw new IllegalStateException("Bundled part and material definitions are required to generate item definitions");
        }
        for (var part : registry.allParts()) {
            String partPath = part.id().substring(part.id().indexOf(':') + 1);
            for (var material : registry.allMaterials()) {
                if (!GearStatCalculator.supportsPart(material, part)) {
                    continue;
                }
                String materialPath = material.id().substring(material.id().indexOf(':') + 1);
                int tint = brightenTint(material.palette().highlightRgb());
                Path def = items.resolve(materialPath).resolve(partPath + ".json");
                Files.createDirectories(def.getParent());
                Files.writeString(def,
                        "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"barelytinkered:item/part/" + partPath
                        + "\",\"tints\":[{\"type\":\"minecraft:custom_model_data\",\"index\":0,\"default\":" + tint + "}]}}\n");
            }
        }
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
