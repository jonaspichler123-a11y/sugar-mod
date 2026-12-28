package de.sugar.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Sammelt Clan-Nachrichten und filtert auf Wunsch Werbung. */
public final class ClanChat {
    public record Line(String name, String text) {
    }

    public static final List<Line> LINES = new ArrayList<>();
    private static String source;
    private static Pattern pattern;

    private ClanChat() {
    }

    /** @return false, wenn die Zeile nicht im Chat erscheinen soll */
    public static boolean accept(String message) {
        Config cfg = SugarClient.config;
        if (!cfg.clanRegex.equals(source)) {
            source = cfg.clanRegex;
            try {
                pattern = Pattern.compile(source);
            } catch (PatternSyntaxException e) {
                pattern = null;
                SugarClient.LOG.error("clanRegex ist ungueltig", e);
            }
        }
        if (pattern != null) {
            Matcher m = pattern.matcher(message);
            if (m.matches() && m.groupCount() >= 2) {
                LINES.add(new Line(m.group(1), m.group(2)));
                if (LINES.size() > 200) LINES.remove(0);
                return true;
            }
        }
        if (cfg.adBlocker) {
            String lower = message.toLowerCase(Locale.ROOT);
            for (String word : cfg.adWords) {
                if (!word.isBlank() && lower.contains(word.toLowerCase(Locale.ROOT))) return false;
            }
        }
        return true;
    }
}
