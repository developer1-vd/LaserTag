package lasertag;

final class Player {
    final int id;
    String name;
    int color;
    boolean bot;

    double x, y, angle;
    double energy = Rules.MAX_ENERGY;
    double cooldown, respawnTimer, shield;
    boolean tagged;
    int score, timesTagged;

    /** The active timed power-up (rapid fire, speed or triple shot), or null. */
    PowerUp power;
    double powerTime;
    /** A barrier pickup that blocks the next tag, until barrierTime runs out. */
    boolean barrier;
    double barrierTime;

    /** Smoothed position/angle used for drawing (equal to the real values on the host). */
    double rx, ry, ra;

    Player(int id, String name, int color, boolean bot) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.bot = bot;
    }

    void clearPowers() {
        power = null;
        powerTime = 0;
        barrier = false;
        barrierTime = 0;
    }

    void snapRender() {
        rx = x;
        ry = y;
        ra = angle;
    }
}
