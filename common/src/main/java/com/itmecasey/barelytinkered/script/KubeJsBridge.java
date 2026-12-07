package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.BarelyTinkered;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * KubeJS support without a compile-time dependency on any KubeJS version. Recipes and definitions are datapack JSON, which KubeJS
 * already edits. For events, reads and content hooks, scripts reach the API through KubeJS's own {@code Java.loadClass}: when
 * KubeJS is installed a small startup script is written once to {@code kubejs/startup_scripts/barelytinkered.js} that puts the API
 * in {@code global.BarelyTinkered}. An existing file is never overwritten. Without KubeJS nothing happens.
 */
public final class KubeJsBridge {
    static final String SCRIPT = "// Written by Barely Tinkered. An existing file is never overwritten.\n"
            + "// global.BarelyTinkered is available to every script type; see docs/scripting.md in the Barely Tinkered source.\n"
            + "global.BarelyTinkered = Java.loadClass('com.itmecasey.barelytinkered.script.TinkerScripts').API\n";

    private KubeJsBridge() {
    }

    /** True when a KubeJS class is visible. */
    public static boolean present() {
        for (String name : new String[] {"dev.latvian.mods.kubejs.KubeJS", "dev.latvian.mods.kubejs.KubeJSPlugin"}) {
            try {
                Class.forName(name, false, KubeJsBridge.class.getClassLoader());
                return true;
            } catch (ClassNotFoundException | LinkageError e) {
                // try the next name
            }
        }
        return false;
    }

    /** Writes the helper script into the game folder's kubejs when KubeJS is installed; returns whether KubeJS was found. */
    public static boolean install(Path gameDir) {
        return present() && writeHelper(gameDir);
    }

    static boolean writeHelper(Path gameDir) {
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("barelytinkered.js");
        try {
            if (Files.exists(file)) {
                return Files.isRegularFile(file);
            }
            Files.createDirectories(file.getParent());
            Files.writeString(file, SCRIPT, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            BarelyTinkered.LOGGER.info("Wrote {} so KubeJS scripts get the BarelyTinkered global", file);
            return true;
        } catch (FileAlreadyExistsException e) {
            return Files.isRegularFile(file);
        } catch (IOException e) {
            BarelyTinkered.LOGGER.warn("Could not write the KubeJS helper script: {}", e.toString());
            return false;
        }
    }
}
