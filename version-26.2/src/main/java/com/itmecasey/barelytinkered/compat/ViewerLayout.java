package com.itmecasey.barelytinkered.compat;

/** One card layout for all categories: the inputs in a row, an arrow, the output, and a line of text under them. */
public final class ViewerLayout {
    public static final int SLOT = 18;
    public static final int PAD = 6;
    public static final int ARROW = 22;
    public static final int NOTE_HEIGHT = 12;

    public final int inputs;
    public final int width;
    public final int height;
    /** Pixels of empty space left of the recipe, so the recipe sits in the middle of the card. */
    public final int offset;

    private ViewerLayout(int inputs, boolean note) {
        this.inputs = inputs;
        // a page with a name line is wide enough for the longest part or gear name
        int natural = PAD + inputs * SLOT + 4 + ARROW + 6 + SLOT + PAD;
        this.width = Math.max(natural, note ? 150 : 0);
        this.offset = (width - natural) / 2;
        this.height = PAD + SLOT + PAD + (note ? NOTE_HEIGHT : 0);
    }

    /** The widest page of a kind decides how many input slots its category has. */
    public static ViewerLayout of(ViewerData.Kind kind) {
        int inputs = 1;
        boolean note = false;
        for (ViewerData.Page page : ViewerData.pages(kind)) {
            inputs = Math.max(inputs, page.inputs().size());
            note |= !page.note().getString().isEmpty();
        }
        return new ViewerLayout(inputs, note);
    }

    public int inputX(int i) {
        return offset + PAD + i * SLOT;
    }

    public int slotY() {
        return PAD;
    }

    public int arrowX() {
        return offset + PAD + inputs * SLOT + 4;
    }

    public int outputX() {
        return arrowX() + ARROW + 6;
    }

    public int noteY() {
        return PAD + SLOT + 2;
    }
}
