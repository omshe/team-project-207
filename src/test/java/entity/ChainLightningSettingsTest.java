package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Verifies the spell-owned configuration invariants. */
class ChainLightningSettingsTest {
    @Test
    void retainsAllSettingsAndIdentity() {
        ChainLightningSettings settings = new ChainLightningSettings(4, 320, 64, 192, 1);
        assertEquals(4, settings.getMaxTargets());
        assertEquals(320, settings.getInitialReach());
        assertEquals(64, settings.getAimTolerance());
        assertEquals(192, settings.getJumpRange());
        assertEquals(1, settings.getDamage());
        assertEquals("chain_lightning", new ChainLightningSpell().getId());
        assertEquals("Chain Lightning", new ChainLightningSpell().getName());
    }

    @Test
    void rejectsInvalidLimitsAndDamage() {
        for (double invalid : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new ChainLightningSettings(4, invalid, 64, 192, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> new ChainLightningSettings(4, 320, invalid, 192, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> new ChainLightningSettings(4, 320, 64, invalid, 1));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new ChainLightningSettings(0, 320, 64, 192, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ChainLightningSettings(4, 320, 64, 192, 0));
    }
}
