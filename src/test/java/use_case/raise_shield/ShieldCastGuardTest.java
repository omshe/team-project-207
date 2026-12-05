package use_case.raise_shield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellInputData;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.CastSpellOutputData;

/** Checks that no spell is cast while the shield is up (Use Case 11, extension 2a). */
class ShieldCastGuardTest {
    private final List<CastSpellInputData> casts = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();
    private boolean shieldRaised;
    private final ShieldCastGuard guard = new ShieldCastGuard(
            request -> casts.add(request),
            () -> shieldRaised,
            new CastSpellOutputBoundary() {
                @Override
                public void prepareSuccessView(CastSpellOutputData outputData) {
                    throw new AssertionError("The guard never reports a success itself");
                }

                @Override
                public void prepareFailView(String errorMessage) {
                    failures.add(errorMessage);
                }
            });

    @Test
    void castGoesThroughUnchangedWhileTheShieldIsDown() {
        CastSpellInputData request = new CastSpellInputData("fireball", 100, 200);

        guard.execute(request);

        assertEquals(List.of(request), casts);
        assertTrue(failures.isEmpty());
    }

    @Test
    void castIsRefusedWhileTheShieldIsUp() {
        shieldRaised = true;

        guard.execute(new CastSpellInputData("fireball", 100, 200));

        assertTrue(casts.isEmpty());
        assertEquals(List.of(ShieldCastGuard.SHIELD_UP_MESSAGE), failures);
    }

    @Test
    void castWorksAgainOnceTheShieldIsLowered() {
        shieldRaised = true;
        guard.execute(new CastSpellInputData("fireball", 100, 200));
        shieldRaised = false;

        guard.execute(new CastSpellInputData("fireball", 100, 200));

        assertEquals(1, casts.size());
        assertEquals(1, failures.size());
    }

    @Test
    void rejectsMissingInput() {
        assertThrows(NullPointerException.class, () -> guard.execute(null));
    }
}
