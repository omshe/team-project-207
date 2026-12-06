package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryEnemyWaveDataAccessObject;
import data_access.InMemoryShieldDataAccessObject;
import entity.CrystalBurstSpell;
import entity.EnemyProjectile;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import entity.Shield;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.game.GameController;
import interface_adapter.game.GamePresenter;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import interface_adapter.game.PlayerAnimation;
import interface_adapter.game_over.EndRunController;
import interface_adapter.shield.ShieldController;
import interface_adapter.shield.ShieldPresenter;
import interface_adapter.shield.ShieldViewModel;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.ShieldCastGuard;
import use_case.generate_mob_waves.EdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.EnemyKind;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.Knockback;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.SingleKindRoster;
import use_case.raise_shield.RaiseShieldInteractor;
import use_case.update_game.UpdateGameInteractor;
import view.KeyboardInput;
import view.ShieldKey;

/**
 * Wires the shield the way {@code Main} does (minus the window) and checks Use Case 11 end to
 * end: Space raises the shield in the same tick that the mobs' arrows fly, and no spell is cast
 * while it is up.
 */
class ShieldWiringTest {
    private final Player player = new Player(456, 296, 48, 4, 10);
    private final EnemyWave wave = new EnemyWave();
    private final Shield shield = new Shield();
    private final InMemoryEnemyWaveDataAccessObject session =
            new InMemoryEnemyWaveDataAccessObject(player, wave, null, shield);
    private final InMemoryShieldDataAccessObject shieldData = Main.createShieldData(session);
    private final ShieldViewModel shieldViewModel = new ShieldViewModel();
    private final GameViewModel gameViewModel = new GameViewModel(
            new GameState(456, 296, 48, PlayerAnimation.IDLE, false, 0, 10, 10));
    private final CastSpellViewModel castViewModel = new CastSpellViewModel();
    private final ShieldKey shieldKey = new ShieldKey();
    private CastSpellController casting;
    private GameLoop loop;
    private JPanel surface;

    @BeforeEach
    void setUp() throws Exception {
        GameController movement = new GameController(new UpdateGameInteractor(player, 960, 640,
                new GamePresenter(gameViewModel)));
        ShieldController shieldController = new ShieldController(
                new RaiseShieldInteractor(shieldData, new ShieldPresenter(shieldViewModel)));
        EnemyWaveController enemies = new EnemyWaveController(new GenerateMobWavesInteractor(
                session,
                new EnemyWavePresenter(new EnemyWaveViewModel()),
                new EdgeSpawnPositionStrategy(16), new MobWaveSettings(1, 56, 34, 0),
                new SingleKindRoster(new EnemyKind("slime", 56, 34, 0, 1,
                        (enemy, context) -> enemy.standStill())),
                new Knockback(32, 8), 960, 640));
        casting = Main.createCastConfiguration(player, wave, ChainLightningWiringTest.terrain(),
                castViewModel,
                Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()),
                shieldData).getController();
        SwingUtilities.invokeAndWait(() -> surface = new JPanel());
        loop = new GameLoop(movement, shieldController, shieldKey, enemies, casting,
                new EndRunController(() -> {}), new KeyboardInput(), surface);
    }

    @Test
    void shieldingAndCastingShareTheRunsOneShield() {
        // The shield the mobs ask to absorb blows is the one the cast guard asks about.
        assertSame(session.getShield(), shieldData.getShield());
        assertSame(session.getPlayer(), shieldData.getPlayer());
    }

    private void space(int eventId) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            KeyEvent event = new KeyEvent(surface, eventId, 0, 0, KeyEvent.VK_SPACE, ' ');
            if (eventId == KeyEvent.KEY_PRESSED) {
                shieldKey.keyPressed(event);
            } else {
                shieldKey.keyReleased(event);
            }
        });
    }

    @Test
    void holdingSpaceRaisesTheShieldBeforeArrowsFlySoItAbsorbsOneItFaces() throws Exception {
        // This arrow flies left into the player's right edge, which the new player faces.
        wave.addEnemyProjectile(new EnemyProjectile(509, 315, 10, 10, -5, 0, 2));
        space(KeyEvent.KEY_PRESSED);

        loop.tick();

        assertEquals(10, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        assertFalse(shield.isRaised(), "the shield broke absorbing it");

        // The shield is shown before the mobs act, so the screen catches up one tick later.
        loop.tick();
        assertFalse(shieldViewModel.getState().isRaised());
        assertTrue(shieldViewModel.getState().getFlashStrength() > 0);
        assertTrue(shieldViewModel.getState().getRechargeProgress() < 1);
    }

    @Test
    void blockedArrowPushesThePlayerWithoutTheHurtFlash() throws Exception {
        wave.addEnemyProjectile(new EnemyProjectile(509, 315, 10, 10, -5, 0, 2));
        space(KeyEvent.KEY_PRESSED);

        loop.tick();
        loop.tick();

        assertTrue(player.isStunned(), "the blocked arrow still pushes the player");
        assertNotEquals(PlayerAnimation.HURT, gameViewModel.getState().getPlayerAnimation());
    }

    @Test
    void unblockedArrowPlaysTheHurtFlash() throws Exception {
        wave.addEnemyProjectile(new EnemyProjectile(509, 315, 10, 10, -5, 0, 2));

        loop.tick();
        loop.tick();

        assertEquals(8, player.getHealth());
        assertEquals(PlayerAnimation.HURT, gameViewModel.getState().getPlayerAnimation());
    }

    @Test
    void spellCastWhileSpaceIsHeldIsRefusedAndWorksOnceReleased() throws Exception {
        space(KeyEvent.KEY_PRESSED);
        loop.tick();
        assertTrue(shieldViewModel.getState().isRaised());

        casting.queueCast("fireball", 900, 300);
        loop.tick();
        assertTrue(castViewModel.getState().getProjectiles().isEmpty());
        assertEquals(ShieldCastGuard.SHIELD_UP_MESSAGE,
                castViewModel.getState().getStatusMessage());

        space(KeyEvent.KEY_RELEASED);
        loop.tick();
        casting.queueCast("fireball", 900, 300);
        loop.tick();
        assertEquals(1, castViewModel.getState().getProjectiles().size());
    }

    @Test
    void losingFocusLowersTheShield() throws Exception {
        space(KeyEvent.KEY_PRESSED);
        loop.tick();
        assertTrue(shieldViewModel.getState().isRaised());

        SwingUtilities.invokeAndWait(() -> shieldKey.focus().focusLost(
                new FocusEvent(surface, FocusEvent.FOCUS_LOST)));
        loop.tick();

        assertFalse(shieldViewModel.getState().isRaised());
    }
}
