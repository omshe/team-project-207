package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks raising, absorbing, breaking and recovering the player's shield. */
class ShieldTest {
    /** A missile flying left, so it comes at the front of a holder facing right. */
    private static final double LEFTWARD = -5;

    @Test
    void newShieldIsDownReadyAndHasTheStandardBreak() {
        Shield shield = new Shield();
        assertFalse(shield.isRaised());
        assertEquals(0, shield.getBrokenTicksLeft());
        assertEquals(Shield.STANDARD_BREAK_TICKS, shield.getBreakTicks());
        assertFalse(shield.hasAbsorbed());
    }

    @Test
    void shieldIsUpOnlyWhileHeld() {
        Shield shield = new Shield(10);
        shield.update(true);
        assertTrue(shield.isRaised());
        shield.update(true);
        assertTrue(shield.isRaised());
        shield.update(false);
        assertFalse(shield.isRaised());
    }

    @Test
    void loweredShieldAbsorbsNothingAndDoesNotBreak() {
        Shield shield = new Shield(10);
        assertFalse(shield.absorb(LEFTWARD, false));
        assertEquals(0, shield.getBrokenTicksLeft());
        assertFalse(shield.hasAbsorbed());
    }

    @Test
    void absorbingBreaksTheShieldForItsWholeBreakEvenWhileHeld() {
        Shield shield = new Shield(3);
        shield.update(true);
        assertTrue(shield.absorb(LEFTWARD, false));
        assertFalse(shield.isRaised());
        assertEquals(3, shield.getBrokenTicksLeft());
        // A second missile in the same update finds the shield down.
        assertFalse(shield.absorb(LEFTWARD, false));

        shield.update(true);
        shield.update(true);
        assertFalse(shield.isRaised());
        assertEquals(1, shield.getBrokenTicksLeft());
        shield.update(true);
        // The break has run out, and the shield is still held, so it comes straight back up.
        assertTrue(shield.isRaised());
        assertEquals(0, shield.getBrokenTicksLeft());
    }

    @Test
    void shieldFacingRightAbsorbsOnlyMissilesFlyingLeftAtIt() {
        Shield shield = new Shield(10);
        shield.update(true);
        assertFalse(shield.absorb(5, false), "from behind");
        assertFalse(shield.absorb(0, false), "straight down, from neither side");
        assertTrue(shield.isRaised(), "a missile it did not absorb leaves it up");
        assertTrue(shield.absorb(-0.5, false));
    }

    @Test
    void shieldFacingLeftAbsorbsOnlyMissilesFlyingRightAtIt() {
        Shield shield = new Shield(10);
        shield.update(true);
        assertFalse(shield.absorb(-5, true), "from behind");
        assertTrue(shield.absorb(5, true));
    }

    @Test
    void breakRunsOutWhetherOrNotTheShieldIsHeld() {
        Shield shield = new Shield(2);
        shield.update(true);
        shield.absorb(LEFTWARD, false);
        shield.update(false);
        shield.update(false);
        assertEquals(0, shield.getBrokenTicksLeft());
        assertFalse(shield.isRaised());
        shield.update(true);
        assertTrue(shield.isRaised());
    }

    @Test
    void countsUpdatesSinceTheLastAbsorbedMissile() {
        Shield shield = new Shield(5);
        shield.update(true);
        shield.absorb(LEFTWARD, false);
        assertTrue(shield.hasAbsorbed());
        assertEquals(0, shield.getTicksSinceAbsorb());
        shield.update(false);
        shield.update(false);
        assertEquals(2, shield.getTicksSinceAbsorb());
    }

    @Test
    void breakMustLastAtLeastOneUpdate() {
        assertThrows(IllegalArgumentException.class, () -> new Shield(0));
    }
}
