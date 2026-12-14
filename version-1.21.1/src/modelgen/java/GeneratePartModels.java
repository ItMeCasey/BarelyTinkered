import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GeneratePartModels {
    public static void main(String[] args) throws IOException {
        Path models = Path.of(args[0], "assets", "barelytinkered", "models", "item", "parts");
        TinkerDataRegistry registry = TinkerDataRegistry.bundledDefinitions();
        if (registry.allParts().isEmpty() || registry.allMaterials().isEmpty()) {
            throw new IllegalStateException("Bundled part and material definitions are required to generate item models");
        }
        for (var part : registry.allParts()) {
            String partPath = part.id().substring(part.id().indexOf(':') + 1);
            for (var material : registry.allMaterials()) {
                if (!GearStatCalculator.supportsPart(material, part)) {
                    continue;
                }
                String materialPath = material.id().substring(material.id().indexOf(':') + 1);
                Path model = models.resolve(materialPath).resolve(partPath + ".json");
                Files.createDirectories(model.getParent());
                Files.writeString(model, "{\"parent\":\"barelytinkered:item/part/" + partPath + "\"}\n");
            }
        }
    }
}
