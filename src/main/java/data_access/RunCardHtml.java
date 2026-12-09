package data_access;

import entity.RunSummary;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;

/**
 * Builds the HTML page the rendering service turns into a run card: the dungeon picture edge to
 * edge, a dark gradient from the left so the text stays readable, and the run's results on the
 * left.
 */
final class RunCardHtml {
    /** Width of the card, in pixels. */
    static final int WIDTH = 1200;
    /** Height of the card, in pixels. */
    static final int HEIGHT = 630;

    private static final long SECONDS_PER_MINUTE = 60;
    private static final String TEMPLATE = "<!doctype html>\n"
            + "<html lang=\"en\">\n"
            + "<head>\n"
            + "<meta charset=\"utf-8\">\n"
            + "<style>\n"
            + "* { box-sizing: border-box }\n"
            + "body { margin: 0; color: #fff; font-family: Arial, Helvetica, sans-serif }\n"
            + "main { position: relative; display: flex; align-items: center;\n"
            + "  width: " + WIDTH + "px; height: " + HEIGHT + "px; overflow: hidden;\n"
            + "  background: #15101d }\n"
            + "img, .shade { position: absolute; inset: 0; width: 100%; height: 100% }\n"
            + "img { object-fit: cover; image-rendering: pixelated }\n"
            + ".shade { background: linear-gradient(90deg, rgba(12,8,20,.96),\n"
            + "  rgba(12,8,20,.78) 36%, rgba(12,8,20,.08) 76%, transparent) }\n"
            + "section { position: relative; padding-left: 72px }\n"
            + ".game { margin: 0 0 10px; font-size: 26px; font-weight: bold;\n"
            + "  letter-spacing: 6px; text-transform: uppercase; color: #f2c94c }\n"
            + "h1 { margin: 0 0 28px; font-size: 76px; letter-spacing: -2px }\n"
            + "p { margin: 0 0 12px; font-size: 32px; color: #f3eafc }\n"
            + "b { color: #fff }\n"
            + "</style>\n"
            + "</head>\n"
            + "<body>\n"
            + "<main>\n"
            + "<img alt=\"\" src=\"data:image/jpeg;base64,{{background}}\">\n"
            + "<div class=\"shade\"></div>\n"
            + "<section>\n"
            + "<div class=\"game\">SpellBound</div>\n"
            + "<h1>Score {{score}}</h1>\n"
            + "<p><b>{{enemies}}</b> {{enemyWord}} defeated</p>\n"
            + "<p><b>{{waves}}</b> {{waveWord}} cleared</p>\n"
            + "<p>Survived <b>{{time}}</b></p>\n"
            + "</section>\n"
            + "</main>\n"
            + "</body>\n"
            + "</html>\n";

    private RunCardHtml() {
    }

    /**
     * Builds the page for one run.
     *
     * @param summary        the run's results; must not be null
     * @param backgroundJpeg the dungeon picture, JPEG-encoded; must not be null
     * @return a complete HTML document; every piece of text in it is escaped
     */
    static String build(RunSummary summary, byte[] backgroundJpeg) {
        int enemies = summary.getEnemiesDefeated();
        int waves = summary.getWavesCleared();
        // Placeholders are replaced one by one, and the picture last, so no value can be
        // mistaken for a placeholder.
        return TEMPLATE
                .replace("{{score}}", escape(String.format(Locale.US, "%,d", summary.getScore())))
                .replace("{{enemies}}", escape(String.format(Locale.US, "%,d", enemies)))
                .replace("{{enemyWord}}", plural(enemies, "enemy", "enemies"))
                .replace("{{waves}}", escape(String.format(Locale.US, "%,d", waves)))
                .replace("{{waveWord}}", plural(waves, "wave", "waves"))
                .replace("{{time}}", escape(formatTime(summary.getTimeSurvived())))
                .replace("{{background}}", Base64.getEncoder().encodeToString(backgroundJpeg));
    }

    /**
     * Escapes text for use inside HTML elements and quoted attributes.
     *
     * @param text any text; must not be null
     * @return the text with {@code & < > " '} replaced by character references
     */
    static String escape(String text) {
        StringBuilder escaped = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    escaped.append("&amp;");
                    break;
                case '<':
                    escaped.append("&lt;");
                    break;
                case '>':
                    escaped.append("&gt;");
                    break;
                case '"':
                    escaped.append("&quot;");
                    break;
                case '\'':
                    escaped.append("&#39;");
                    break;
                default:
                    escaped.append(c);
            }
        }
        return escaped.toString();
    }

    /**
     * Formats a time as {@code "42s"} under a minute, otherwise for example {@code "3m 07s"}.
     *
     * @param time the run time to format
     * @return the time in whole minutes and seconds, rounded down
     */
    static String formatTime(Duration time) {
        long totalSeconds = time.getSeconds();
        long minutes = totalSeconds / SECONDS_PER_MINUTE;
        long seconds = totalSeconds % SECONDS_PER_MINUTE;
        if (minutes == 0) {
            return seconds + "s";
        }
        return String.format(Locale.US, "%dm %02ds", minutes, seconds);
    }

    private static String plural(int count, String one, String many) {
        if (count == 1) {
            return one;
        }
        return many;
    }
}
