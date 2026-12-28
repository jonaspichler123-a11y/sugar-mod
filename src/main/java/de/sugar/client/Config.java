package de.sugar.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Einstellungen und Chatverlauf, gespeichert in config/sugarclient.json. */
public class Config {
    public boolean totemCounter = true, armorWarning = true, coords = true, fps = true, crosshair = false;
    public int totemColor = 0, swordColor = 0;
    public float totemScale = 1.0f;
    public boolean lowFire = false;

    // Gruppe 1 = Absender, Gruppe 2 = Empfaenger, Gruppe 3 = Text
    public String privateRegex = "^\\[Nachricht\\]\\s*(\\S+)\\s*->\\s*(\\S+?):\\s*(.*)$";
    // Gruppe 1 = Name, Gruppe 2 = Text. Noch geraten, bis ein echtes Beispiel vorliegt.
    public String clanRegex = "^\\[?(?:Clan|CLAN)\\]?\\s*\\|?\\s*(.+?)\\s*(?::|\u00bb|>>)\\s*(.*)$";
    public String clanCommand = "cc";

    public LinkedHashMap<String, List<String>> chats = new LinkedHashMap<>();
    public List<String> clanChat = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("sugarclient.json");
    }

    public static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            SugarClient.LOG.warn("Konfiguration nicht lesbar", e);
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            SugarClient.LOG.warn("Konfiguration nicht speicherbar", e);
        }
    }
}
