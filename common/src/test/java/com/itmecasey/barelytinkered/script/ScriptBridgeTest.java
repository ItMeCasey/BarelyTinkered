package com.itmecasey.barelytinkered.script;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScriptBridgeTest {
    private final TinkerDataRegistry registry = TinkerDataRegistry.instance();

    @BeforeEach
    void load() {
        ScriptContent.clear();
        registry.reloadFromClasspath();
    }

    @AfterEach
    void restore() {
        ScriptContent.clear();
        registry.reloadFromClasspath();
        ScriptEvents.clear();
    }

    @Test
    void scriptRemovalDropsADefinitionAndSurvivesAReload() {
        assertTrue(registry.getMaterial("barelytinkered:flint").isPresent());
        assertTrue(ScriptContent.remove(ScriptContent.MATERIALS, "barelytinkered:flint"));
        registry.refresh();
        assertTrue(registry.getMaterial("barelytinkered:flint").isEmpty());
        registry.reloadFromClasspath();
        assertTrue(registry.getMaterial("barelytinkered:flint").isEmpty(), "script changes are laid over every reload");
    }

    @Test
    void rejectedDefinitionsNeverReachTheRegistry() {
        assertFalse(ScriptContent.add(ScriptContent.MATERIALS, "{\"tier\":1}").isEmpty());
        assertFalse(ScriptContent.add(ScriptContent.MATERIALS, "not json").isEmpty());
        assertFalse(ScriptContent.add("nonsense", "{}").isEmpty());
        registry.refresh();
        assertEquals(19, registry.allMaterials().size());
    }

    @Test
    void sameIdReplacesAndEffectiveJsonCarriesTheChange() {
        JsonObject steel = registry.effectiveJson().get(0).stream()
                .filter(o -> o.get("id").getAsString().equals("barelytinkered:steel")).findFirst().orElseThrow();
        JsonObject changed = steel.deepCopy();
        changed.addProperty("tier", 9);
        assertEquals("", ScriptContent.add(ScriptContent.MATERIALS, changed.toString()));
        registry.refresh();
        assertEquals(9, registry.getMaterial("barelytinkered:steel").orElseThrow().tier());
        assertEquals(19, registry.allMaterials().size());
        assertTrue(registry.effectiveJson().get(0).stream().anyMatch(o -> o.get("tier").getAsInt() == 9));
    }

    @Test
    void aFailingListenerIsIsolatedFromTheOthers() {
        AtomicInteger seen = new AtomicInteger();
        ScriptEvents.on("partCrafted", e -> {
            throw new IllegalStateException("script bug");
        });
        ScriptEvents.on("partCrafted", e -> seen.incrementAndGet());
        ScriptEvents.fire(new ScriptEvents.Event("partCrafted", null, "x", null, "part_bench", "p", "m", "", ""));
        assertEquals(1, seen.get());
        assertTrue(ScriptEvents.hasListeners("partCrafted"));
        assertFalse(ScriptEvents.hasListeners("gearBroken"));
    }

    @Test
    void modJsBridgeDoesNothingWithoutModJs() {
        assertFalse(ModJsBridge.install("BarelyTinkered", new Object()));
        assertTrue(ModJsBridge.clientScript("CLIENT"));
        assertFalse(ModJsBridge.clientScript("SERVER"));
        assertFalse(ModJsBridge.clientScript(null));
    }

    @Test
    void kubeJsHelperIsWrittenOnceAndNeverOverwritten(@TempDir Path dir) throws Exception {
        assertFalse(KubeJsBridge.install(dir), "no KubeJS on the test classpath");
        assertFalse(Files.exists(dir.resolve("kubejs")));
        assertTrue(KubeJsBridge.writeHelper(dir));
        Path file = dir.resolve("kubejs/startup_scripts/barelytinkered.js");
        assertTrue(Files.readString(file).contains("global.BarelyTinkered"));
        Files.writeString(file, "// mine");
        assertTrue(KubeJsBridge.writeHelper(dir));
        assertEquals("// mine", Files.readString(file));
    }
}
