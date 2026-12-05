package view;

import interface_adapter.camera.CameraViewport;
import interface_adapter.cast_spell.CastSpellState;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.beans.PropertyChangeListener;
import javax.swing.JPanel;

/**
 * Draws terrain, enemies, the wizard (with its heal effect), projectiles and map errors from
 * display state.
 */
public class GamePanel extends JPanel {
    private final GameViewModel viewModel;
    private final PlayerSprite playerSprite;
    private final MapLayer mapLayer;
    private final EnemyWaveLayer enemyWaveLayer;
    private final ProjectileLayer projectileLayer;
    private final PlayerHealthHud healthHud;
    private final HealEffectSprite healEffect;
    private DrawingLayer drawingLayer;
    private SpellPathLayer spellPathLayer;
    private MeteorShowerLayer meteorShowerLayer;
    private ShieldLayer shieldLayer;
    private boolean followPlayer;
    private CameraViewport displayedViewport;
    private final PropertyChangeListener mapListener = event -> repaint();

    /**
     * Creates a panel with the terrain, player, enemy and spell visuals and the health HUD.
     *
     * @param viewModel non-null player display state
     * @param playerSprite non-null player animation renderer
     * @param mapLayer non-null terrain layer, drawn behind game objects
     * @param enemyWaveLayer non-null enemy and wave-heading layer
     * @param projectileLayer non-null flight, impact and casting-feedback layer
     * @param healthHud non-null player health display, drawn above the game objects
     * @param healEffect non-null effect played on the player after a wave-clear heal
     * @param width preferred panel width in pixels
     * @param height preferred panel height in pixels
     */
    public GamePanel(GameViewModel viewModel, PlayerSprite playerSprite, MapLayer mapLayer,
                     EnemyWaveLayer enemyWaveLayer, ProjectileLayer projectileLayer,
                     PlayerHealthHud healthHud, HealEffectSprite healEffect, int width,
                     int height) {
        this.healthHud = healthHud;
        this.healEffect = healEffect;
        this.viewModel = viewModel;
        this.playerSprite = playerSprite;
        this.mapLayer = mapLayer;
        this.enemyWaveLayer = enemyWaveLayer;
        this.projectileLayer = projectileLayer;
        // Swing can coalesce these requests with the game loop's repaint requests.
        enemyWaveLayer.whenStateChanges(() -> repaint());
        projectileLayer.whenStateChanges(() -> repaint());
        setPreferredSize(new Dimension(width, height));
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
        setFocusable(true);
    }

    /**
     * Installs or removes the optional surface ink layer on Swing's event thread.
     *
     * @param layer drawing renderer, or null to remove it
     */
    public void setDrawingLayer(DrawingLayer layer) {
        drawingLayer = layer;
        repaint();
    }

    /**
     * Installs the optional spell path playback using the existing world transform.
     *
     * @param layer path renderer, or null to remove it
     */
    public void setSpellPathLayer(SpellPathLayer layer) {
        spellPathLayer = layer;
        repaint();
    }

    /**
     * Installs meteor-only playback alongside the existing projectile and path renderers.
     *
     * @param layer meteor renderer, or null to remove it
     */
    public void setMeteorShowerLayer(MeteorShowerLayer layer) {
        meteorShowerLayer = layer;
        repaint();
    }

    /**
     * Installs the player's shield: drawn on the wizard, with its recharge icon under the health
     * bar. Call on the Swing thread.
     *
     * @param layer shield renderer, or null to remove it
     */
    public void setShieldLayer(ShieldLayer layer) {
        shieldLayer = layer;
        repaint();
    }

    /** Centres subsequent frames on the player's displayed position. Call on the Swing thread. */
    public void followPlayer() {
        followPlayer = true;
        repaint();
    }

    /**
     * Supplies input with the viewport used for the last completed paint on the Swing thread.
     *
     * @return displayed viewport, or null before painting or while awaiting a resized frame
     */
    public CameraViewport getDisplayedViewport() {
        if (displayedViewport == null || displayedViewport.getWidth() != getWidth()
                || displayedViewport.getHeight() != getHeight()) {
            return null;
        }
        return displayedViewport;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        mapLayer.addPropertyChangeListener(mapListener);
    }

    @Override
    public void removeNotify() {
        displayedViewport = null;
        mapLayer.removePropertyChangeListener(mapListener);
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g;
        // Keep pixel art sharp when it is scaled up.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        GameState state = viewModel.getState();
        CameraViewport camera;
        if (followPlayer) {
            camera = new CameraViewport(state, getWidth(), getHeight());
        } else {
            camera = CameraViewport.fixed(getWidth(), getHeight());
        }
        Graphics2D world = (Graphics2D) g2.create();
        EnemyWaveState wave;
        CastSpellState spells;
        try {
            world.translate(-camera.getOriginX(), -camera.getOriginY());
            mapLayer.draw(world);
            wave = enemyWaveLayer.paintWorld(world);
            playerSprite.draw(world, state);
            healEffect.draw(world, state, wave);
            if (shieldLayer != null) {
                shieldLayer.paintWorld(world, state);
            }
            spells = projectileLayer.paintWorld(world);
            if (spellPathLayer != null) {
                spellPathLayer.paintWorld(world);
            }
            if (meteorShowerLayer != null) {
                meteorShowerLayer.paintWorld(world);
            }
        } finally {
            world.dispose();
        }
        enemyWaveLayer.paintHud(g2, wave);
        projectileLayer.paintHud(g2, getHeight(), spells);
        healthHud.draw(g2, state);
        if (shieldLayer != null) {
            shieldLayer.paintHud(g2);
        }
        if (drawingLayer != null) {
            drawingLayer.paint(g2, getHeight());
        }
        if (state.isPlayerDefeated()) {
            DefeatPlaceholder.draw(g2, getWidth(), getHeight());
        }
        mapLayer.drawError(g2, getWidth());
        displayedViewport = camera;
    }
}
