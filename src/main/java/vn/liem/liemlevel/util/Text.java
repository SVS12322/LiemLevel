package vn.liem.liemlevel.util;

import org.bukkit.ChatColor;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mau sac: ho tro ca '&a' va '&#RRGGBB'.
 * Hex duoc doi sang dinh dang legacy §x§R§R§G§G§B§B de Paper render dung.
 */
public final class Text {

    private static final Pattern HEX = Pattern.compile("&#([0-9A-Fa-f]{6})");
    private static final char SECTION = '\u00A7';

    private Text() {
    }

    public static String color(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String out = replaceHex(input);
        return ChatColor.translateAlternateColorCodes('&', out);
    }

    private static String replaceHex(String input) {
        Matcher matcher = HEX.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder legacy = new StringBuilder();
            legacy.append(SECTION).append('x');
            for (char c : hex.toCharArray()) {
                legacy.append(SECTION).append(c);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(legacy.toString()));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public static String color(String input, Map<String, String> placeholders) {
        String s = input == null ? "" : input;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            s = s.replace(entry.getKey(), entry.getValue());
        }
        return color(s);
    }

    public static List<String> color(List<String> input) {
        return input.stream().map(Text::color).toList();
    }
}
