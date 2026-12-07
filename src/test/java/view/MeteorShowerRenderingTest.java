package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.cast_spell.MeteorImpactDisplayData;
import interface_adapter.cast_spell.MeteorShowerDisplayData;
import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Inspects real fixed-origin sprites and meteor-only retained playback off screen. */
class MeteorShowerRenderingTest {
    private final MeteorShowerSprite sprite = new MeteorShowerSprite();

    @Test
    void retainedImpactStartsAtZeroAfterDelayAndIgnoresProjectileClock() {
        CastSpellViewModel model = new CastSpellViewModel();
        MeteorShowerLayer layer = new MeteorShowerLayer(model, sprite);
        model.updateMeteorShowers(100, List.of(),
                List.of(new MeteorImpactDisplayData(0, 100, 100)));
        model.updateMeteorShowers(300, List.of(), List.of());
        BufferedImage first = paint(layer);
        assertTrue(visible(first, 80, 80, 40, 40));
        model.updateProjectiles(9000, List.of(), List.of());
        assertTrue(Arrays.equals(pixels(first), pixels(paint(layer))));
        model.updateMeteorShowers(307, List.of(), List.of());
        BufferedImage second = paint(layer);
        assertFalse(Arrays.equals(pixels(first), pixels(second)));
        model.updateMeteorShowers(314, List.of(), List.of());
        paint(layer);
        model.updateMeteorShowers(322, List.of(), List.of());
        assertTrue(visible(paint(layer), 20, 20, 160, 160));
        model.updateMeteorShowers(329, List.of(), List.of());
        assertFalse(visible(paint(layer), 0, 0, 220, 220));
        assertTrue(model.drainMeteorImpacts().isEmpty());
    }

    @Test
    void consumingMeteorImpactsCannotDrainChainPathsOrProjectileImpacts() {
        CastSpellViewModel model = new CastSpellViewModel();
        model.presentCast("Chain", List.of(new SpellPathDisplayData("chain_lightning", List.of(
                new SpellPathDisplayData.Point(0, 0), new SpellPathDisplayData.Point(50, 50)))));
        model.updateProjectiles(1, List.of(), List.of(
                new interface_adapter.cast_spell.ProjectileImpactDisplayData(
                        "fireball", "fireball", 10, 10)));
        model.updateMeteorShowers(1, List.of(),
                List.of(new MeteorImpactDisplayData(0, 100, 100)));
        paint(new MeteorShowerLayer(model, sprite));
        assertEquals(1, model.drainPaths().size());
        assertEquals(1, model.drainImpacts().size());
    }

    @Test
    void descentMovesIndependentlyAndPreservesTheGraphicsTransform() {
        BufferedImage image = new BufferedImage(960, 640, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.translate(-30, -40);
            AffineTransform before = graphics.getTransform();
            sprite.drawShower(graphics, shower(20));
            assertEquals(before, graphics.getTransform());
            int[] first = pixels(image);
            image = new BufferedImage(960, 640, BufferedImage.TYPE_INT_ARGB);
            Graphics2D later = image.createGraphics();
            try {
                later.translate(-30, -40);
                sprite.drawShower(later, shower(40));
            } finally {
                later.dispose();
            }
            assertFalse(Arrays.equals(first, pixels(image)));
        } finally {
            graphics.dispose();
        }
    }

    @Test
    void stripsRetainTheirAlphaCellsAndAllFourImpactPoses() {
        SpriteSheet sheet = new SpriteSheet("/sprites/spells/meteor_shower/meteor-impact.png",
                128, 128);
        assertEquals(4, sheet.getFrameCount());
        assertEquals(128, sheet.getFrame(0).getWidth());
        assertEquals(0, sheet.getFrame(0).getRGB(0, 0) >>> 24);
        assertNotEquals(Arrays.hashCode(sheet.getFrame(0).getRGB(0, 0, 128, 128, null, 0, 128)),
                Arrays.hashCode(sheet.getFrame(2).getRGB(0, 0, 128, 128, null, 0, 128)));
        assertThrows(IllegalStateException.class, () -> new MeteorShowerSprite(
                new SpriteSheet("/sprites/spells/fireball/fireball.png", 100, 100), sheet));
        assertThrows(NullPointerException.class, () -> new MeteorShowerSprite(null, sheet));
    }

