package app;

import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.game.GameController;
import interface_adapter.game_over.EndRunController;
import interface_adapter.shield.ShieldController;
import javax.swing.JPanel;
import view.KeyboardInput;
import view.ShieldKey;

/**
 * Runs the game at a fixed 60 ticks per second on its own thread.
 * Each tick: read input -> update the game (use cases) -> check for the end of the run -> ask
 * Swing to repaint.
 * It contains no game rules; it only decides when they run.
 */
public class GameLoop implements Runnable {
    /** How many ticks the loop runs each second. */
    static final int TICKS_PER_SECOND = 60;

    private final GameController controller;
    private final EnemyWaveController enemyWaveController;
    private final CastSpellController castSpellController;
    private final EndRunController endRunController;
    private final KeyboardInput keyboard;
    private final ShieldController shieldController;
    private final ShieldKey shieldKey;
    private final JPanel screen;
    private volatile boolean running;
    private volatile boolean paused;
    private Thread thread;

    /**
     * Creates the loop. It does not run until {@link #start()} is called.
     *
     * @param controller          the player's controller, ticked first
     * @param enemyWaveController the mob-wave controller, ticked after the player
     * @param castSpellController launches casts and updates projectiles after enemies
     * @param endRunController    times the run and ends it once the player falls, ticked last
     * @param keyboard            where the held keys are read from each tick
     * @param screen              the panel to repaint after each tick
     */
    public GameLoop(GameController controller, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController, EndRunController endRunController,
                    KeyboardInput keyboard, JPanel screen) {
        this(controller, null, null, enemyWaveController, castSpellController, endRunController,
                keyboard, screen);
    }

    /**
     * Creates the loop with the player's shield. It does not run until {@link #start()} is
     * called.
     *
     * @param controller          the player's controller, ticked first
     * @param shieldController    the shield's controller, ticked after the player and before
     *                            the mobs, or {@code null} for a game without a shield
     * @param shieldKey           where the shield key is read from each tick, or {@code null}
     *                            for a game without a shield
     * @param enemyWaveController the mob-wave controller, ticked after the shield
     * @param castSpellController launches casts and updates projectiles after enemies
     * @param endRunController    times the run and ends it once the player falls, ticked last
     * @param keyboard            where the held keys are read from each tick
     * @param screen              the panel to repaint after each tick
     */
    public GameLoop(GameController controller, ShieldController shieldController,
                    ShieldKey shieldKey, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController, EndRunController endRunController,
                    KeyboardInput keyboard, JPanel screen) {
        this.controller = controller;
        this.shieldController = shieldController;
        this.shieldKey = shieldKey;
        this.enemyWaveController = enemyWaveController;
        this.castSpellController = castSpellController;
        this.endRunController = endRunController;
        this.keyboard = keyboard;
        this.screen = screen;
    }

    /** Starts the loop on a new daemon thread. Does nothing if it is already running. */
    public void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this, "game-loop");
        thread.setDaemon(true);   // don't keep the program alive after the window closes
        thread.start();
    }

    /** Asks the loop to stop; it finishes its current pass and then ends. */
    public void stop() {
        running = false;
    }

    /**
     * Stops running ticks until {@link #resume()} is called. The thread keeps going, so resuming
     * is instant. A tick already in progress finishes first.
     */
    public void pause() {
        paused = true;
    }

    /**
     * Runs ticks again after {@link #pause()}. Time spent paused is skipped, not caught up.
     * Does nothing if the loop is not paused.
     */
    public void resume() {
        paused = false;
    }

    @Override
    public void run() {
        final double nanosPerTick = 1_000_000_000.0 / TICKS_PER_SECOND;
        double pendingTicks = 0;
        long last = System.nanoTime();

        while (running) {
            long now = System.nanoTime();
            if (paused) {
                // Forget the paused time, so resuming does not run a burst of catch-up ticks.
                pendingTicks = 0;
            } else {
                pendingTicks += (now - last) / nanosPerTick;
            }
            last = now;

            if (pendingTicks >= 1) {
                tick();
                pendingTicks--;
            }

            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /** Runs one scheduled tick on the game-loop thread; also used by integration tests. */
    void tick() {
        // 1. input: read the keys once so every controller sees the same input this tick
        boolean up = keyboard.isUp();
        boolean down = keyboard.isDown();
        boolean left = keyboard.isLeft();
        boolean right = keyboard.isRight();
        // 2. update: the player moves first, then the shield goes up or down so it already
        //    blocks this tick's arrows, then the mobs chase the player's new position
        controller.tick(up, down, left, right);
        if (shieldController != null) {
            shieldController.tick(shieldKey.isHeld());
        }
        enemyWaveController.tick(up, down, left, right);
        castSpellController.tick();
        // 3. end of run: count the tick survived, or end the run if the player has fallen
        endRunController.tick();
        // 4. render: Swing calls GamePanel.paintComponent on its own thread
        screen.repaint();
    }
}
