package view;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws one kind of mob from its idle, walk, death and (optionally) attack and hurt sprite
 * sheets, fitted to its hitbox.
 *
 * <p><b>Animation:</b> a defeated mob plays the death animation once, from the tick it was
 * defeated, and holds its last frame. A mob in the middle of a timed attack plays that attack's
 * animation from the start of the attack: a mob with several attacks has one sheet per attack
 * name, and an attack without its own sheet uses the mob's single attack sheet. A mob that was
 * just hurt (but survived) plays its hurt animation once, which flashes red, then goes back to
 * walking or idling; an attack in progress is shown instead, so its wind-up stays readable.
 * Otherwise the walk animation plays while it moves and the idle animation while it stands.
 * An enraged mob is drawn tinted red. Frames advance every {@code ticksPerFrame} simulation
 * ticks; timing comes from the snapshot, so repainting more or less often never changes the
 * animation speed or the game.
 *
 * <p><b>Fitting:</b> the character only fills a small part of each square frame. The visible
 * area shared by the idle and walk frames is scaled so its width equals the hitbox width times
 * the sprite's draw scale (1 unless set larger, to make a boss look bigger than the body it
 * needs to fit through corridors), centred horizontally and resting on the hitbox's bottom
 * edge. The attack and death frames use
 * the same placement, so the mob does not jump when it swings or dies (a swing may reach outside
 * the hitbox, as the weapon should). The hitbox itself is decided by the game settings, never by
 * the image. Nearest-neighbour scaling keeps the pixel art sharp.
 *
 * <p><b>Facing:</b> the art faces right; it is mirrored when the mob faces left.
 *
 * <p><b>Jumping:</b> a mob with lift (mid-leap) is drawn that many pixels above its hitbox, over
 * an oval shadow on the ground that shrinks as it rises.
 */
public class EnemySprite {
    private static final int FRAME_SIZE = 100;
    // A jumping mob's shadow: an oval most of its width wide, shrinking as it rises.
    private static final double SHADOW_WIDTH_SHARE = 0.8;
    private static final int SHADOW_HEIGHT = 12;
    private static final double SHADOW_FADE_HEIGHT = 120;
    private static final double SHADOW_MIN_SHARE = 0.5;
    private static final Color SHADOW_COLOR = new Color(0, 0, 0, 90);

    private final SpriteSheet idle;
    private final SpriteSheet walk;
    /** Tint mixed into an enraged mob's frames: how much red replaces the original colour. */
    private static final double RAGE_TINT_SHARE = 0.45;
    private static final int RAGE_RED = 230;
    private static final int RAGE_GREEN = 40;
    private static final int RAGE_BLUE = 30;

