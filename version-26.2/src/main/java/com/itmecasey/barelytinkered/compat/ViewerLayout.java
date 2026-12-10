package com.itmecasey.barelytinkered.compat;

/**
 * One card layout for all categories: the inputs, an arrow, the output, and a line of text under them. Most categories put the
 * inputs in a row. The Assembly Table draws its five part slots in the same ring as the table's screen, so the page looks like
 * the station.
 */
public final class ViewerLayout {
    public static final int SLOT = 18;
    public static final int PAD = 6;
    public static final int ARROW = 22;
    public static final int NOTE_HEIGHT = 12;

    /** The Assembly Table's five part slots (top, right, bottom right, bottom left, left), relative to the ring's top left corner. */
    private static final int[][] RING = {{18, 0}, {36, 13}, {29, 34}, {7, 34}, {0, 13}};
    private static final int RING_W = 36 + SLOT;
    private static final int RING_H = 34 + SLOT;

    public final int inputs;
    public final boolean ring;
    public final int width;
    public final int height;
    /** Pixels of empty space left of the recipe, so the recipe sits in the middle of the card. */
    public final int offset;
    private final int contentW;
    private final int contentH;

    private ViewerLayout(boolean ring, int inputs, boolean note) {
        this.ring = ring;
        this.inputs = ring ? RING.length : inputs;
        this.contentW = ring ? RING_W : inputs * SLOT;
        this.contentH = ring ? RING_H : SLOT;
        // a page with a name line is wide enough for the longest part or gear name
        int natural = PAD + contentW + 4 + ARROW + 6 + SLOT + PAD;
        this.width = Math.max(natural, note ? 150 : 0);
        this.offset = (width - natural) / 2;
        this.height = PAD + contentH + PAD + (note ? NOTE_HEIGHT : 0);
    }

    /** The widest page of a kind decides how many input slots its category has. */
    public static ViewerLayout of(ViewerData.Kind kind) {
        int inputs = 1;
        boolean note = false;
        for (ViewerData.Page page : ViewerData.pages(kind)) {
            inputs = Math.max(inputs, page.inputs().size());
            note |= !page.note().getString().isEmpty();
        }
        return new ViewerLayout(kind == ViewerData.Kind.ASSEMBLY && inputs <= RING.length, inputs, note);
    }

    public int inputX(int i) {
        return offset + PAD + (ring ? RING[i][0] : i * SLOT);
    }

    public int inputY(int i) {
        return PAD + (ring ? RING[i][1] : 0);
    }

    /** Top of the output slot and the arrow: level with the middle of the inputs. */
    public int outputY() {
        return PAD + (contentH - SLOT) / 2;
    }

    public int arrowX() {
        return offset + PAD + contentW + 4;
    }

    public int outputX() {
        return arrowX() + ARROW + 6;
    }

    public int noteY() {
        return PAD + contentH + 2;
    }
}
