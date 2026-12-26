package lasertag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PowerUpTest {
    private static final double DT = 1 / 60.0;

    /** Two players facing each other along the open top row of Bunkers, with pickups switched off. */
    private static GameWorld duel(Player[] out) {
        GameWorld w = new GameWorld(new Arena(1));
        w.powerupsEnabled = false;
        Player a = w.addPlayer("Alice", false), b = w.addPlayer("Bob", false);
        a.x = 100; a.y = 60; b.x = 500; b.y = 60;
        a.shield = b.shield = 0;
        a.cooldown = b.cooldown = 0;
        out[0] = a;
        out[1] = b;
        return w;
    }

    @Test
    void runningOverAPickupGrantsItsPower() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        w.addPickup(PowerUp.RAPID, p[0].x + 5, p[0].y);
        w.update(DT, Map.of());
        assertEquals(PowerUp.RAPID, p[0].power);
        assertEquals(Rules.POWER_TIME, p[0].powerTime, 0.1);
        assertTrue(w.pickups.isEmpty());
        assertTrue(w.feed.get(w.feed.size() - 1).text.contains("Alice got RAPID FIRE"));
    }

    @Test
    void powerWearsOff() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        w.addPickup(PowerUp.SPEED, p[0].x, p[0].y);
        for (int i = 0; i < (Rules.POWER_TIME + 0.5) / DT; i++) w.update(DT, Map.of());
        assertNull(p[0].power);
    }

    @Test
    void rapidFireShootsFasterAndCheaper() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        p[1].x = 900; p[1].y = 700; // out of the line of fire
        p[0].power = PowerUp.RAPID;
        p[0].powerTime = 5;
        int shots = 0;
        for (int i = 0; i < 60; i++) {
            int before = w.beams.size();
            w.update(DT, Map.of(p[0].id, new Input(0, 0, Math.PI, true)));
            if (w.beams.size() > before) shots++;
        }
        // Normally 4-5 shots a second; rapid fire roughly doubles it.
        assertTrue(shots >= 8, "shots=" + shots);
    }

    @Test
    void speedBoostMovesFurther() {
        double plain = distanceIn(null), boosted = distanceIn(PowerUp.SPEED);
        assertEquals(Rules.SPEED_BOOST, boosted / plain, 0.02);
    }

    private static double distanceIn(PowerUp power) {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        p[0].x = 600; p[0].y = 420; // middle of Bunkers' open centre column
        p[0].power = power;
        p[0].powerTime = 5;
        double start = p[0].y;
        for (int i = 0; i < 12; i++) w.update(DT, Map.of(p[0].id, new Input(0, 1, Double.NaN, false)));
        return p[0].y - start;
    }

    @Test
    void tripleShotFiresThreeBeamsForOneShot() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        p[0].power = PowerUp.TRIPLE;
        p[0].powerTime = 5;
        w.update(DT, Map.of(p[0].id, new Input(0, 0, 0, true)));
        assertEquals(3, w.beams.size());
        assertEquals(Rules.MAX_ENERGY - Rules.SHOT_COST, p[0].energy, 1);
        assertTrue(p[1].tagged, "the middle beam still hits");
        assertEquals(1, p[0].score, "one shot scores at most once per target");
    }

    @Test
    void barrierBlocksOneTagThenBreaks() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        w.addPickup(PowerUp.BARRIER, p[1].x, p[1].y);
        w.update(DT, Map.of());
        assertTrue(p[1].barrier);

        w.update(DT, Map.of(p[0].id, new Input(0, 0, 0, true)));
        assertFalse(p[1].tagged);
        assertFalse(p[1].barrier);
        assertTrue(w.feed.get(w.feed.size() - 1).text.contains("Bob's barrier blocked Alice"));

        for (int i = 0; i < 30; i++) w.update(DT, Map.of(p[0].id, new Input(0, 0, 0, true)));
        assertTrue(p[1].tagged);
    }

    @Test
    void gettingTaggedLosesYourPower() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        p[1].power = PowerUp.SPEED;
        p[1].powerTime = 5;
        w.update(DT, Map.of(p[0].id, new Input(0, 0, 0, true)));
        assertTrue(p[1].tagged);
        assertNull(p[1].power);
    }

    @Test
    void pickupsAppearOverTimeAndExpire() {
        GameWorld w = new GameWorld(new Arena(0));
        w.addPlayer("Solo", false);
        int maxSeen = 0;
        for (int i = 0; i < 60 / DT; i++) { // one minute, standing still
            w.update(DT, Map.of());
            maxSeen = Math.max(maxSeen, w.pickups.size());
            for (Pickup k : w.pickups) assertTrue(k.ttl <= Rules.PICKUP_LIFE);
        }
        assertTrue(maxSeen >= 1, "pickups should appear");
        assertTrue(maxSeen <= Rules.MAX_PICKUPS);

        GameWorld off = new GameWorld(new Arena(0));
        off.powerupsEnabled = false;
        off.addPlayer("Solo", false);
        for (int i = 0; i < 60 / DT; i++) off.update(DT, Map.of());
        assertTrue(off.pickups.isEmpty());
    }

    @Test
    void pickupsExpire() {
        GameWorld w = new GameWorld(new Arena(0));
        w.powerupsEnabled = false;
        w.addPickup(PowerUp.TRIPLE, 600, 420);
        for (int i = 0; i < (Rules.PICKUP_LIFE + 0.5) / DT; i++) w.update(DT, Map.of());
        assertTrue(w.pickups.isEmpty());
    }

    @Test
    void newRoundClearsPowersAndPickups() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        p[0].power = PowerUp.RAPID;
        p[0].powerTime = 5;
        p[1].barrier = true;
        w.addPickup(PowerUp.SPEED, 900, 700);
        p[0].score = Rules.SCORE_LIMIT;
        w.update(DT, Map.of());
        for (int i = 0; i < (Rules.ROUND_OVER_TIME + 0.1) / DT; i++) w.update(DT, Map.of());
        assertNull(p[0].power);
        assertFalse(p[1].barrier);
        assertTrue(w.pickups.isEmpty());
    }

    @Test
    void snapshotCarriesPowersAndPickups() {
        Player[] p = new Player[2];
        GameWorld w = duel(p);
        p[0].power = PowerUp.TRIPLE;
        p[0].powerTime = 3.4;
        p[1].barrier = true;
        w.addPickup(PowerUp.SPEED, 700, 380);

        GameWorld copy = new GameWorld(new Arena(1));
        copy.applySnapshot(w.snapshot());
        assertEquals(PowerUp.TRIPLE, copy.players.get(p[0].id).power);
        assertEquals(3.4, copy.players.get(p[0].id).powerTime, 0.05);
        assertTrue(copy.players.get(p[1].id).barrier);
        assertEquals(1, copy.pickups.size());
        assertEquals(PowerUp.SPEED, copy.pickups.get(0).type);
        assertEquals(700, copy.pickups.get(0).x, 0.5);
    }
}
