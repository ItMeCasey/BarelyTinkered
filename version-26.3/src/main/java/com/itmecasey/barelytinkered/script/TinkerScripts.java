package com.itmecasey.barelytinkered.script;

import java.nio.file.Path;

/** Installs the optional script bridges and holds the API object they share. Called once from each loader's entry. */
public final class TinkerScripts {
    /** The single API object shared by every bridge. */
    public static final TinkerApi API = new TinkerApi();

    private TinkerScripts() {
    }

    public static void install(Path gameDir) {
        BarelyTinkeredApiBridge.install();
        ModJsBridge.install("BarelyTinkered", API);
        KubeJsBridge.install(gameDir);
    }
}
