package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.Shield;
import entity.TestTerrain;
import entity.TileMap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests how mobs hurt the player (Generate Mob Waves, step 4 "Attack" and extension 4c) with no
 * Swing, files or sleeps. Each call to {@code tick} is one simulated game tick.
 */
class MobCombatTest {
    private final Shield shield = new Shield();

    private static final int WORLD_WIDTH = 960;
    private static final int WORLD_HEIGHT = 640;
    private static final TileMap OPEN_GROUND = TestTerrain.openGround(30, 20);
    private static final int PLAYER_SIZE = 48;
    private static final double PLAYER_LEFT = 456;
    private static final double PLAYER_TOP = 296;
    private static final double SLIME_WIDTH = 56;
    private static final double SLIME_HEIGHT = 34;
    private static final int COOLDOWN = 60;
    /** A slime this far right of the player starts 4 px away and touches it two ticks later. */
    private static final Hitbox RIGHT_OF_PLAYER = new Hitbox(
            PLAYER_LEFT + PLAYER_SIZE + 4, PLAYER_TOP + 7, SLIME_WIDTH, SLIME_HEIGHT);
    private static final Hitbox LEFT_OF_PLAYER = new Hitbox(
            PLAYER_LEFT - SLIME_WIDTH - 4, PLAYER_TOP + 7, SLIME_WIDTH, SLIME_HEIGHT);
    private static final Hitbox FAR_CORNER = new Hitbox(16, 16, SLIME_WIDTH, SLIME_HEIGHT);

    private Player player;
    private EnemyWave wave;
    private final List<GenerateMobWavesOutputData> outputs = new ArrayList<>();

    /** Session fake: the shared player and wave, and walkable ground everywhere. */
    private final class Session implements GenerateMobWavesDataAccessInterface {
        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public EnemyWave getEnemyWave() {
            return wave;
        }

        @Override
        public boolean isWalkable(Hitbox area) {
            return true;
        }

        @Override
        public Shield getShield() {
            return shield;
        }
    }

    /** Presenter fake that keeps every result. */
    private final class Recorder implements GenerateMobWavesOutputBoundary {
        @Override
        public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
            outputs.add(outputData);
        }

