package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that the tutorial shows every castable spell and keeps animating. */
class TutorialSceneTest {
    private static final int LATER = 30;

    private final TutorialScene scene = new TutorialScene();

    @Test
    void showsEverySpellThePlayerCanCast() {
        List<String> names = new ArrayList<>();
        for (SpellCard card : scene.spells()) {
            names.add(card.name());
        }

        assertEquals(List.of("Fireball", "Crystal Burst", "Chain Lightning", "Meteor Shower"),
                names);
    }

    @Test
    void theSceneMovesFromOneMomentToTheNext() {
        BufferedImage start = draw(0);
        BufferedImage later = draw(LATER);

        boolean moved = false;
        for (int y = 0; y < TutorialScene.HEIGHT && !moved; y++) {
            for (int x = 0; x < TutorialScene.WIDTH && !moved; x++) {
                moved = start.getRGB(x, y) != later.getRGB(x, y);
            }
        }
        assertTrue(moved);
    }

    private BufferedImage draw(int tick) {
        BufferedImage image = new BufferedImage(TutorialScene.WIDTH, TutorialScene.HEIGHT,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            scene.draw(graphics, TutorialPanel.TITLE, tick);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