    private final SpriteSheet attack;
    private final Map<String, SpriteSheet> namedAttacks = new HashMap<>();
    private final SpriteSheet hurt;
    private final SpriteSheet death;
    /** Red-tinted copies of frames already drawn for an enraged mob, by original frame. */
    private final Map<BufferedImage, BufferedImage> ragedFrames = new HashMap<>();
    private final int ticksPerFrame;
    private final Rectangle visibleBounds;
    /** How many times the hitbox width the visible character is drawn; at least 1. */
    private final double drawScale;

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
        this(idleSheet, walkSheet, attackSheet, Map.of(), null, deathSheet, ticksPerFrame);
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
        this(idleSheet, walkSheet, attackSheet, Map.of(), hurtSheet, deathSheet, ticksPerFrame);
    }

    /**
     * Loads a mob with any of: a single attack animation, one animation per named attack, and a
     * hurt animation.
     *
     * @param idleSheet     classpath path of the idle sheet
     * @param walkSheet     classpath path of the walk sheet
     * @param attackSheet   classpath path of the sheet for attacks without their own, or null
     * @param attackSheets  classpath path of each named attack's sheet, by attack name; may be
     *                      empty
     * @param hurtSheet     classpath path of the hurt sheet, or null for no flinch
     * @param deathSheet    classpath path of the death sheet
     * @param ticksPerFrame simulation ticks each frame stays on screen; positive
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    public EnemySprite(String idleSheet, String walkSheet, String attackSheet,
                       Map<String, String> attackSheets, String hurtSheet, String deathSheet,
                       int ticksPerFrame) {
        this(idleSheet, walkSheet, attackSheet, attackSheets, hurtSheet, deathSheet,
                ticksPerFrame, 1);
    }

    /**
     * Loads a mob as {@link #EnemySprite(String, String, String, Map, String, String, int)}
     * does, drawn larger than its hitbox: the visible character is {@code drawScale} times the
     * hitbox width, still centred on it and standing on its bottom edge. Only the picture
     * grows; the hitbox, and so collisions and hits, stay as the game sets them.
     *
     * @param idleSheet     classpath path of the idle sheet
     * @param walkSheet     classpath path of the walk sheet
     * @param attackSheet   classpath path of the sheet for attacks without their own, or null
     * @param attackSheets  classpath path of each named attack's sheet, by attack name; may be
     *                      empty
     * @param hurtSheet     classpath path of the hurt sheet, or null for no flinch
     * @param deathSheet    classpath path of the death sheet
     * @param ticksPerFrame simulation ticks each frame stays on screen; positive
     * @param drawScale     how many times the hitbox width to draw the character; finite and
     *                      at least 1
     * @throws IllegalArgumentException if the draw scale is below 1 or not finite
     * @throws IllegalStateException    if a sheet is missing or has an unexpected layout
     */
    public EnemySprite(String idleSheet, String walkSheet, String attackSheet,
                       Map<String, String> attackSheets, String hurtSheet, String deathSheet,
                       int ticksPerFrame, double drawScale) {
        if (!Double.isFinite(drawScale) || drawScale < 1) {
            throw new IllegalArgumentException("Draw scale must be finite and at least 1, got "
                    + drawScale);
        }
        this.drawScale = drawScale;
        for (Map.Entry<String, String> named : attackSheets.entrySet()) {
            namedAttacks.put(named.getKey(),
                    new SpriteSheet(named.getValue(), FRAME_SIZE, FRAME_SIZE));
        }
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
     * Returns how long a named attack's animation lasts, so the game can time that move to it.
     *
     * @param attackName the attack's name
     * @return the length in simulation ticks of the attack's own sheet, or of the single attack
     *     sheet if it has none; 0 if neither exists
     */
    public int getAttackAnimationTicks(String attackName) {
        SpriteSheet sheet = attackSheetFor(attackName);
        if (sheet == null) {
            return 0;
        }
        return sheet.getFrameCount() * ticksPerFrame;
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
        if (enemy.isEnraged()) {
            frame = ragedFrames.computeIfAbsent(frame, original -> tintRed(original));
        }

        // Scale so the visible character is as wide as the hitbox times the draw scale.
        double scale = enemy.getWidth() * drawScale / visibleBounds.width;
        final int drawnWidth = (int) Math.round(FRAME_SIZE * scale);
        final int drawnHeight = (int) Math.round(FRAME_SIZE * scale);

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
        // Mid-jump, the character is drawn its lift above the ground, over its shadow.
        int top = (int) Math.round(hitboxBottom - visibleBottom * scale) - enemy.getLift();
        if (enemy.getLift() > 0) {
            drawShadow(graphics, enemy);
        }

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

    /** Draws a soft oval on the ground under a jumping enemy, smaller the higher it is. */
    private static void drawShadow(Graphics2D graphics, EnemyDisplayData enemy) {
        double shrink = Math.max(SHADOW_MIN_SHARE, 1 - enemy.getLift() / SHADOW_FADE_HEIGHT);
        int width = (int) Math.round(enemy.getWidth() * SHADOW_WIDTH_SHARE * shrink);
        int height = (int) Math.round(SHADOW_HEIGHT * shrink);
        int centerX = enemy.getX() + enemy.getWidth() / 2;
        int bottom = enemy.getY() + enemy.getHeight();
        graphics.setColor(SHADOW_COLOR);
        graphics.fillOval(centerX - width / 2, bottom - height, width, height);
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
        SpriteSheet attackSheet = attackSheetFor(enemy.getAttackId());
        if (enemy.isAttacking() && attackSheet != null) {
            return playOnce(attackSheet, enemy.getTicksIntoAttack());
        }
        if (isFlinching(enemy)) {
            return playOnce(hurt, enemy.getTicksSinceHurt());
        }
        if (enemy.isMoving()) {
            return walk.getFrame(animationTick / ticksPerFrame);
        }
        return idle.getFrame(animationTick / ticksPerFrame);
    }

    /** The named attack's own sheet if it has one, otherwise the single attack sheet. */
    private SpriteSheet attackSheetFor(String attackId) {
        return namedAttacks.getOrDefault(attackId, attack);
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

    /**
     * A copy of the frame with every visible pixel mixed toward red; clear pixels stay clear.
     *
     * @param original the frame to tint; it is left unchanged
     * @return a new, tinted copy of the frame
     */
    static BufferedImage tintRed(BufferedImage original) {
        BufferedImage tinted = new BufferedImage(original.getWidth(), original.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                int argb = original.getRGB(x, y);
                int alpha = argb >>> 24;
                int red = mix((argb >> 16) & 0xFF, RAGE_RED);
                int green = mix((argb >> 8) & 0xFF, RAGE_GREEN);
                int blue = mix(argb & 0xFF, RAGE_BLUE);
                tinted.setRGB(x, y, (alpha << 24) | (red << 16) | (green << 8) | blue);
            }
        }
        return tinted;
    }

    private static int mix(int channel, int tint) {
        return (int) Math.round(channel * (1 - RAGE_TINT_SHARE) + tint * RAGE_TINT_SHARE);
    }
}
