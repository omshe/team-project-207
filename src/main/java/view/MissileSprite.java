package view;

import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import java.awt.Graphics2D;

/** Draws one kind of mob missile, such as an arrow or a shockwave. */
public interface MissileSprite {
    /**
     * Draws one missile at its position. It must leave the graphics' transform as it found it.
     *
     * @param graphics where to draw, in world coordinates
     * @param missile  the missile's centre, heading and time in flight
     */
    void draw(Graphics2D graphics, EnemyProjectileDisplayData missile);
}
