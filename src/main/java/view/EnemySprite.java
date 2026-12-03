package view;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Draws one kind of mob from its idle, walk, death and (optionally) attack and hurt sprite
 * sheets, fitted to its hitbox.
 *
 * <p><b>Animation:</b> a defeated mob plays the death animation once, from the tick it was
 * defeated, and holds its last frame. A mob in the middle of a timed attack plays the attack
 * animation from the start of the attack. A mob that was just hurt (but survived) plays its hurt
 * animation once, which flashes red, then goes back to walking or idling; an attack in progress
 * is shown instead, so its wind-up stays readable. Otherwise the walk animation plays while it
 * moves and the idle animation while it stands. Frames advance every {@code ticksPerFrame}
 * simulation ticks; timing comes from the snapshot, so repainting more or less often never
 * changes the animation speed or the game.
 *
 * <p><b>Fitting:</b> the character only fills a small part of each square frame. The visible
 * area shared by the idle and walk frames is scaled so its width equals the hitbox width,
 * centred horizontally and resting on the hitbox's bottom edge. The attack and death frames use
 * the same placement, so the mob does not jump when it swings or dies (a swing may reach outside
 * the hitbox, as the weapon should). The hitbox itself is decided by the game settings, never by
 * the image. Nearest-neighbour scaling keeps the pixel art sharp.
 *
 * <p><b>Facing:</b> the art faces right; it is mirrored when the mob faces left.
 */
public class EnemySprite {
    private static final int FRAME_SIZE = 100;

    private final SpriteSheet idle;
    private final SpriteSheet walk;
    private final SpriteSheet attack;
    private final SpriteSheet hurt;
    private final SpriteSheet death;
    private final int ticksPerFrame;
    private final Rectangle visibleBounds;

    /**
     * Loads a mob without an attack animation (it attacks by touching).
     *
     * @param idleSheet     classpath path of the idle sheet
     * @param walkSheet     classpath path of the walk sheet
     * @param deathSheet    classpath path of the death sheet
     * @param ticksPerFrame simulation ticks each frame stays on screen; positive
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    public EnemySprite(String idleSheet, String walkSheet, String deathSheet, int ticksPerFrame) {
        this(idleSheet, walkSheet, null, deathSheet, ticksPerFrame);
    }

    /**
     * Loads a mob with an attack animation.
     *
     * @param idleSheet     classpath path of the idle sheet
     * @param walkSheet     classpath path of the walk sheet
     * @param attackSheet   classpath path of the attack sheet, or null for none
     * @param deathSheet    classpath path of the death sheet
     * @param ticksPerFrame simulation ticks each frame stays on screen; positive
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    public EnemySprite(String idleSheet, String walkSheet, String attackSheet, String deathSheet,
                       int ticksPerFrame) {
        this(idleSheet, walkSheet, attackSheet, null, deathSheet, ticksPerFrame);
    }

    /**
     * Loads a mob with an attack animation and a hurt animation.
     *
     * @param idleSheet     classpath path of the idle sheet
     * @param walkSheet     classpath path of the walk sheet
     * @param attackSheet   classpath path of the attack sheet, or null for none
     * @param hurtSheet     classpath path of the hurt sheet, or null for no flinch
     * @param deathSheet    classpath path of the death sheet
     * @param ticksPerFrame simulation ticks each frame stays on screen; positive
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    public EnemySprite(String idleSheet, String walkSheet, String attackSheet, String hurtSheet,
                       String deathSheet, int ticksPerFrame) {
        if (hurtSheet == null) {
            this.hurt = null;
        } else {
            this.hurt = new SpriteSheet(hurtSheet, FRAME_SIZE, FRAME_SIZE);
        }
        this.idle = new SpriteSheet(idleSheet, FRAME_SIZE, FRAME_SIZE);
        this.walk = new SpriteSheet(walkSheet, FRAME_SIZE, FRAME_SIZE);
        this.death = new SpriteSheet(deathSheet, FRAME_SIZE, FRAME_SIZE);
        if (attackSheet == null) {
            this.attack = null;
        } else {
            this.attack = new SpriteSheet(attackSheet, FRAME_SIZE, FRAME_SIZE);
        }
        this.ticksPerFrame = ticksPerFrame;
        // Use the union of both animations so the mob doesn't jump when switching.
        this.visibleBounds = idle.getVisibleBounds().union(walk.getVisibleBounds());
    }

    /**
     * Returns how long the death animation lasts, so the game can keep a defeated mob around
     * exactly long enough to play it once.
     *
     * @return the death animation's length, in simulation ticks
     */
    public int getDeathAnimationTicks() {
        return death.getFrameCount() * ticksPerFrame;
    }

