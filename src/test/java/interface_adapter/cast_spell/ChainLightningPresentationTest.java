package interface_adapter.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellOutputData;
import use_case.cast_spell.SpellPathOutputData;
import use_case.cast_spell.UpdateProjectilesOutputData;

/** Checks immutable translation and lossless, independent presentation queues. */
class ChainLightningPresentationTest {
    @Test
    void translatesCapturedPointsAndPublishesFeedbackAtomically() {
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellPresenter presenter = new CastSpellPresenter(model);
        List<String> messages = new ArrayList<>();
        model.addPropertyChangeListener(event -> messages.add(model.getState().getStatusMessage()));
        presenter.prepareSuccessView(output());
        assertEquals(List.of("Cast Chain Lightning."), messages);
        List<SpellPathDisplayData> paths = model.drainPaths();
        assertEquals(1, paths.size());
        assertEquals("chain_lightning", paths.get(0).getSpellId());
        assertEquals(400, paths.get(0).getPoints().get(0).getX());
        assertEquals(220, paths.get(0).getPoints().get(1).getY());
        assertThrows(UnsupportedOperationException.class, () -> paths.clear());
        assertThrows(UnsupportedOperationException.class, () -> paths.get(0).getPoints().clear());
        assertTrue(model.drainPaths().isEmpty());
    }

    @Test
    void snapshotsFailuresAndOtherCastsNeverOverwritePendingPathsOrImpacts() {
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellPresenter presenter = new CastSpellPresenter(model);
        presenter.prepareSuccessView(output());
        model.updateProjectiles(30, List.of(), List.of(
                new ProjectileImpactDisplayData("crystal_burst", "crystal_core", 50, 80)));
        presenter.prepareFailView("No target.");
        presenter.present(new UpdateProjectilesOutputData(31, List.of(), List.of()));
        presenter.prepareSuccessView(new CastSpellOutputData("fireball", "Fireball"));
        presenter.prepareSuccessView(output());
        assertEquals(31, model.getState().getAnimationTick());
        assertEquals(2, model.drainPaths().size());
        assertEquals("crystal_core", model.drainImpacts().get(0).getProjectileTypeId());
        assertTrue(model.drainImpacts().isEmpty());
        assertTrue(model.drainPaths().isEmpty());
    }

    @Test
    void displayDataDefensivelyCopiesAndRejectsInvalidPoints() {
        List<SpellPathDisplayData.Point> points = new ArrayList<>(List.of(
                new SpellPathDisplayData.Point(0, 0), new SpellPathDisplayData.Point(10, 20)));
        SpellPathDisplayData path = new SpellPathDisplayData("chain_lightning", points);
        points.clear();
        assertEquals(2, path.getPoints().size());
        assertThrows(IllegalArgumentException.class,
                () -> new SpellPathDisplayData.Point(0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> new SpellPathDisplayData("chain_lightning", List.of()));
    }

    private static CastSpellOutputData output() {
        return new CastSpellOutputData("chain_lightning", "Chain Lightning", List.of(
                new SpellPathOutputData("chain_lightning", List.of(
                        new SpellPathOutputData.Point(400, 200),
                        new SpellPathOutputData.Point(510, 220)))));
    }
}
