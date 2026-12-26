package lasertag;

/** A power-up box lying in the arena, waiting to be run over. */
final class Pickup {
    final int id;
    final PowerUp type;
    final double x, y;
    /** Seconds until it disappears. */
    double ttl = Rules.PICKUP_LIFE;

    Pickup(int id, PowerUp type, double x, double y) {
        this.id = id;
        this.type = type;
        this.x = x;
        this.y = y;
    }
}
