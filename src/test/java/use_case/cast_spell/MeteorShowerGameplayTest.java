package use_case.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryCastSpellDataAccessObject;
import entity.Enemy;
import entity.EnemyWave;
import entity.MeteorShower;
import entity.MeteorShowerSettings;
import entity.MeteorShowerSpell;
import entity.Player;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks real numeric damage, late entrants, fixed timing and shared-session ownership. */
class MeteorShowerGameplayTest {
    private final Session session = new Session();
    private final List<UpdateMeteorShowersOutputData> outputs = new ArrayList<>();
    private final List<CastSpellOutputData> successes = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();
    private final CastSpellOutputBoundary feedback = new CastSpellOutputBoundary() {
        @Override
        public void prepareSuccessView(CastSpellOutputData outputData) {
            successes.add(outputData);
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failures.add(errorMessage);
        }
    };
    private final UpdateMeteorShowersInteractor update = new UpdateMeteorShowersInteractor(
            session, session, outputs::add, 1000, 1000);

    @Test
    void acceptanceIsOneOutcomeWithNoImmediateDamageAndNoChainPath() {
        Enemy enemy = enemy(495, 495, 5);
        session.enemies.add(enemy);
        cast(settings(1, 3), "starburst", 500, 500);
        assertEquals(1, successes.size());
        assertEquals("Meteor Shower", successes.get(0).getSpellName());
        assertTrue(successes.get(0).getPaths().isEmpty());
        assertTrue(failures.isEmpty());
        assertEquals(5, enemy.getHealth());
        update.execute();
        assertEquals(0, last().getShowers().get(0).getAgeTicks());
        assertEquals(5, enemy.getHealth());
        assertTrue(last().getImpacts().isEmpty());
    }

    @Test
    void separateImpactsDamageTheSameSurvivorWithoutLingeringDamage() {
        Enemy enemy = enemy(495, 495, 5);
        session.enemies.add(enemy);
        cast(settings(1, 3), "starburst", 500, 500);
        update.execute();
        update.execute();
        assertEquals(4, enemy.getHealth());
        assertEquals(1, last().getImpacts().size());
        update.execute();
        assertEquals(4, enemy.getHealth());
        assertTrue(last().getImpacts().isEmpty());
        update.execute();
        assertEquals(3, enemy.getHealth());
        assertEquals(1, last().getImpacts().size());
        update.execute();
        assertEquals(3, enemy.getHealth());
        assertEquals(2, session.enemyReads);
    }

    @Test
    void laterEntrantIsEligibleAndAnEnemyThatLeftIsNot() {
        Enemy leaving = enemy(495, 495, 5);
        final Enemy entering = enemy(495, 495, 5);
        session.enemies.add(leaving);
        cast(settings(1, 3), "starburst", 500, 500);
        update.execute();
        update.execute();
        session.enemies.clear();
        session.enemies.add(entering);
        update.execute();
        update.execute();
        assertEquals(4, leaving.getHealth());
        assertEquals(4, entering.getHealth());
    }

    @Test
    void everyDistinctOverlappingEnemyIsHitOnceAndDefeatedEntriesAreIgnored() {
        Enemy first = enemy(495, 495, 5);
        Enemy second = enemy(495, 495, 5);
        Enemy defeated = enemy(495, 495, 5);
        defeated.defeat();
        defeated.advanceDefeatTimer();
        session.enemies.addAll(List.of(first, first, second, defeated, first));
        cast(settings(0), "starburst", 500, 500);
        update.execute();
        assertEquals(4, first.getHealth());
        assertEquals(4, second.getHealth());
        assertEquals(5, defeated.getHealth());
        assertEquals(1, defeated.getTicksSinceDefeat());
    }

    @Test
    void circleExcludesAnOutsideEnemyEvenWhenTheSplashOverlapsIt() {
        Enemy inside = enemy(590, 495, 5);
        Enemy outside = enemy(605, 495, 5);
        Enemy tangent = enemy(600, 495, 5);
        session.enemies.addAll(List.of(inside, outside, tangent));
        MeteorShowerSettings settings = new MeteorShowerSettings(100, 40, 1, 6,
                List.of(new MeteorShowerSettings.Landing(0, 95, 0)));
        cast(settings, "starburst", 500, 500);
        update.execute();
        assertEquals(4, inside.getHealth());
        assertEquals(5, outside.getHealth());
        assertEquals(5, tangent.getHealth());
    }

