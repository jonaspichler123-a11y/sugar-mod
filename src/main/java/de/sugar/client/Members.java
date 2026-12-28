package de.sugar.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** Clan-Mitglieder: von Hand eingetragen oder am Tag in der Tab-Liste erkannt. */
public final class Members {
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢѕ";
    private static final String BIG = "ABCDEFGHIJKLMNOPQRSTUVWYZS";
    private static final Pattern NAME = Pattern.compile("[.*]?\\w{2,16}");

    private Members() {
    }

    private static Collection<PlayerListEntry> tabList() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getNetworkHandler() == null ? List.of() : mc.getNetworkHandler().getPlayerList();
    }

    private static String normalize(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            int i = SMALL.indexOf(c);
            out.append(i >= 0 ? BIG.charAt(i) : c);
        }
        return out.toString().toUpperCase(Locale.ROOT);
    }

    private static boolean contains(Collection<String> names, String name) {
        for (String n : names) if (n.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static void scan() {
        Config cfg = SugarClient.config;
        String tag = normalize(cfg.clanTag.trim());
        if (tag.isEmpty()) return;
        Pattern pattern = Pattern.compile("(?<![A-Z0-9])" + Pattern.quote(tag) + "(?![A-Z0-9])");
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean changed = false;
        for (PlayerListEntry entry : tabList()) {
            String name = entry.getProfile().name();
            if (!NAME.matcher(name).matches()) continue;
            // Der Spielername selbst zaehlt nicht als Tag.
            String shown = mc.inGameHud.getPlayerListHud().getPlayerName(entry).getString().replace(name, " ");
            if (pattern.matcher(normalize(shown)).find()
                    && !contains(cfg.hidden, name) && !contains(cfg.found, name)) {
                cfg.found.add(name);
                changed = true;
            }
        }
        if (changed) cfg.save();
    }

    public static Map<String, PlayerListEntry> online() {
        Map<String, PlayerListEntry> map = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (PlayerListEntry entry : tabList()) map.put(entry.getProfile().name(), entry);
        return map;
    }

    /** Alle Namen, wer online ist zuerst. */
    public static List<String> sorted(Map<String, PlayerListEntry> online) {
        Set<String> all = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        all.addAll(SugarClient.config.members);
        all.addAll(SugarClient.config.found);
        List<String> out = new ArrayList<>();
        for (String n : all) if (online.containsKey(n)) out.add(n);
        for (String n : all) if (!online.containsKey(n)) out.add(n);
        return out;
    }

    public static boolean add(String name) {
        Config cfg = SugarClient.config;
        if (!NAME.matcher(name).matches()) return false;
        cfg.hidden.removeIf(n -> n.equalsIgnoreCase(name));
        if (!contains(cfg.members, name) && !contains(cfg.found, name)) cfg.members.add(name);
        cfg.save();
        return true;
    }

    public static void remove(String name) {
        Config cfg = SugarClient.config;
        cfg.members.removeIf(n -> n.equalsIgnoreCase(name));
        cfg.found.removeIf(n -> n.equalsIgnoreCase(name));
        cfg.hidden.add(name);
        cfg.save();
    }
}
