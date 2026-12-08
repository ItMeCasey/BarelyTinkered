package com.itmecasey.barelytinkered.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The three looks of the station screens (dark, medium, light), the colors the screens draw with, and the choice the player made,
 * kept in a small file in the game's config folder. No Minecraft types, so it works on every version.
 */
public enum GuiTheme {
    //            folder    window      edge        panel       text        muted       title       selected    selectedText hover       thumb       heading     good        ghost       button
    DARK("dark", 0xFF191C22, 0xFF080A0C, 0xFF20242B, 0xFFE0E4EB, 0xFF868E9C, 0xFFE0E4EB, 0xFF343E50, 0xFFFFFFFF, 0x30FFFFFF, 0xFF868E9C, 0xFFE0A860, 0xFF9FD6A8, 0xB00F1115, 0xFF2C323C),
    MEDIUM("medium", 0xFF444A55, 0xFF181B21, 0xFF505763, 0xFFEEF1F6, 0xFFB0B8C5, 0xFFEEF1F6, 0xFF68768A, 0xFFFFFFFF, 0x30FFFFFF, 0xFFB0B8C5, 0xFFF0B060, 0xFFA8E0B0, 0xB02E333C, 0xFF5E6877),
    LIGHT("light", 0xFFCFD4DB, 0xFF58606B, 0xFFE0E4EA, 0xFF1C2028, 0xFF626A77, 0xFF1C2028, 0xFFB0C4E2, 0xFF10141A, 0x20000000, 0xFF626A77, 0xFF8A5A10, 0xFF2E7A3E, 0xB0B2B9C4, 0xFFB8BEC8);

    public final String folder;
    public final int window;
    public final int edge;
    public final int panel;
    public final int text;
    public final int muted;
    public final int title;
    public final int selected;
    public final int selectedText;
    public final int hover;
    public final int thumb;
    public final int heading;
    public final int good;
    public final int ghost;
    public final int button;

    GuiTheme(String folder, int window, int edge, int panel, int text, int muted, int title, int selected, int selectedText, int hover, int thumb,
             int heading, int good, int ghost, int button) {
        this.folder = folder;
        this.window = window;
        this.edge = edge;
        this.panel = panel;
        this.text = text;
        this.muted = muted;
        this.title = title;
        this.selected = selected;
        this.selectedText = selectedText;
        this.hover = hover;
        this.thumb = thumb;
        this.heading = heading;
        this.good = good;
        this.ghost = ghost;
        this.button = button;
    }

    public String label() {
        return name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    public GuiTheme next() {
        GuiTheme[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    /** The glyph on the mode button: a moon, a half disc and a sun, as 7 rows of 7 pixels ('#' filled). */
    public String[] glyph() {
        return switch (this) {
            case DARK -> new String[] {"..###..", ".##....", "##.....", "##.....", "##.....", ".##....", "..###.."};
            case MEDIUM -> new String[] {"..###..", ".####.#", "#####.#", "#####.#", "#####.#", ".####.#", "..###.."};
            case LIGHT -> new String[] {"#..#..#", ".#####.", "..###..", "#.###.#", "..###..", ".#####.", "#..#..#"};
        };
    }

    private static GuiTheme current;

    private static Path file(Path gameDir) {
        return gameDir.resolve("config").resolve("barelytinkered-gui.txt");
    }

    /** The saved theme (dark when nothing is saved or the file is unreadable). */
    public static synchronized GuiTheme get(Path gameDir) {
        if (current == null) {
            current = DARK;
            try {
                Path f = file(gameDir);
                if (Files.isRegularFile(f)) {
                    String saved = Files.readString(f, StandardCharsets.UTF_8).trim();
                    for (GuiTheme theme : values()) {
                        if (theme.folder.equalsIgnoreCase(saved)) {
                            current = theme;
                        }
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // an unreadable file just means the default
            }
        }
        return current;
    }

    /** Switches to the next theme and saves the choice. */
    public static synchronized GuiTheme cycle(Path gameDir) {
        current = get(gameDir).next();
        try {
            Path f = file(gameDir);
            Files.createDirectories(f.getParent());
            Files.writeString(f, current.folder + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
            // the choice still applies for this session
        }
        return current;
    }
}
