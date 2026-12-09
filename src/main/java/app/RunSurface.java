package app;

import entity.ChainLightningSpell;
import entity.CrystalBurstSpell;
import entity.FireballSpell;
import entity.RunProgress;
import entity.TileMap;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.pause.PauseMenuController;
import java.util.Map;
import java.util.Optional;
import view.EnemySprite;
import view.EnemyWaveLayer;
import view.GameOverPanel;
import view.GamePanel;
import view.GameWindow;
import view.GoldSnapRenderer;
import view.HealEffectSprite;
import view.HitboxOverlayKey;
import view.KeyboardInput;
import view.MapLayer;
import view.MeteorShowerLayer;
import view.MeteorShowerSprite;
import view.MouseCastInput;
import view.PauseKey;
import view.PlayerHealthHud;
import view.PlayerSprite;
import view.ProjectileLayer;
import view.ShieldKey;
import view.ShieldLayer;
import view.SpellPathLayer;

/**
 * Owns the Swing surface, input bindings, and workers attached to one isolated run, including
 * the death screen shown over its arena once the run ends.
 */
final class RunSurface {
    private final RunConfiguration run;
    private final GamePanel panel;
    private final GameOverPanel gameOverPanel;
    private final GameLoop loop;
    private final Optional<DrawingFeature> drawing;

    RunSurface(RunConfiguration run, TileMap terrain, MapLayer map,
               ProjectileConfiguration projectiles, Map<String, EnemySprite> sprites,
               int width, int height, PauseMenuController pause, GameWindow window,
               GameOverFeature gameOver) {
        this.run = run;
        final KeyboardInput keyboard = new KeyboardInput();
        final ShieldKey shieldKey = new ShieldKey();
        EnemyWaveLayer enemies = Main.createEnemyWaveLayer(run.getWaveViewModel(), sprites);
        ProjectileLayer flight = new ProjectileLayer(run.getCastViewModel(),
                projectiles.getSprites());
        panel = new GamePanel(run.getGameViewModel(), PlayerSprite.wizard(), map, enemies,
                flight, new PlayerHealthHud(), new HealEffectSprite(), width, height);
        ChainLightningSpell lightning = new ChainLightningSpell();
        panel.setSpellPathLayer(new SpellPathLayer(run.getCastViewModel(),
                Map.of(lightning.getId(), new GoldSnapRenderer())));
        panel.setMeteorShowerLayer(new MeteorShowerLayer(run.getCastViewModel(),
                new MeteorShowerSprite()));
        panel.setShieldLayer(new ShieldLayer(run.getShieldViewModel()));
        if (terrain.getWidthInPixels() > width || terrain.getHeightInPixels() > height) {
            panel.followPlayer();
        }
        panel.addKeyListener(keyboard);
        panel.addFocusListener(keyboard.focus());
        panel.addKeyListener(shieldKey);
        panel.addFocusListener(shieldKey.focus());
        panel.addKeyListener(new HitboxOverlayKey(enemies));
        PauseKey.bind(panel, pause);
        CastSpellController casts = run.getCasting().getController();
        drawing = DrawingFeature.installRecognition(panel,
                new MouseCastInput(Main.pointerCast(panel, casts, new FireballSpell().getId())),
                run.getCasting().getAvailableSpellIds(),
                (spell, x, y) -> casts.queueCast(spell, x, y), run.getSounds());
        drawing.ifPresentOrElse(feature -> feature.watchWindow(window), () -> {
            Main.installDevelopmentSpellInputs(panel, casts,
                    new CrystalBurstSpell().getId(), lightning.getId());
        });
        RunResultsViewModel results = new RunResultsViewModel();
        gameOverPanel = gameOver.createPanel(run.getRunData(), results, panel);
        loop = run.createLoop(keyboard, shieldKey, panel,
                gameOver.createEndRun(run.getRunData(), results));
    }

    GamePanel getPanel() {
        return panel;
    }

    GameOverPanel getGameOverPanel() {
        return gameOverPanel;
    }

    /**
     * Whether this surface's run has ended (the player fell); read it on Swing's thread.
     *
     * @return true once the player has fallen and the run has ended
     */
    boolean isOver() {
        return run.getRunData().getRun().isOver();
    }

    void resume() {
        loop.resume();
        loop.start();
    }

    void pause() {
        loop.pause();
    }

    Optional<RunProgress> freeze() {
        loop.pause();
        run.getCasting().getController().closeInput();
        return run.getProgress().getCurrentProgress();
    }

    void close() {
        loop.stop();
        run.getCasting().getController().closeInput();
        drawing.ifPresent(feature -> feature.close());
        gameOverPanel.release();
    }
}