    @Test
    void merelyTouchingSplashEdgeDoesNotDealDamage() {
        Enemy tangent = enemy(520, 495, 5);
        session.enemies.add(tangent);
        cast(settings(0), "starburst", 500, 500);
        update.execute();
        assertEquals(5, tangent.getHealth());
        assertEquals(1, last().getImpacts().size());
    }

    @Test
    void emptyCastAndOffWorldImpactStillProduceVisualEventsWithoutRelocation() {
        session.enemies.add(enemy(0, 495, 5));
        cast(settings(0), "starburst", -30, 500);
        update.execute();
        assertEquals(1, successes.size());
        assertEquals(-30, last().getShowers().get(0).getCenterX());
        assertEquals(-30, last().getImpacts().get(0).getX());
        assertEquals(5, session.enemies.get(0).getHealth());
        assertEquals(0, session.enemyReads);
    }

    @Test
    void expiryRemovesOnlyFinishedCastsAndEmptyClockKeepsAdvancing() {
        CastMeteorShowerInteractor caster = caster(settings(1));
        caster.execute(new CastSpellInputData("starburst", 500, 500));
        update.execute();
        update.execute();
        // Casting refuses a second shower, but the updater still tracks every stored one.
        session.showers.add(new MeteorShower(1, 700, 500, settings(1)));
        update.execute();
        assertEquals(2, last().getShowers().size());
        assertEquals(0, last().getShowers().get(1).getAgeTicks());
        assertEquals(1, last().getShowers().get(1).getCastId());
        for (int i = 0; i < 4; i++) {
            update.execute();
        }
        assertEquals(1, session.showers.size());
        assertEquals(700, last().getShowers().get(0).getCenterX());
        for (int i = 0; i < 4; i++) {
            update.execute();
        }
        assertTrue(session.showers.isEmpty());
        long before = last().getTick();
        update.execute();
        assertEquals(before + 1, last().getTick());
    }

    @Test
    void secondCastWhileShowerFallsIsRefusedAndChangesNothing() {
        CastMeteorShowerInteractor caster = caster(settings(1));
        caster.execute(new CastSpellInputData("starburst", 500, 500));
        update.execute();
        caster.execute(new CastSpellInputData("starburst", 700, 500));
        assertEquals(1, successes.size());
        assertEquals(List.of("A meteor shower is already falling."), failures);
        assertEquals(1, session.showers.size());
        assertEquals(500, session.showers.get(0).getCenterX());
    }

    @Test
    void newShowerCanBeCastOnceThePreviousOneEnds() {
        CastMeteorShowerInteractor caster = caster(settings(1));
        caster.execute(new CastSpellInputData("starburst", 500, 500));
        // The test settings last 6 ticks; the first update starts the shower at age 0.
        for (int i = 0; i < 7; i++) {
            update.execute();
        }
        assertTrue(session.showers.isEmpty());
        caster.execute(new CastSpellInputData("starburst", 700, 500));
        assertEquals(2, successes.size());
        assertTrue(failures.isEmpty());
        assertEquals(700, session.showers.get(0).getCenterX());
    }

    @Test
    void playerDefeatFreezesAgesClockAndNewImpactProduction() {
        cast(settings(1, 3), "starburst", 500, 500);
        update.execute();
        final UpdateMeteorShowersOutputData before = last();
        session.player.takeDamage(10);
        update.execute();
        update.execute();
        assertEquals(before.getTick(), last().getTick());
        assertEquals(before.getShowers().get(0).getAgeTicks(),
                last().getShowers().get(0).getAgeTicks());
        assertTrue(last().getImpacts().isEmpty());
    }

