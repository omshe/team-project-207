package app;

import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.game.GameController;
import interface_adapter.game_over.EndRunController;
import interface_adapter.run.RunTimingController;
import interface_adapter.shield.ShieldController;
import javax.swing.JPanel;
import view.KeyboardInput;
import view.ShieldKey;

/**
 * Runs the game at a fixed 60 ticks per second on its own thread.
 * Each tick: read input -> update the game (use cases) -> count active time -> check for the
 * end of the run -> ask Swing to repaint.
 * It contains no game rules; it only decides when they run.
 */
public class GameLoop implements Runnable {
    private static final int TICKS_PER_SECOND = 60;

    private final GameController controller;
    private final EnemyWaveController enemyWaveController;
    private final CastSpellController castSpellController;
    private final EndRunController endRunController;
    private final KeyboardInput keyboard;
    private final ShieldController shieldController;
    private final ShieldKey shieldKey;
    private final JPanel screen;
    private final RunTimingController timing;
    private volatile boolean running;
    private volatile boolean paused;
    private volatile long scheduleGeneration;
    private Thread thread;

    /**
     * Creates the loop. It does not run until {@link #start()} is called.
     *
     * @param controller          the player's controller, ticked first
     * @param enemyWaveController the mob-wave controller, ticked after the player
     * @param castSpellController launches casts and updates projectiles after enemies
     * @param keyboard            where the held keys are read from each tick
     * @param screen              the panel to repaint after each tick
     */
    public GameLoop(GameController controller, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController,
                    KeyboardInput keyboard, JPanel screen) {
        this(controller, enemyWaveController, castSpellController, keyboard, screen, null);
    }

    /**
     * Creates a loop with active-time notifications at gameplay boundaries.
     *
     * @param controller player movement controller
     * @param enemyWaveController wave controller, run after movement
     * @param castSpellController casting controller, run after waves
     * @param keyboard held-key input
     * @param screen panel to repaint
     * @param timing run timing controller, or null for an untracked simulation
     */
    public GameLoop(GameController controller, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController, KeyboardInput keyboard,
                    JPanel screen, RunTimingController timing) {
        this(controller, null, null, enemyWaveController, castSpellController, keyboard,
                screen, timing);
    }

    /**
     * Creates an untracked loop with shield input before enemy updates.
     *
     * @param controller player movement controller
     * @param shieldController shield controller, or null for no shield input
     * @param shieldKey shield input; required when the shield controller is supplied
     * @param enemyWaveController wave controller
     * @param castSpellController casting controller
     * @param keyboard movement input
     * @param screen panel to repaint
     */
    public GameLoop(GameController controller, ShieldController shieldController,
                    ShieldKey shieldKey, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController, KeyboardInput keyboard,
                    JPanel screen) {
        this(controller, shieldController, shieldKey, enemyWaveController, castSpellController,
                keyboard, screen, null);
    }

    /**
     * Creates a loop with shared shield input and active-time notifications.
     *
     * @param controller player movement controller
     * @param shieldController shield controller, or null for no shield input
     * @param shieldKey shield input; required when the shield controller is supplied
     * @param enemyWaveController wave controller
     * @param castSpellController casting controller
     * @param keyboard movement input
     * @param screen panel to repaint
     * @param timing run timing controller, or null for an untracked simulation
     */
    public GameLoop(GameController controller, ShieldController shieldController,
                    ShieldKey shieldKey, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController, KeyboardInput keyboard,
                    JPanel screen, RunTimingController timing) {
        this(controller, shieldController, shieldKey, enemyWaveController, castSpellController,
                keyboard, screen, timing, null);
    }

    /**
     * Creates a loop that also ends the run once the player falls.
     *
     * @param controller player movement controller
     * @param shieldController shield controller, or null for no shield input
     * @param shieldKey shield input; required when the shield controller is supplied
     * @param enemyWaveController wave controller
     * @param castSpellController casting controller
     * @param keyboard movement input
     * @param screen panel to repaint
     * @param timing run timing controller, or null for an untracked simulation
     * @param endRunController ends the run once the player falls, ticked after timing so the
     *                         run's time is final; or null for a run without a death screen
     */
    public GameLoop(GameController controller, ShieldController shieldController,
                    ShieldKey shieldKey, EnemyWaveController enemyWaveController,
                    CastSpellController castSpellController, KeyboardInput keyboard,
                    JPanel screen, RunTimingController timing,
                    EndRunController endRunController) {
        this.controller = controller;
        this.shieldController = shieldController;
        this.shieldKey = shieldKey;
        this.enemyWaveController = enemyWaveController;
        this.castSpellController = castSpellController;
        this.endRunController = endRunController;
        this.keyboard = keyboard;
        this.screen = screen;
        this.timing = timing;
    }

    /** Starts the loop on a new daemon thread. Does nothing if it is already running. */
    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        if (!paused && timing != null) {
            timing.resume();
        }
        thread = new Thread(this, "game-loop");
        thread.setDaemon(true);   // don't keep the program alive after the window closes
        thread.start();
    }

    /** Stops scheduling after the current tick finishes and freezes active time. */
    public synchronized void stop() {
        running = false;
        pause();
    }

    /**
     * Stops running ticks until {@link #resume()} is called. The thread keeps going, so resuming
     * is instant. Waits for any in-progress tick, then freezes time before returning.
     */
    public synchronized void pause() {
        paused = true;
        scheduleGeneration++;
        if (timing != null) {
            timing.pause();
        }
    }

    /**
     * Runs ticks again after {@link #pause()}. Time spent paused is skipped, not caught up.
     * Does nothing if the loop is not paused.
     */
    public synchronized void resume() {
        paused = false;
        if (timing != null) {
            timing.resume();
        }
    }

    @Override
    public void run() {
        final double nanosPerTick = 1_000_000_000.0 / TICKS_PER_SECOND;
        double pendingTicks = 0;
        long last = System.nanoTime();
        long generation = scheduleGeneration;

        while (running) {
            long now = System.nanoTime();
            if (paused || generation != scheduleGeneration) {
                // Forget the paused time, so resuming does not run a burst of catch-up ticks.
                pendingTicks = 0;
                generation = scheduleGeneration;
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
    synchronized void tick() {
        if (paused) {
            return;
        }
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
        // 3. time: count the tick as active play, or stop the clock if the player has fallen
        if (timing != null) {
            timing.tick();
        }
        // 4. end of run: once the player has fallen, fix the run's results and show them
        if (endRunController != null) {
            endRunController.tick();
        }
        // 5. render: Swing calls GamePanel.paintComponent on its own thread
        screen.repaint();
    }
}
