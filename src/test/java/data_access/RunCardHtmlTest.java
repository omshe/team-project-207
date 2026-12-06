package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.RunSummary;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** Checks the HTML page sent to the rendering service for a run card. */
class RunCardHtmlTest {

    @Test
    void showsEveryResultAndEmbedsTheBackground() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, 1, 2, 3};

        String html = RunCardHtml.build(new RunSummary(27, 5, Duration.ofSeconds(222)), jpeg);

        assertTrue(html.contains("data:image/jpeg;base64,"
                + Base64.getEncoder().encodeToString(jpeg) + "\""));
        assertTrue(html.contains("<h1>Score 770</h1>"));
        assertTrue(html.contains("<b>27</b> enemies defeated"));
        assertTrue(html.contains("<b>5</b> waves cleared"));
        assertTrue(html.contains("Survived <b>3m 42s</b>"));
        assertTrue(html.contains("width: 1200px; height: 630px"));
    }

    @Test
    void usesSingularWordsForOne() {
        String html = RunCardHtml.build(new RunSummary(1, 1, Duration.ofSeconds(9)),
                new byte[] {1});

        assertTrue(html.contains("<b>1</b> enemy defeated"));
        assertTrue(html.contains("<b>1</b> wave cleared"));
        assertTrue(html.contains("Survived <b>9s</b>"));
    }

    @Test
    void groupsLargeNumbers() {
        String html = RunCardHtml.build(new RunSummary(1234, 10, Duration.ofSeconds(3600)),
                new byte[] {1});

        assertTrue(html.contains("<h1>Score 13,340</h1>"));
        assertTrue(html.contains("<b>1,234</b> enemies defeated"));
        assertTrue(html.contains("Survived <b>60m 00s</b>"));
    }

    @Test
    void escapesTextThatWouldBreakThePage() {
        assertEquals("Tom &amp; Jerry &lt;b&gt; &quot;hi&quot; it&#39;s",
                RunCardHtml.escape("Tom & Jerry <b> \"hi\" it's"));
        assertEquals("plain ✨ text", RunCardHtml.escape("plain ✨ text"));
    }
}