        @Override
        public void prepareFailView(GenerateMobWavesOutputData outputData, String message) {
            outputs.add(outputData);
        }
    }

    @BeforeEach
    void setUp() {
        player = new Player(PLAYER_LEFT, PLAYER_TOP, PLAYER_SIZE, 4, 10);
        wave = new EnemyWave();
    }

    private GenerateMobWavesInteractor interactor(MobCombatSettings combat, Hitbox... spots) {
        List<Hitbox> candidates = List.of(spots);
        MobWaveSettings settings = new MobWaveSettings(spots.length, SLIME_WIDTH, SLIME_HEIGHT,
                2);
        return new GenerateMobWavesInteractor(new Session(), new Recorder(),
                (width, height, worldWidth, worldHeight, playerBox) -> candidates,
                settings, combat, WORLD_WIDTH, WORLD_HEIGHT);
    }

    private static void tick(GenerateMobWavesInteractor interactor, int moveX) {
        interactor.execute(new GenerateMobWavesInputData(moveX, 0));
    }

    /** Starts the wave, then ticks until the player's health first drops; returns that tick. */
    private int tickUntilFirstHit(GenerateMobWavesInteractor interactor) {
        int startHealth = player.getHealth();
        tick(interactor, 1);
        for (int ticks = 1; ticks < 100; ticks++) {
            if (player.getHealth() < startHealth) {
                return ticks;
            }
            tick(interactor, 0);
        }
        throw new AssertionError("The slime never hit the player");
    }

    @Test
    void touchingSlimeDealsContactDamageThenWaitsForItsCooldown() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), RIGHT_OF_PLAYER);

        tickUntilFirstHit(interactor);
        assertEquals(9, player.getHealth());

        for (int waited = 1; waited < COOLDOWN; waited++) {
            tick(interactor, 0);
            assertEquals(9, player.getHealth(), "hit again during the cooldown, tick " + waited);
        }
        tick(interactor, 0);
        assertEquals(8, player.getHealth());
    }

    /** Starts the wave, then ticks until the player's shield breaks on a blocked hit. */
    private void tickUntilShieldBreaks(GenerateMobWavesInteractor interactor) {
        tick(interactor, 1);
        for (int ticks = 1; ticks < 100; ticks++) {
            if (shield.getBrokenTicksLeft() > 0) {
                return;
            }
            tick(interactor, 0);
        }
        throw new AssertionError("The shield never blocked the slime");
    }

    // ----- Use Case 11: a raised shield facing the attacker blocks its blow -----

    @Test
    void raisedShieldFacingTheSlimeBlocksItsHitButThePlayerIsStillPushed() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN, 32, 8), RIGHT_OF_PLAYER);
        // The first tick steps right, so the player faces the slime.
        shield.update(true);

        tickUntilShieldBreaks(interactor);

        assertEquals(10, player.getHealth());
        assertFalse(shield.isRaised());
        assertTrue(player.isStunned(), "a blocked blow still pushes the player");
        assertFalse(player.isHurt(), "but the player does not flinch as if hit");
        while (player.isStunned()) {
            player.move(1, 0, OPEN_GROUND);
        }
        assertEquals(PLAYER_LEFT - 32, player.getX(), 1e-9);
    }

    @Test
    void unblockedHitHurtsThePlayer() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN, 32, 8), RIGHT_OF_PLAYER);

        tickUntilFirstHit(interactor);

        assertTrue(player.isHurt());
    }

    @Test
    void slimesNextHitLandsWhileTheShieldIsBroken() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), RIGHT_OF_PLAYER);
        shield.update(true);
        tickUntilShieldBreaks(interactor);

        for (int waited = 0; waited < COOLDOWN; waited++) {
            tick(interactor, 0);
        }

        assertEquals(9, player.getHealth());
    }

    @Test
    void raisedShieldDoesNotStopSlimeBehindAndStaysUp() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), LEFT_OF_PLAYER);
        // The first tick steps right, so the player turns its back on the slime.
        shield.update(true);

        tickUntilFirstHit(interactor);

        assertEquals(9, player.getHealth());
        assertTrue(shield.isRaised());
        assertEquals(0, shield.getBrokenTicksLeft());
    }

    @Test
    void eachSlimeHasItsOwnCooldown() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), RIGHT_OF_PLAYER, LEFT_OF_PLAYER);

        tickUntilFirstHit(interactor);

        assertEquals(8, player.getHealth());
    }

    @Test
    void contactDamageComesFromTheSettings() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 3, COOLDOWN), RIGHT_OF_PLAYER);

        tickUntilFirstHit(interactor);

        assertEquals(7, player.getHealth());
    }

    @Test
    void slimesOutOfReachDoNotAttack() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), FAR_CORNER);

        tick(interactor, 1);
        for (int ticks = 0; ticks < 20; ticks++) {
            tick(interactor, 0);
        }

        assertEquals(10, player.getHealth());
    }

    @Test
    void harmlessMobsNeverHurtThePlayer() {
        MobWaveSettings settings = new MobWaveSettings(1, SLIME_WIDTH, SLIME_HEIGHT, 2);
        GenerateMobWavesInteractor interactor = new GenerateMobWavesInteractor(new Session(),
                new Recorder(),
                (width, height, worldWidth, worldHeight, playerBox) -> List.of(RIGHT_OF_PLAYER),
                settings, WORLD_WIDTH, WORLD_HEIGHT);

        tick(interactor, 1);
        for (int ticks = 0; ticks < 200; ticks++) {
            tick(interactor, 0);
        }

        assertEquals(10, player.getHealth());
        assertEquals(1, wave.getActiveEnemies().get(0).getMaxHealth());
    }

    @Test
    void healthNeverDropsBelowZeroWhenSeveralSlimesHitTheLastPoint() {
        player.takeDamage(9);
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), RIGHT_OF_PLAYER, LEFT_OF_PLAYER);

        tickUntilFirstHit(interactor);

        assertEquals(0, player.getHealth());
        assertFalse(player.isAlive());
    }

    @Test
    void defeatedPlayerFreezesTheWave() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), FAR_CORNER);
        tick(interactor, 1);
        tick(interactor, 0);
        Enemy slime = wave.getActiveEnemies().get(0);
        final double leftBefore = slime.getX();
        final double topBefore = slime.getY();

        player.takeDamage(10);
        tick(interactor, 0);
        tick(interactor, 0);

        assertEquals(leftBefore, slime.getX());
        assertEquals(topBefore, slime.getY());
        assertEquals(1, outputs.get(outputs.size() - 1).getEnemies().size());
    }

    @Test
    void defeatedPlayerStartsNoWave() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), FAR_CORNER);
        player.takeDamage(10);

        tick(interactor, 1);

        assertFalse(wave.hasStarted());
        assertEquals(0, outputs.get(0).getWaveNumber());
    }

    @Test
    void slimesSpawnWithTheConfiguredHealthAndReportIt() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(3, 1, COOLDOWN), FAR_CORNER);

        tick(interactor, 1);
        wave.getActiveEnemies().get(0).takeDamage(1);
        tick(interactor, 0);

        EnemyOutputData reported = outputs.get(1).getEnemies().get(0);
        assertEquals(2, reported.getHealth());
        assertEquals(3, reported.getMaxHealth());
    }

    @Test
    void hitKnocksThePlayerStraightAwayFromTheSlime() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN, 32, 8), RIGHT_OF_PLAYER);

        tickUntilFirstHit(interactor);
        assertTrue(player.isStunned());
        while (player.isStunned()) {
            player.move(1, 0, OPEN_GROUND);
        }

        // The slime was to the right at the same height, so the push is straight left.
        assertEquals(PLAYER_LEFT - 32, player.getX(), 1e-9);
        assertEquals(PLAYER_TOP, player.getY(), 1e-9);
    }

    @Test
    void settingsWithoutKnockbackDoNotStun() {
        GenerateMobWavesInteractor interactor = interactor(
                new MobCombatSettings(1, 1, COOLDOWN), RIGHT_OF_PLAYER);

        tickUntilFirstHit(interactor);

        assertFalse(player.isStunned());
    }

    @Test
    void combatSettingsRejectValuesOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> new MobCombatSettings(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new MobCombatSettings(1, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new MobCombatSettings(1, 1, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new MobCombatSettings(1, 1, 1, -1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new MobCombatSettings(1, 1, 1, Double.NaN, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new MobCombatSettings(1, 1, 1, 1, -1));
    }

    @Test
    void combatSettingsKeepTheirValues() {
        MobCombatSettings combat = new MobCombatSettings(2, 3, 4);
        final MobCombatSettings harmless = MobCombatSettings.harmless();

        assertEquals(2, combat.getEnemyHealth());
        assertEquals(3, combat.getContactDamage());
        assertEquals(4, combat.getAttackCooldownTicks());
        assertEquals(0, combat.getKnockbackDistance());
        assertEquals(0, combat.getKnockbackTicks());
        MobCombatSettings pushing = new MobCombatSettings(1, 1, 60, 32, 12);
        assertEquals(32, pushing.getKnockbackDistance());
        assertEquals(12, pushing.getKnockbackTicks());
        assertEquals(1, harmless.getEnemyHealth());
        assertEquals(0, harmless.getContactDamage());
        assertTrue(harmless.getAttackCooldownTicks() >= 0);
    }
}