    @Test
    void impactsLeaveAnOutsideControlRegionClearAndDoNotChangeGraphics() {
        BufferedImage image = new BufferedImage(300, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            AffineTransform before = graphics.getTransform();
            sprite.drawImpact(graphics, new MeteorImpactDisplayData(0, 100, 100), 2, 1);
            assertEquals(before, graphics.getTransform());
            assertTrue(visible(image, 30, 30, 140, 140));
            assertFalse(visible(image, 220, 30, 50, 150));
            assertThrows(IndexOutOfBoundsException.class,
                    () -> sprite.drawImpact(graphics, new MeteorImpactDisplayData(0, 0, 0), 4, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> sprite.drawImpact(graphics, new MeteorImpactDisplayData(0, 0, 0), 0, -1));
        } finally {
            graphics.dispose();
        }
    }

    @Test
    void actualRendererInspectionCanBeExportedWithoutRunningTheGame() throws Exception {
        String destination = System.getProperty("spellbound.meteorInspection");
        if (destination == null) {
            return;
        }
        int[] ages = {0, 24, 60, 72, 104, 183, 288, 330};
        BufferedImage contact = new BufferedImage(960, 1440, BufferedImage.TYPE_INT_RGB);
        Graphics2D sheet = contact.createGraphics();
        try {
            for (int i = 0; i < ages.length; i++) {
                BufferedImage frame = inspection(ages[i]);
                sheet.drawImage(frame, (i % 2) * 480, (i / 2) * 360, 480, 360, null);
            }
        } finally {
            sheet.dispose();
        }
        Path output = Path.of(destination);
        Files.createDirectories(output.getParent());
        ImageIO.write(contact, "png", output.toFile());
    }

    private BufferedImage inspection(int age) {
        BufferedImage image = new BufferedImage(960, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.setColor(new Color(23, 18, 37));
            graphics.fillRect(0, 0, 960, 720);
            graphics.setColor(Color.WHITE);
            graphics.drawString("METEOR SHOWER / actual Java renderer / age " + age, 24, 32);
            graphics.translate(0, 80);
            graphics.setColor(new Color(75, 83, 74));
            graphics.fillRect(0, 0, 960, 640);
            graphics.setColor(new Color(48, 54, 49));
            for (int x = 0; x < 960; x += 32) {
                graphics.drawLine(x, 0, x, 640);
            }
            for (int y = 0; y < 640; y += 32) {
                graphics.drawLine(0, y, 960, y);
            }
            List<MeteorShowerDisplayData.Landing> landings =
                    entity.MeteorShowerSettings.referenceLandings().stream()
                            .map(p -> new MeteorShowerDisplayData.Landing(
                                    525 + p.getOffsetX(), 330 + p.getOffsetY(), p.getDueTick()))
                            .collect(java.util.stream.Collectors.toList());
            sprite.drawShower(graphics,
                    new MeteorShowerDisplayData(0, 525, 330, 240, age, landings));
            for (MeteorShowerDisplayData.Landing landing : landings) {
                int since = age - landing.getDueTick();
                if (since >= 0 && since < 29) {
                    int frame = Math.min(3, (int) (since / 7.2));
                    sprite.drawImpact(graphics, new MeteorImpactDisplayData(0,
                            landing.getX(), landing.getY()), frame,
                            Math.min(1, Math.max(0, (28.8 - since) / 8.4)));
                }
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static MeteorShowerDisplayData shower(int age) {
        return new MeteorShowerDisplayData(0, 525, 330, 240, age,
                List.of(new MeteorShowerDisplayData.Landing(455, 315, 60)));
    }

    private static BufferedImage paint(MeteorShowerLayer layer) {
        BufferedImage image = new BufferedImage(220, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            layer.paintWorld(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private static boolean visible(BufferedImage image, int x, int y, int width, int height) {
        for (int row = y; row < y + height; row++) {
            for (int col = x; col < x + width; col++) {
                if (image.getRGB(col, row) >>> 24 != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
