package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks how a spell card times its demo and where it puts the demo's stage. */
class SpellCardTest {
    private static final int DELAY = 30;
    private static final int CARD_LEFT = 10;
    private static final int CARD_TOP = 20;

    private final List<Integer> ticks = new ArrayList<>();
    private final List<DemoStage> stages = new ArrayList<>();
    private final SpellCard card = new SpellCard("Fireball", "Circle", SpellGlyph.circle(),
            new SpellDemo() {
                @Override
                public CastingWizard.Motion motion() {
                    return CastingWizard.Motion.THRUST;
                }

                @Override
                public void draw(Graphics2D graphics, DemoStage stage, int tick) {
                    ticks.add(tick);
                    stages.add(stage);
                }
            }, new CastingWizard(), DELAY);

    @Test
    void theDemoWaitsForItsDelayThenLoops() {
        draw(0);
        draw(DELAY);
        draw(DELAY + SpellCard.LOOP_TICKS + 1);

        assertEquals(List.of(SpellCard.LOOP_TICKS - DELAY, 0, 1), ticks);
    }

    @Test
    void theStageSitsRightOfTheNameAndShapeInsideTheCard() {
        draw(0);

        DemoStage stage = stages.get(0);
        assertTrue(stage.across(0) > CARD_LEFT + SpellCard.WIDTH / 3.0);
        assertTrue(stage.across(1) < CARD_LEFT + SpellCard.WIDTH);
        assertTrue(stage.groundY() > CARD_TOP + SpellCard.HEIGHT / 2);
        assertTrue(stage.groundY() < CARD_TOP + SpellCard.HEIGHT);
        assertTrue(stage.staffTip().getX() > stage.across(0));
        assertTrue(stage.staffTip().getY() < stage.groundY());
    }

    private void draw(int tick) {
        BufferedImage image = new BufferedImage(CARD_LEFT * 2 + SpellCard.WIDTH,
                CARD_TOP * 2 + SpellCard.HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            card.draw(graphics, CARD_LEFT, CARD_TOP, tick);
        } finally {
            graphics.dispose();
        }
    }
}
