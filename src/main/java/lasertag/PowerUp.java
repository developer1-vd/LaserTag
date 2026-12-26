package lasertag;

/** The pickups that appear in the arena. Shared by every version of the game, so no desktop-only types here. */
enum PowerUp {
    RAPID("RAPID FIRE", 'R', 0xFFA300),
    SPEED("SPEED BOOST", 'S', 0x00E436),
    TRIPLE("TRIPLE SHOT", '3', 0xFF77A8),
    BARRIER("BARRIER", 'B', 0x29ADFF);

    final String label;
    /** The letter drawn on the pickup box. */
    final char letter;
    /** 0xRRGGBB. */
    final int color;

    PowerUp(String label, char letter, int color) {
        this.label = label;
        this.letter = letter;
        this.color = color;
    }

    static PowerUp byOrdinal(int i) {
        PowerUp[] all = values();
        return i >= 0 && i < all.length ? all[i] : null;
    }
}