    /**
     * Returns how long the attack animation lasts, so the game can time a swing to it.
     *
     * @return the attack animation's length in simulation ticks, or 0 without one
     */
    public int getAttackAnimationTicks() {
        if (attack == null) {
            return 0;
        }
        return attack.getFrameCount() * ticksPerFrame;
    }

    /**
     * Draws one mob.
     *
     * @param graphics      where to draw
     * @param enemy         the mob's display values
     * @param animationTick the snapshot's tick count, used to choose the frame
     */
    public void draw(Graphics2D graphics, EnemyDisplayData enemy, long animationTick) {
        BufferedImage frame = chooseFrame(enemy, animationTick);

        // Scale so the visible character is exactly as wide as the hitbox.
        double scale = (double) enemy.getWidth() / visibleBounds.width;
        int drawnWidth = (int) Math.round(FRAME_SIZE * scale);
        int drawnHeight = (int) Math.round(FRAME_SIZE * scale);

        // Where the visible character's centre and bottom sit inside the (possibly mirrored)
        // frame.
        double visibleCenterX = visibleBounds.x + visibleBounds.width / 2.0;
        if (enemy.isFacingLeft()) {
            visibleCenterX = FRAME_SIZE - visibleCenterX;
        }
        double visibleBottom = visibleBounds.y + visibleBounds.height;

        // Line those points up with the hitbox's centre and bottom edge.
        double hitboxCenterX = enemy.getX() + enemy.getWidth() / 2.0;
        double hitboxBottom = enemy.getY() + enemy.getHeight();
        int left = (int) Math.round(hitboxCenterX - visibleCenterX * scale);
        int top = (int) Math.round(hitboxBottom - visibleBottom * scale);

        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (enemy.isFacingLeft()) {
            // Swapping the destination's left and right edges mirrors the image.
            graphics.drawImage(frame, left + drawnWidth, top, left, top + drawnHeight,
                    0, 0, FRAME_SIZE, FRAME_SIZE, null);
        } else {
            graphics.drawImage(frame, left, top, left + drawnWidth, top + drawnHeight,
                    0, 0, FRAME_SIZE, FRAME_SIZE, null);
        }
    }

    /**
     * Returns how long the hurt animation lasts, the time a hurt mob is shown flinching.
     *
     * @return the hurt animation's length in simulation ticks, or 0 without one
     */
    public int getHurtAnimationTicks() {
        if (hurt == null) {
            return 0;
        }
        return hurt.getFrameCount() * ticksPerFrame;
    }

    /** Picks the death, attack, hurt, walk or idle frame, in that order of priority. */
    private BufferedImage chooseFrame(EnemyDisplayData enemy, long animationTick) {
        if (enemy.isDefeated()) {
            // Play once and hold the last frame instead of looping.
            return playOnce(death, enemy.getTicksSinceDefeat());
        }
        if (enemy.isAttacking() && attack != null) {
            return playOnce(attack, enemy.getTicksIntoAttack());
        }
        if (isFlinching(enemy)) {
            return playOnce(hurt, enemy.getTicksSinceHurt());
        }
        if (enemy.isMoving()) {
            return walk.getFrame(animationTick / ticksPerFrame);
        }
        return idle.getFrame(animationTick / ticksPerFrame);
    }

    /** A hurt mob flinches once, for the length of its hurt animation. */
    private boolean isFlinching(EnemyDisplayData enemy) {
        return hurt != null && enemy.hasBeenHurt()
                && enemy.getTicksSinceHurt() < getHurtAnimationTicks();
    }

    /** The frame for a one-shot animation, holding the last frame once it has played. */
    private BufferedImage playOnce(SpriteSheet sheet, int ticksSinceStart) {
        int frame = Math.min(ticksSinceStart / ticksPerFrame, sheet.getFrameCount() - 1);
        return sheet.getFrame(frame);
    }
}
