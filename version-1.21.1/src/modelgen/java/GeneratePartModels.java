import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class GeneratePartModels {
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        Path itemModels = root.resolve("assets").resolve("barelytinkered").resolve("models").resolve("item");
        Path legacyParts = itemModels.resolve("parts");
        TinkerDataRegistry registry = TinkerDataRegistry.bundledDefinitions();
        if (registry.allParts().isEmpty() || registry.allMaterials().isEmpty()) {
            throw new IllegalStateException("Bundled part and material definitions are required to generate item models");
        }
        List<String> legacyEntries = new ArrayList<>();
        legacyEntries.add("    \"barelytinkered:modular_part\"");
        for (GearType gt : GearType.values()) {
            legacyEntries.add("    {\"id\":\"barelytinkered:" + gt.legacyItemId() + "\",\"required\":false}");
        }
        for (var part : registry.allParts()) {
            String partPath = part.id().substring(part.id().indexOf(':') + 1);
            Path shapeModel = itemModels.resolve(partPath + ".json");
            Files.createDirectories(shapeModel.getParent());
            Files.writeString(shapeModel, "{\"parent\":\"barelytinkered:item/part/" + partPath + "\"}\n");
            for (var material : registry.allMaterials()) {
                if (!GearStatCalculator.supportsPart(material, part)) {
                    continue;
                }
                String materialPath = material.id().substring(material.id().indexOf(':') + 1);
                Path model = legacyParts.resolve(materialPath).resolve(partPath + ".json");
                Files.createDirectories(model.getParent());
                Files.writeString(model, "{\"parent\":\"barelytinkered:item/part/" + partPath + "\"}\n");
                legacyEntries.add("    \"barelytinkered:parts/" + materialPath + "/" + partPath + "\"");
            }
        }
        Path legacyTag = root.resolve("data").resolve("barelytinkered").resolve("tags").resolve("item").resolve("legacy_items.json");
        Files.createDirectories(legacyTag.getParent());
        Files.writeString(legacyTag, "{\n  \"replace\": false,\n  \"values\": [\n" + String.join(",\n", legacyEntries) + "\n  ]\n}\n");
    }
}
