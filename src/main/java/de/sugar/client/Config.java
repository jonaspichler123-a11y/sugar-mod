package de.sugar.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Einstellungen und Daten in config/sugarmenu.json. */
public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sugarmenu.json");

    public boolean totemCounter = true;
    public boolean armorWarning = true;
    public boolean coords = false;
    public boolean fpsPing = false;
    public boolean todoHud = false;
    public boolean adBlocker = false;

    /** Tag, an dem Mitglieder in der Tab-Liste erkannt werden. */
    public String clanTag = "SUGAR";
    /** Befehl fuer den Clan-Chat, ohne Schraegstrich. */
    public String clanCommand = "cc";
    /** Gruppe 1 = Name, Gruppe 2 = Text. */
    public String clanRegex = "^\\[?(?:Clan|CLAN)\\]?\\s*\\|?\\s*(.+?)\\s*(?::|\u00bb|>>)\\s*(.*)$";

    /** Von Hand eingetragene Mitglieder. */
    public Set<String> members = new LinkedHashSet<>();
    /** Automatisch am Tag erkannte Mitglieder. */
    public Set<String> found = new LinkedHashSet<>();
    /** Entfernte Namen, die nicht erneut erkannt werden sollen. */
    public Set<String> hidden = new LinkedHashSet<>();

    public List<String> adWords = new ArrayList<>(List.of("discord.gg/", "discord.com/invite"));
    public List<String> todos = new ArrayList<>();
    public List<Waypoint> waypoints = new ArrayList<>();
    public Map<String, int[]> hud = new LinkedHashMap<>();

    public static class Waypoint {
        public String name;
        public String world;
        public int x;
        public int y;
        public int z;
    }

    public static Config load() {
        if (Files.exists(FILE)) {
            try {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            } catch (Exception e) {
                SugarClient.LOG.error("sugarmenu.json ist nicht lesbar, Standardwerte werden benutzt", e);
            }
        }
        return new Config();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (Exception e) {
            SugarClient.LOG.error("sugarmenu.json konnte nicht gespeichert werden", e);
        }
    }
}