    @Test
    void invalidRequestsRejectWithoutStateAndCoincidentAimSucceeds() {
        CastMeteorShowerInteractor caster = caster(settings(1));
        caster.execute(new CastSpellInputData("fireball", 500, 500));
        caster.execute(new CastSpellInputData(null, 500, 500));
        caster.execute(new CastSpellInputData("starburst", Double.NaN, 500));
        caster.execute(new CastSpellInputData("starburst", 500, Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> caster.execute(null));
        assertEquals(4, failures.size());
        assertTrue(session.showers.isEmpty());
        caster.execute(new CastSpellInputData("starburst", 24, 24));
        assertEquals(1, successes.size());
        assertEquals(24, session.showers.get(0).getCenterX());
        session.player.takeDamage(10);
        caster.execute(new CastSpellInputData("starburst", 500, 500));
        assertEquals(5, failures.size());
        assertEquals(1, session.showers.size());
    }

    @Test
    void fullReferenceEmitsExactlyTwentyFourImpactsThenExpires() {
        cast(new MeteorShowerSettings(240, 96, 1, 360,
                MeteorShowerSettings.referenceLandings()), "starburst", 500, 500);
        for (int i = 0; i <= 360; i++) {
            update.execute();
        }
        assertTrue(session.showers.isEmpty());
        assertEquals(24, outputs.stream().mapToInt(o -> o.getImpacts().size()).sum());
        assertTrue(outputs.get(59).getImpacts().isEmpty());
        assertEquals(1, outputs.get(60).getImpacts().size());
        assertEquals(288, outputs.get(288).getShowers().get(0).getAgeTicks());
        assertEquals(1, outputs.get(288).getImpacts().size());
        assertEquals(0, outputs.get(0).getShowers().get(0).getAgeTicks());
        assertThrows(UnsupportedOperationException.class,
                () -> outputs.get(0).getShowers().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> outputs.get(0).getShowers().get(0).getLandings().clear());
    }

    @Test
    void sameTickImpactsRemainSeparateAndSkipDefeatedEnemies() {
        Enemy enemy = enemy(495, 495, 1);
        session.enemies.add(enemy);
        cast(settings(0, 0), "starburst", 500, 500);
        update.execute();
        assertTrue(enemy.isDefeated());
        assertEquals(2, last().getImpacts().size());
        assertEquals(2, session.enemyReads);
        assertEquals(0, enemy.getHealth());
    }

    @Test
    void realDaoSharesPlayerAndWaveButReturnsImmutableShowerSnapshots() {
        EnemyWave wave = new EnemyWave();
        Enemy enemy = enemy(495, 495, 5);
        wave.startNextWave(List.of(enemy));
        InMemoryCastSpellDataAccessObject dao =
                new InMemoryCastSpellDataAccessObject(session.player, wave);
        MeteorShower shower = new MeteorShower(1, 500, 500, settings(1));
        assertFalse(dao.hasActiveMeteorShower());
        dao.addMeteorShower(shower);
        assertTrue(dao.hasActiveMeteorShower());
        assertEquals(session.player, dao.getPlayer());
        assertEquals(enemy, dao.getEnemies().get(0));
        assertThrows(UnsupportedOperationException.class, () -> dao.getMeteorShowers().clear());
        assertThrows(NullPointerException.class, () -> dao.addMeteorShower(null));
        assertTrue(dao.removeMeteorShower(shower));
        assertFalse(dao.hasActiveMeteorShower());
        assertFalse(dao.removeMeteorShower(shower));
    }

    @Test
    void invalidUpdaterDimensionsAndCollaboratorsAreRejected() {
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new UpdateMeteorShowersInteractor(session, session, outputs::add,
                            bad, 1000));
        }
        assertThrows(NullPointerException.class,
                () -> new UpdateMeteorShowersInteractor(null, session, outputs::add, 1000, 1000));
    }

    private CastMeteorShowerInteractor caster(MeteorShowerSettings settings) {
        return new CastMeteorShowerInteractor(session, feedback, new MeteorShowerSpell(), settings);
    }

    private void cast(MeteorShowerSettings settings, String id, double x, double y) {
        caster(settings).execute(new CastSpellInputData(id, x, y));
    }

    private static MeteorShowerSettings settings(int... ticks) {
        List<MeteorShowerSettings.Landing> landings = new ArrayList<>();
        for (int tick : ticks) {
            landings.add(new MeteorShowerSettings.Landing(tick, 0, 0));
        }
        return new MeteorShowerSettings(100, 40, 1, 6, landings);
    }

    private static Enemy enemy(double x, double y, int health) {
        return new Enemy(x, y, 10, 10, 0, health);
    }

    private UpdateMeteorShowersOutputData last() {
        return outputs.get(outputs.size() - 1);
    }

    private static final class Session implements CastMeteorShowerDataAccessInterface,
            UpdateMeteorShowersDataAccessInterface, EnemyTargetingDataAccessInterface {
        private final Player player = new Player(0, 0, 48, 4, 10);
        private final List<MeteorShower> showers = new ArrayList<>();
        private final List<Enemy> enemies = new ArrayList<>();
        private int enemyReads;

        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public boolean hasActiveMeteorShower() {
            return !showers.isEmpty();
        }

        @Override
        public void addMeteorShower(MeteorShower shower) {
            showers.add(shower);
        }

        @Override
        public List<MeteorShower> getMeteorShowers() {
            return List.copyOf(showers);
        }

        @Override
        public boolean removeMeteorShower(MeteorShower shower) {
            return showers.remove(shower);
        }

        @Override
        public List<Enemy> getEnemies() {
            enemyReads++;
            return List.copyOf(enemies);
        }
    }
}
