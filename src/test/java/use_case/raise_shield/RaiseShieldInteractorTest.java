package use_case.raise_shield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Player;
import entity.Shield;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exercises Use Case 11, Raise a Shield, with an in-memory session and no Swing. */
class RaiseShieldInteractorTest {
    /** A missile flying left, so it comes at the front of a holder facing right. */
    private static final double LEFTWARD = -5;

    private final Player player = new Player(0, 0, 48, 4, 10);
    private final Shield shield = new Shield(3);
    private final List<RaiseShieldOutputData> outputs = new ArrayList<>();
    private final RaiseShieldInteractor interactor = new RaiseShieldInteractor(
            new RaiseShieldDataAccessInterface() {
                @Override
                public Player getPlayer() {
                    return player;
                }

                @Override
                public Shield getShield() {
                    return shield;
                }
            }, output -> outputs.add(output));

    private RaiseShieldOutputData tick(boolean held) {
        interactor.execute(new RaiseShieldInputData(held));
        return outputs.get(outputs.size() - 1);
    }

    // ----- Main success scenario -----

    @Test
    void holdingTheKeyRaisesTheShieldAndReleasingLowersIt() {
        assertTrue(tick(true).isRaised());
        assertTrue(tick(true).isRaised());
        assertFalse(tick(false).isRaised());
        assertEquals(3, outputs.size());
    }

    @Test
    void absorbingBreaksTheShieldThenItComesBackWhileStillHeld() {
        tick(true);
        assertTrue(shield.absorb(LEFTWARD, false));

        RaiseShieldOutputData broken = tick(true);
        assertFalse(broken.isRaised());
        assertEquals(2, broken.getBrokenTicksLeft());
        assertEquals(3, broken.getBreakTicks());
        assertTrue(broken.hasAbsorbed());
        assertEquals(1, broken.getTicksSinceAbsorb());

        tick(true);
        assertTrue(tick(true).isRaised());
    }

    // ----- Extensions -----

    @Test
    void brokenShieldStaysDownWhileRecharging() {
        tick(true);
        shield.absorb(LEFTWARD, false);
        tick(false);
        assertFalse(tick(true).isRaised());
    }

    @Test
    void defeatedPlayerCannotRaiseTheShield() {
        player.takeDamage(player.getMaxHealth());
        RaiseShieldOutputData output = tick(true);
        assertFalse(output.isRaised());
        assertFalse(shield.isRaised());
    }

    @Test
    void rejectsMissingCollaboratorsAndInput() {
        assertThrows(NullPointerException.class,
                () -> new RaiseShieldInteractor(null, output -> outputs.add(output)));
        assertThrows(NullPointerException.class, () -> interactor.execute(null));
    }
}
