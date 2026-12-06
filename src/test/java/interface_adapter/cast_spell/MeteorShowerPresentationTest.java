package interface_adapter.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellOutputData;
import use_case.cast_spell.MeteorImpactOutputData;
import use_case.cast_spell.MeteorShowerOutputData;
import use_case.cast_spell.SpellPathOutputData;
import use_case.cast_spell.UpdateMeteorShowersOutputData;
import use_case.cast_spell.UpdateProjectilesOutputData;

/** Guards lossless interleaving of timed meteors, Chain paths, projectiles and feedback. */
class MeteorShowerPresentationTest {
    @Test
    void interleavedUpdatesPreserveEveryFamilyAndIndependentClock() {
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellPresenter presenter = new CastSpellPresenter(model);
        ProjectileDisplayData flight = new ProjectileDisplayData(
                "fireball", "fireball", 10, 20, 24, 16, 0);
        model.updateProjectiles(41, List.of(flight), List.of(
                new ProjectileImpactDisplayData("crystal_burst", "crystal_core", 50, 80)));
        presenter.prepareSuccessView(chain());
        presenter.present(meteors(9, 20, true));
        presenter.prepareFailView("Expected rejection.");
        assertEquals(41, model.getState().getAnimationTick());
        assertEquals(9, model.getState().getMeteorAnimationTick());
        assertEquals(flight, model.getState().getProjectiles().get(0));
        assertEquals(20, model.getState().getMeteorShowers().get(0).getAgeTicks());
        assertEquals("Expected rejection.", model.getState().getStatusMessage());
        model.updateProjectiles(42, List.of(flight), List.of());
        presenter.prepareSuccessView(new CastSpellOutputData("starburst", "Meteor Shower"));
        assertEquals(9, model.getState().getMeteorAnimationTick());
        assertEquals(1, model.getState().getMeteorShowers().size());
        assertEquals("Cast Meteor Shower.", model.getState().getStatusMessage());
        assertEquals(1, model.drainMeteorImpacts().size());
        assertEquals(1, model.drainPaths().size());
        assertEquals(1, model.drainImpacts().size());
        assertTrue(model.drainMeteorImpacts().isEmpty());
        assertTrue(model.drainPaths().isEmpty());
        assertTrue(model.drainImpacts().isEmpty());
    }

    @Test
    void laterEmptyPublicationsAndFeedbackNeverClearPendingEvents() {
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellPresenter presenter = new CastSpellPresenter(model);
        presenter.prepareSuccessView(chain());
        presenter.present(meteors(1, 1, true));
        presenter.present(meteors(2, 2, true));
        presenter.present(new UpdateMeteorShowersOutputData(400, List.of(), List.of()));
        presenter.present(new UpdateProjectilesOutputData(500, List.of(), List.of()));
        presenter.prepareFailView("No target.");
        assertEquals(400, model.getState().getMeteorAnimationTick());
        assertEquals(500, model.getState().getAnimationTick());
        assertEquals(2, model.drainMeteorImpacts().size());
        assertEquals(1, model.drainPaths().size());
        assertTrue(model.getState().getMeteorShowers().isEmpty());
    }

    @Test
    void translationPreservesWorldValuesWithoutSharingMutableLists() {
        CastSpellViewModel model = new CastSpellViewModel();
        List<MeteorShowerOutputData.Landing> landings = new ArrayList<>(List.of(
                new MeteorShowerOutputData.Landing(600, 700, 60)));
        MeteorShowerOutputData shower = new MeteorShowerOutputData(3, 500, 500, 240, 20,
                landings);
        landings.clear();
        new CastSpellPresenter(model).present(new UpdateMeteorShowersOutputData(4,
                List.of(shower), List.of(new MeteorImpactOutputData(3, 600, 700))));
        MeteorShowerDisplayData display = model.getState().getMeteorShowers().get(0);
        assertEquals(3, display.getCastId());
        assertEquals(240, display.getRadius());
        assertEquals(500, display.getCenterX());
        assertEquals(700, display.getLandings().get(0).getY());
        assertEquals(60, display.getLandings().get(0).getDueTick());
        assertThrows(UnsupportedOperationException.class, () -> display.getLandings().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> model.getState().getMeteorShowers().clear());
        assertEquals(600, model.drainMeteorImpacts().get(0).getX());
    }

    @Test
    void legacyStateAndCastOutputRemainUsableAndInvalidMeteorValuesFailClearly() {
        CastSpellState state = new CastSpellState(10, "message", List.of());
        assertEquals(0, state.getMeteorAnimationTick());
        assertTrue(state.getMeteorShowers().isEmpty());
        assertTrue(new CastSpellOutputData("fireball", "Fireball").getPaths().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorImpactOutputData(-1, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorImpactDisplayData(0, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerDisplayData(0, 0, 0, 0, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerOutputData.Landing(0, 0, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new UpdateMeteorShowersOutputData(-1, List.of(), List.of()));
        assertThrows(NullPointerException.class,
                () -> new UpdateMeteorShowersOutputData(0, null, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new CastSpellState(0, "", List.of(), -1, List.of()));
    }

    private static CastSpellOutputData chain() {
        return new CastSpellOutputData("chain_lightning", "Chain Lightning", List.of(
                new SpellPathOutputData("chain_lightning", List.of(
                        new SpellPathOutputData.Point(10, 20),
                        new SpellPathOutputData.Point(50, 60)))));
    }

    private static UpdateMeteorShowersOutputData meteors(long tick, int age, boolean hit) {
        return new UpdateMeteorShowersOutputData(tick, List.of(new MeteorShowerOutputData(
                0, 500, 500, 240, age, List.of(new MeteorShowerOutputData.Landing(500, 500, 60)))),
                hit ? List.of(new MeteorImpactOutputData(0, 500, 500)) : List.of());
    }
}
