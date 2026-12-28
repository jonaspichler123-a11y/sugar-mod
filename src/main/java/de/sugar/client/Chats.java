package de.sugar.client;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest Privat- und Clan-Nachrichten aus dem Chat und sendet Antworten. */
public final class Chats {
    private static final int LIMIT = 200;

    public static void receive(String raw) {
        Config c = SugarClient.config;
        String line = raw.replaceAll("\u00a7.", "").trim();
        try {
            Matcher m = Pattern.compile(c.privateRegex).matcher(line);
            if (m.matches()) {
                boolean own = m.group(1).equalsIgnoreCase("Du");
                String partner = own ? m.group(2) : m.group(1);
                add(c.chats.computeIfAbsent(partner, k -> new ArrayList<>()),
                        (own ? "Du" : partner) + ": " + m.group(3));
                return;
            }
            m = Pattern.compile(c.clanRegex).matcher(line);
            if (m.matches()) add(c.clanChat, m.group(1) + ": " + m.group(2));
        } catch (RuntimeException e) {
            SugarClient.LOG.warn("Chat-Muster fehlerhaft", e);
        }
    }

    private static void add(List<String> list, String entry) {
        list.add(entry);
        while (list.size() > LIMIT) list.remove(0);
        SugarClient.config.save();
    }

    public static void command(String command) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.sendCommand(command);
    }
}
