package dev.prismstudio.prismjail.util;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Texts {
    private static final Pattern LEGACY_HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern TAG_HEX = Pattern.compile("<#([A-Fa-f0-9]{6})>");

    private Texts() {
    }

    public static String color(String input) {
        if (input == null) return "";
        String text = replaceHex(LEGACY_HEX.matcher(input));
        text = replaceHex(TAG_HEX.matcher(text));
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text);
    }

    public static List<String> color(List<String> lines) {
        if (lines == null) return Collections.emptyList();
        List<String> result = new ArrayList<String>();
        for (String line : lines) result.add(color(line));
        return result;
    }

    public static String apply(String input, Map<String, String> placeholders) {
        String out = input == null ? "" : input;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            out = out.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
        }
        return out;
    }

    public static List<String> apply(List<String> lines, Map<String, String> placeholders) {
        List<String> out = new ArrayList<String>();
        for (String line : lines) out.add(apply(line, placeholders));
        return out;
    }

    public static void send(CommandSender sender, String message) {
        sender.sendMessage(color(message));
    }

    public static void send(CommandSender sender, String message, Map<String, String> placeholders) {
        sender.sendMessage(color(apply(message, placeholders)));
    }

    private static String replaceHex(Matcher matcher) {
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, ChatColor.of("#" + matcher.group(1)).toString());
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
