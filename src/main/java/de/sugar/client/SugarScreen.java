package de.sugar.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Das SUGAR-Menue: Startseite mit Kacheln, dahinter die Unterseiten. */
public class SugarScreen extends Screen {
    /** on == null: Kachel oeffnet eine Seite, sonst ist sie ein Schalter. */
    private record Module(String key, String group, String title, String info, BooleanSupplier on, Runnable action) {
    }

    /** Module einer Gruppe, die noch hinter "N weitere" stecken. */
    private record Group(String name, Module[] all, int visible) {
    }

    private record Hit(int x, int y, int w, int h, Runnable action) {
    }

    private static final int HEADER = 28;
    private static final int FOOTER = 18;
    private static final int TILE_H = 32;
    private static final int TILE_W = 172;

    private final List<Module> modules = new ArrayList<>();
    private final List<Group> groups = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Boolean> open = new LinkedHashMap<>();
    private Page page = Page.START;
    private TextFieldWidget input;
    private TextFieldWidget tagInput;
    private TextFieldWidget commandInput;
    private String notice = "";
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int scroll;
    private int maxScroll;
    private String query = "";
    private int titleColor = Ui.TEXT;

    public SugarScreen() {
        super(Text.literal("Sugar Client"));
        Config c = SugarClient.config;
        add("members", "Clan", "Mitglieder", "Clan-Mitglieder", null, () -> go(Page.MEMBERS));
        add("chat", "Clan", "Clan-Chat", "Nachrichten vom Clan", null, () -> go(Page.CHAT));
        add("waypoints", "Clan", "Waypoints", "Orte und Marker", null, () -> go(Page.WAYPOINTS));
        add("tag", "Clan", "Clan-Tag", "Erkennung in der Tab-Liste", () -> !c.clanTag.isBlank(), () -> go(Page.SETTINGS));
        add("totem", "PvP tools", "Totem-Zähler", "Deine Totems", () -> c.totemCounter, () -> c.totemCounter = !c.totemCounter);
        add("armor", "PvP tools", "Rüstungswarnung", "Warnung vor dem Bruch", () -> c.armorWarning, () -> c.armorWarning = !c.armorWarning);
        add("coords", "HUD", "Koordinaten", "Deine Position", () -> c.coords, () -> c.coords = !c.coords);
        add("fps", "HUD", "FPS & Ping", "Leistung auf dem Schirm", () -> c.fpsPing, () -> c.fpsPing = !c.fpsPing);
        add("todos", "HUD", "To-do-Karte", "Aufgaben im Bild", () -> c.todoHud, () -> c.todoHud = !c.todoHud);
        add("editor", "HUD", "HUD-Editor", "Karten verschieben", null, () -> client.setScreen(new HudEditScreen()));
        add("todo", "Extras", "To-dos", "Aufgabenliste", null, () -> go(Page.TODO));
        add("ads", "Extras", "Werbeblocker", "Discord-Links ausblenden", () -> c.adBlocker, () -> c.adBlocker = !c.adBlocker);
        add("settings", "Extras", "Einstellungen", "Tag und Befehl", null, () -> go(Page.SETTINGS));
    }

    private void add(String key, String group, String title, String info, BooleanSupplier on, Runnable action) {
        modules.add(new Module(key, group, title, info, on, action));
    }

    private Module module(String key) {
        for (Module m : modules) if (m.key.equals(key)) return m;
        return null;
    }

    private Module[] ofGroup(String name) {
        return modules.stream().filter(m -> m.group.equals(name)).toArray(Module[]::new);
    }

    private boolean isOpen(String name) {
        return open.computeIfAbsent(name, k -> true);
    }

    /** Gruppen der Startseite. Aendere die Zahlen, wenn ein Clan-Modul dazukommt. */
    private void buildGroups() {
        groups.clear();
        groups.add(new Group("Favoriten", new Module[]{}, 0));
        groups.add(new Group("Clan", ofGroup("Clan"), 3));
        groups.add(new Group("PvP tools", ofGroup("PvP tools"), 6));
        groups.add(new Group("HUD", ofGroup("HUD"), 4));
        groups.add(new Group("Extras", ofGroup("Extras"), 2));
    }

    private void go(Page next) {
        page = next;
        scroll = 0;
        notice = "";
        clearChildren();
        init();
    }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 460);
        ph = Math.min(height - 16, 300);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        buildGroups();
        titleColor = Ui.TEXT;
        tagInput = null;
        commandInput = null;
        if (page == Page.SETTINGS) {
            Config c = SugarClient.config;
            tagInput = field(px + 96, py + HEADER + 26, pw - 110, "SUGAR", c.clanTag, s -> {
                c.clanTag = s.trim();
                c.save();
            });
            commandInput = field(px + 96, py + HEADER + 58, pw - 110, "cc", c.clanCommand, s -> {
                c.clanCommand = s.startsWith("/") ? s.substring(1) : s;
                c.save();
            });
            setFocused(tagInput);
        } else {
            input = field(px + 10, py + HEADER, page.hint, "", s -> {
                query = s;
                scroll = 0;
            });
        }
    }

    private TextFieldWidget field(int x, int y, int w, String hint, String value, Consumer<String> changed) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 12, Text.literal(hint));
        f.setMaxLength(200);
        f.setDrawsBackground(false);
        f.setPlaceholder(Text.literal(hint));
        f.setText(value);
        f.setChangedListener(changed);
        f.setHeight(12);
        return addDrawableChild(f);
    }

    // ------------------------------------------------------------ Formen

    /** Rechteck mit abgerundeten Ecken. */
    // ------------------------------------------------------------ Formen

    /** Rechteck mit abgerundeten Ecken. */
    private void round(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        ctx.fill(x + r, y, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + r, y + h - r, color);
        ctx.fill(x + w - r, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.round(Math.sqrt(r * r - (r - 1 - i) * (r - 1 - i)));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    private void roundOutline(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        ctx.fill(x + r, y, x + w - r, y + 1, color);
        ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + 1, y + h - r, color);
        ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.round(Math.sqrt(r * r - (r - 1 - i) * (r - 1 - i)));
            ctx.fill(x + inset, y + i, x + r, y + i + 1, color);
            ctx.fill(x + i, y + inset, x + i + 1, y + r, color);
            ctx.fill(x + w - r, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + w - 1 - i, y + inset, x + w - i, y + r, color);
            ctx.fill(x + inset, y + h - 1 - i, x + r, y + h - i, color);
            ctx.fill(x + i, y + h - r, x + i + 1, y + h - inset, color);
            ctx.fill(x + w - r, y + h - 1 - i, x + w - inset, y + h - i, color);
            ctx.fill(x + w - 1 - i, y + h - r, x + w - i, y + h - inset, color);
        }
    }

    /** Karte mit Farbkante links, wie im Vorbild. */
    private void card(DrawContext ctx, int x, int y, int w, int h) {
        round(ctx, x, y, w, h, 5, 0x90181A29);
        Ui.gradientBar(ctx, x + 2, y + 6, 2, h - 12);
    }

    private void shadow(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x + 2, y + h, x + w, y + h + 2, 0x50000000);
        ctx.fill(x + w, y + 2, x + w + 2, y + h, 0x50000000);
    }

    /** Farbe, die zu einer Kachel passt: Clan-Kacheln tragen den Verlauf. */
    private int iconColor(Module m, boolean on) {
        if (!on && m.on != null) return Ui.LINE;
        if (m.group.equals("Clan")) return Ui.shade(1 + Math.abs(m.key.hashCode()) % 4);
        return Ui.shade(2 + Math.abs(m.key.hashCode()) % 3);
    }

    private void pill(DrawContext ctx, int x, int y, int w, int h, String label, int color) {
        round(ctx, x, y, w, h, h / 2, color);
        int tw = textRenderer.getWidth(label);
        Ui.gradientText(ctx, textRenderer, label, x + (w - tw) / 2, y + (h - 8) / 2, Ui.DARK);
    }

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, int h, String label, Runnable action) {
        boolean hover = Ui.inside(mx, my, x, y, w, h);
        round(ctx, x, y, w, h, h / 2, hover ? Ui.shade(2) : Ui.shade(1));
        ctx.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2,
                Ui.DARK, false);
        hits.add(new Hit(x, y, w, h, action));
    }

    // ------------------------------------------------------------ Kopfzeile

    private String serverName() {
        String address = client.getCurrentServerEntry() == null ? null : client.getCurrentServerEntry().address;
        if (address == null || address.isBlank()) return "Einzelspieler";
        return address.replace(".net", "").replace(".com", "");
    }

    private void header(DrawContext ctx, int mx, int my) {
        int cy = py + HEADER / 2;
        if (page != Page.START) {
            int bw = 62;
            button(ctx, mx, my, px + 10, py + 6, bw, 16, "<< Start", () -> go(Page.START));
            int cx = px + 10 + bw + 4;
            int cw = 16;
            int labelW = textRenderer.getWidth(page.title) + 26;
            round(ctx, cx, py + 6, labelW, 16, 8, Ui.CARD);
            ctx.drawTextWithShadow(textRenderer, ">", cx + 6, py + 10, Ui.MUTED);
            ctx.drawTextWithShadow(textRenderer, page.title, cx + 16, py + 10, titleColor);
            return;
        }
        Ui.logo(ctx, px + 12, cy - 9, 18);
        int x = px + 58;
        pill(ctx, x, cy - 8, 58, 16, "1.0.0", Ui.shade(1));
        x += 64;
        String server = serverName();
        int sw = textRenderer.getWidth(server) + 22;
        round(ctx, x, cy - 8, sw, 16, 8, Ui.CARD);
        ctx.fill(x + 7, cy - 2, x + 12, cy + 2, Ui.GREEN);
        ctx.drawTextWithShadow(textRenderer, server, x + 17, cy - 4, Ui.TEXT);
        x += sw + 6;
        int dw = 132;
        if (x + dw < px + pw - 150) {
            button(ctx, mx, my, x, cy - 8, dw, 16, "Clan-Discord öffnen", () -> command(Url.DISCORD, true));
            x += dw + 6;
        }
        int fw = px + pw - 46 - x;
        if (fw > 80) {
            hits.add(new Hit(x, cy - 8, fw, 16, this::focusInput));
            round(ctx, x, cy - 8, fw, 16, 8, 0x60181628);
            roundOutline(ctx, x, cy - 8, fw, 16, 8, Ui.LINE);
            ctx.drawTextWithShadow(textRenderer, page.hint, x + 8, cy - 4, Ui.MUTED);
        }
        String pages = "<<  >>";
        button(ctx, mx, my, px + pw - 40, cy - 8, 30, 16, pages, this::cyclePage);
        ctx.drawTextWithShadow(textRenderer, "1.21.11", px + 12, py + ph - 12, Ui.MUTED);
    }

    private void focusInput() {
        setFocused(input);
        input.setFocused(true);
    }

    /** Pfeile rechts in der Kopfzeile: blaettern durch die Seiten. */
    private void cyclePage() {
        Page[] all = Page.values();
        go(all[(page.ordinal() + 1) % all.length]);
    }

    private void footnote(DrawContext ctx, int mx) {
        int y = py + ph - 12;
        int x = px + 60;
        x = foot(ctx, mx, y, x, "Keys", () -> go(Page.SETTINGS));
        x = foot(ctx, mx, y, x, "HUD", () -> client.setScreen(new HudEditScreen()));
        x = foot(ctx, mx, y, x, "Mitglieder", () -> go(Page.MEMBERS));
        String hint = notice.isEmpty() ? "Klick = öffnen, Rechtsklick = schalten" : notice;
        ctx.drawTextWithShadow(textRenderer, hint, px + pw - 10 - textRenderer.getWidth(hint), y,
                notice.isEmpty() ? Ui.MUTED : Ui.shade(3));
    }

    private int foot(DrawContext ctx, int mx, int y, int x, String label, Runnable action) {
        int w = textRenderer.getWidth(label) + 12;
        boolean hover = Ui.inside(mx, hitsMouseY, x, y - 3, w, 14);
        ctx.drawTextWithShadow(textRenderer, label, x + 6, y, hover ? Ui.TEXT : Ui.MUTED);
        hits.add(new Hit(x, y - 3, w, 14, action));
        return x + w + 4;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        hitsMouseX = mx;
        hitsMouseY = my;
        ctx.fill(px, py, px + pw, py + ph, 0xD0100E1C);
        Ui.gradientBar(ctx, px, py, pw, 2);
        header(ctx, mx, my);
        ctx.fill(px + 1, py + HEADER, px + pw - 1, py + HEADER + 1, Ui.LINE);
        int top = py + HEADER + 2;
        int bottom = py + ph - FOOTER;
        switch (page) {
            case START -> start(ctx, mx, my, top, bottom);
            case MEMBERS -> tabs(ctx, mx, my, top);
            case CHAT, TODO, WAYPOINTS -> row2(ctx, mx, my, top);
            case SETTINGS -> settings(ctx, top);
        }
        footnote(ctx, mx);
        super.render(ctx, mx, my, delta);
    }

    /** Suchfeld und Aktionsknopf unter der Kopfzeile. */
    private void row2(DrawContext ctx, int mx, int my, int top) {
        if (input == null) return;
        round(ctx, px + 8, top + 4, pw - 96, 18, 9, 0x60181628);
        roundOutline(ctx, px + 8, top + 4, pw - 96, 18, 9, input.isFocused() ? Ui.shade(1) : Ui.LINE);
        int bw = 78;
        button(ctx, mx, my, px + pw - 8 - bw, top + 4, bw, 18, actionLabel(), this::submit);
    }

    /** Reiter oben: Clan-Chat oder Mitglieder. */
    private void tabs(DrawContext ctx, int mx, int my, int top) {
        tab(ctx, mx, my, px + 8, top + 5, "Clan-Chat", Page.CHAT);
        tab(ctx, mx, my, px + 100, top + 5, "Mitglieder", Page.MEMBERS);
    }

    private void tab(DrawContext ctx, int mx, int my, int x, int y, String label, Page target) {
        int w = textRenderer.getWidth(label) + 20;
        boolean active = page == target;
        boolean hover = Ui.inside(mx, my, x, y, w, 16);
        round(ctx, x, y, w, 16, 8, active ? Ui.shade(1) : (hover ? Ui.CARD_HOVER : Ui.CARD));
        ctx.drawTextWithShadow(textRenderer, label, x + 10, y + 4, active ? Ui.DARK : Ui.TEXT);
        hits.add(new Hit(x, y, w, 16, () -> go(target)));
    }

    private String actionLabel() {
        return switch (page) {
            case CHAT -> "Senden";
            case WAYPOINTS -> "Merken";
            default -> "Hinzufügen";
        };
    }

    // ------------------------------------------------------------ Startseite

    private void start(DrawContext ctx, int mx, int my, int top, int bottom) {
        int first = top + 2 - scroll;
        int y = first;
        boolean search = !query.trim().isEmpty();
        ctx.enableScissor(px, top, px + pw, bottom);
        int col = 0;
        for (Group group : groups) {
            int shown = search ? group.all.length : group.visible;
            if (shown > group.all.length) shown = group.all.length;
            int extra = isOpen(group.name) ? group.all.length - shown : 0;
            int cardH = 24 + (shown + extra) * 42 + (group.all.length > shown ? 14 : 0);
            y = group(ctx, mx, my, group, px + 8 + col * (groupW() + 6), first, shown, cardH, top, bottom);
            col++;
            if (col == 2) {
                col = 0;
                first = y + 2;
                y = first;
            }
        }
        ctx.disableScissor();
        setMaxScroll(first + 42 - top, bottom - top);
        scrollbar(ctx, top, bottom);
    }

    private int groupW() {
        return (pw - 16 - 6) / 2;
    }

    private int group(DrawContext ctx, int mx, int my, Group group, int x, int y, int shown, int contentH,
                      int top, int bottom) {
        card(ctx, x, y, groupW(), contentH);
        ctx.drawTextWithShadow(textRenderer, group.name, x + 10, y + 8, Ui.TEXT);
        int cy = y + 24;
        int hidden = group.all.length - shown;
        for (int i = 0; i < group.all.length; i++) {
            if (i >= shown && !(hidden > 0 && isOpen(group.name))) continue;
            if (i == shown && hidden > 0) {
                more(ctx, mx, my, x + 6, cy, group.name, hidden, top, bottom);
                cy += 14;
            }
            tile(ctx, mx, my, group.all[i], x + 6, cy, groupW() - 12, top, bottom);
            cy += 42;
        }
        return cy + 2;
    }

    private void more(DrawContext ctx, int mx, int my, int x, int y, String name, int hidden, int top, int bottom) {
        int w = groupW() - 12;
        boolean hover = y + 14 > top && y < bottom && Ui.inside(mx, my, x, y, w, 14);
        String label = isOpen(name) ? "weniger anzeigen" : hidden + " weitere";
        ctx.drawTextWithShadow(textRenderer, label, x + 4, y + 3, hover ? Ui.shade(3) : Ui.MUTED);
        int y1 = Math.max(y, top);
        int y2 = Math.min(y + 14, bottom);
        if (y2 > y1) hits.add(new Hit(x, y1, w, y2 - y1, () -> open.put(name, !isOpen(name))));
    }

    private void tile(DrawContext ctx, int mx, int my, Module m, int x, int y, int w, int top, int bottom) {
        boolean on = m.on != null && m.on.getAsBoolean();
        boolean visible = y + 36 > top && y < bottom;
        boolean hover = visible && Ui.inside(mx, my, x, y, w, 36);
        int h = TILE_H - 4;
        boolean hot = m.group.equals("Clan") || on;
        round(ctx, x, y, w, h, 4, hover ? Ui.CARD_HOVER : Ui.CARD);
        shadow(ctx, x, y, w, h);
        if (hot) {
            Ui.gradientBar(ctx, x + 2, y + 5, 2, h - 10);
            roundOutline(ctx, x, y, w, h, 4, Ui.shade(2));
        }
        round(ctx, x + 6, y + 6, 14, 14, 3, iconColor(m, on));
        ctx.drawTextWithShadow(textRenderer, m.title.substring(0, 1).toUpperCase(Locale.ROOT), x + 10, y + 10, Ui.DARK);
        ctx.drawTextWithShadow(textRenderer, fit(m.title, w - 46), x + 25, y + 5, Ui.TEXT);
        ctx.drawTextWithShadow(textRenderer, fit(m.info, w - 44), x + 25, y + 15, Ui.MUTED);
        if (m.on == null) {
            pill(ctx, x + w - 42, y + h - 14, 36, 11, "Open", Ui.shade(1));
        } else {
            int sx = x + w - 26;
            round(ctx, sx, y + 10, 18, 9, 5, on ? Ui.shade(1) : Ui.LINE);
            round(ctx, on ? sx + 10 : sx + 1, y + 11, 7, 7, 4, on ? Ui.DARK : Ui.MUTED);
        }
        if (visible) {
            hits.add(new Hit(x, y, w, h, () -> {
                if (m.on != null) {
                    m.action.run();
                    SugarClient.config.save();
                } else {
                    m.action.run();
                }
            }));
        }
    }

    private void settings(DrawContext ctx, int top) {
        maxScroll = 0;
        ctx.drawTextWithShadow(textRenderer, "Clan-Tag in der Tab-Liste", px + 96, top + 32, Ui.TEXT);
        ctx.drawTextWithShadow(textRenderer, "Befehl für den Clan-Chat (ohne /)", px + 96, top + 64, Ui.TEXT);
        ctx.drawTextWithShadow(textRenderer, "Wer den Tag trägt, landet automatisch bei den Mitgliedern.",
                px + 12, top + 96, Ui.MUTED);
        ctx.drawTextWithShadow(textRenderer, "Leeres Feld heißt: keine Erkennung.", px + 12, top + 108, Ui.MUTED);
    }

    /** Knopf in einer scrollbaren Liste: nur aktiv, wenn er ganz sichtbar ist. */
    private void rowButton(DrawContext ctx, int mx, int my, int x, int y, int w, String label,
                           int top, int bottom, Runnable action) {
        if (y >= top && y + 14 <= bottom) button(ctx, mx, my, x, y, w, 14, label, action);
    }

    private void setMaxScroll(int content, int visible) {
        maxScroll = Math.max(0, content - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
    }

    private void scrollbar(DrawContext ctx, int top, int bottom) {
        if (maxScroll == 0) return;
        int visible = bottom - top;
        int size = Math.max(12, visible * visible / (visible + maxScroll));
        int y = top + (visible - size) * scroll / maxScroll;
        Ui.gradientBar(ctx, px + pw - 5, y, 2, size);
    }

    private String fit(String s, int w) {
        return textRenderer.getWidth(s) <= w ? s : textRenderer.trimToWidth(s, w - textRenderer.getWidth("...")) + "...";
    }

    private void empty(DrawContext ctx, String text, int top) {
        ctx.drawTextWithShadow(textRenderer, text, px + 14, top + 6, Ui.MUTED);
    }

    private void fieldBox(DrawContext ctx, TextFieldWidget f) {
        if (f == null) return;
        int x = f.getX() - 5;
        int y = f.getY() - 4;
        ctx.fill(x, y, x + f.getWidth() + 8, y + 16, Ui.CARD);
        ctx.drawStrokedRectangle(x, y, f.getWidth() + 8, 16, f.isFocused() ? Ui.shade(1) : Ui.LINE);
    }

    private void row(DrawContext ctx, int y, int h) {
        round(ctx, px + 10, y, pw - 20, h, 3, Ui.CARD);
    }

    private void members(DrawContext ctx, int mx, int my, int top, int bottom) {
        button(ctx, mx, my, px + pw - 76, top - 22, 66, 16, "Hinzufügen", this::submit);
        Map<String, PlayerListEntry> online = Members.online();
        List<String> names = Members.sorted(online);
        long count = names.stream().filter(online::containsKey).count();
        String info = count + " von " + names.size() + " online";
        ctx.drawTextWithShadow(textRenderer, info, px + pw - 76 - textRenderer.getWidth(info), top - 36, Ui.GREEN);
        String query = input.getText().trim().toLowerCase(Locale.ROOT);
        names.removeIf(n -> !n.toLowerCase(Locale.ROOT).contains(query));
        if (names.isEmpty()) {
            empty(ctx, query.isEmpty() ? "Noch keine Mitglieder: Namen eintragen oder Server betreten"
                    : "Kein Treffer. Enter fügt den Namen hinzu", top);
        }
        setMaxScroll(names.size() * 24, bottom - top);
        ctx.enableScissor(px, top, px + pw, bottom);
        int y = top - scroll;
        for (String name : names) {
            if (y + 22 > top && y < bottom) {
                PlayerListEntry entry = online.get(name);
                row(ctx, y, 22);
                if (entry != null) {
                    PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), px + 14, y + 3, 16);
                } else {
                    ctx.fill(px + 14, y + 3, px + 30, y + 19, Ui.LINE);
                    ctx.drawTextWithShadow(textRenderer, name.substring(0, 1).toUpperCase(Locale.ROOT), px + 19, y + 7, Ui.MUTED);
                }
                int right = px + pw - 14;
                ctx.drawTextWithShadow(textRenderer, fit(name, pw - 180), px + 36, y + 3, entry != null ? Ui.TEXT : Ui.MUTED);
                ctx.drawTextWithShadow(textRenderer, entry != null ? "online, " + entry.getLatency() + " ms" : "offline",
                        px + 36, y + 12, entry != null ? Ui.GREEN : Ui.MUTED);
                rowButton(ctx, mx, my, right - 16, y + 4, 16, "x", top, bottom, () -> Members.remove(name));
                if (entry != null) {
                    rowButton(ctx, mx, my, right - 54, y + 4, 34, "TPA", top, bottom, () -> command("tpa " + name));
                    rowButton(ctx, mx, my, right - 92, y + 4, 34, "MSG", top, bottom,
                            () -> client.setScreen(new ChatScreen("/msg " + name + " ", false)));
                }
            }
            y += 24;
        }
        ctx.disableScissor();
        scrollbar(ctx, top, bottom);
    }

    private void chat(DrawContext ctx, int mx, int my, int top, int bottom) {
        button(ctx, mx, my, px + pw - 76, top - 22, 66, 16, "Senden", this::submit);
        List<ClanChat.Line> lines = ClanChat.LINES;
        if (lines.isEmpty()) empty(ctx, "Noch keine Clan-Nachrichten in dieser Sitzung", top);
        setMaxScroll(lines.size() * 12, bottom - top);
        ctx.enableScissor(px, top, px + pw, bottom);
        int y = top - scroll;
        // Neueste Nachricht oben
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (y + 12 > top && y < bottom) {
                String name = fit(lines.get(i).name(), 120);
                int nameW = textRenderer.getWidth(name) + 6;
                Ui.gradientText(ctx, textRenderer, name, px + 14, y + 2);
                ctx.drawTextWithShadow(textRenderer, fit(lines.get(i).text(), pw - 30 - nameW), px + 14 + nameW, y + 2, Ui.TEXT);
            }
            y += 12;
        }
        ctx.disableScissor();
        scrollbar(ctx, top, bottom);
    }

    private void waypoints(DrawContext ctx, int mx, int my, int top, int bottom) {
        button(ctx, mx, my, px + pw - 76, top - 22, 66, 16, "Merken", this::submit);
        List<Config.Waypoint> list = SugarClient.config.waypoints;
        if (list.isEmpty()) empty(ctx, "Noch keine Orte gespeichert", top);
        setMaxScroll(list.size() * 24, bottom - top);
        ctx.enableScissor(px, top, px + pw, bottom);
        int y = top - scroll;
        for (Config.Waypoint wp : list) {
            if (y + 22 > top && y < bottom) {
                row(ctx, y, 22);
                String pos = wp.x + " " + wp.y + " " + wp.z;
                String dist = "andere Welt";
                if (client.player != null && client.world != null && world().equals(wp.world)) {
                    dist = Math.round(Math.hypot(client.player.getX() - wp.x, client.player.getZ() - wp.z)) + " Blöcke";
                }
                ctx.drawTextWithShadow(textRenderer, fit(wp.name, pw - 110), px + 16, y + 3, Ui.TEXT);
                ctx.drawTextWithShadow(textRenderer, pos + "  (" + dist + ")", px + 16, y + 12, Ui.MUTED);
                int right = px + pw - 14;
                rowButton(ctx, mx, my, right - 16, y + 4, 16, "x", top, bottom, () -> {
                    list.remove(wp);
                    SugarClient.config.save();
                });
                rowButton(ctx, mx, my, right - 70, y + 4, 50, "Kopieren", top, bottom, () -> {
                    client.keyboard.setClipboard(pos);
                    notice = "Koordinaten kopiert";
                });
            }
            y += 24;
        }
        ctx.disableScissor();
        scrollbar(ctx, top, bottom);
    }

    private void todos(DrawContext ctx, int mx, int my, int top, int bottom) {
        button(ctx, mx, my, px + pw - 76, top - 22, 66, 16, "Hinzufügen", this::submit);
        List<String> list = SugarClient.config.todos;
        if (list.isEmpty()) empty(ctx, "Keine offenen Aufgaben", top);
        setMaxScroll(list.size() * 20, bottom - top);
        ctx.enableScissor(px, top, px + pw, bottom);
        int y = top - scroll;
        for (int i = 0; i < list.size(); i++) {
            int index = i;
            if (y + 18 > top && y < bottom) {
                row(ctx, y, 18);
                ctx.drawTextWithShadow(textRenderer, fit(list.get(i), pw - 90), px + 16, y + 5, Ui.TEXT);
                rowButton(ctx, mx, my, px + pw - 58, y + 2, 44, "Fertig", top, bottom, () -> {
                    list.remove(index);
                    SugarClient.config.save();
                });
            }
            y += 20;
        }
        ctx.disableScissor();
        scrollbar(ctx, top, bottom);
    }

    private void settings(DrawContext ctx, int top) {
        maxScroll = 0;
        ctx.drawTextWithShadow(textRenderer, "Clan-Tag in der Tab-Liste", px + 14, top + 19, Ui.TEXT);
        ctx.drawTextWithShadow(textRenderer, "Befehl für den Clan-Chat (ohne /)", px + 14, top + 61, Ui.TEXT);
        ctx.drawTextWithShadow(textRenderer, fit("Wer den Tag trägt, landet automatisch bei den Mitgliedern.", pw - 28),
                px + 14, top + 100, Ui.MUTED);
    }

    private void row(DrawContext ctx, int y, int h) {
        ctx.fill(px + 10, y, px + pw - 10, y + h, Ui.CARD);
    }

    // ------------------------------------------------------------ Aktionen

    private String world() {
        return client.world.getRegistryKey().getValue().toString();
    }

    private void command(String cmd) {
        if (client.getNetworkHandler() == null) {
            notice = "Du bist auf keinem Server";
            return;
        }
        client.getNetworkHandler().sendChatCommand(cmd);
        notice = "/" + cmd;
    }

    private void submit() {
        String text = input.getText().trim();
        if (text.isEmpty()) return;
        Config c = SugarClient.config;
        switch (page) {
            case MEMBERS -> {
                if (!Members.add(text)) {
                    notice = "Das ist kein gültiger Spielername";
                    return;
                }
                notice = text + " ist in der Liste";
            }
            case CHAT -> command(c.clanCommand.trim() + " " + text);
            case WAYPOINTS -> {
                if (client.player == null || client.world == null) {
                    notice = "Betritt zuerst eine Welt";
                    return;
                }
                Config.Waypoint wp = new Config.Waypoint();
                wp.name = text;
                wp.world = world();
                wp.x = (int) Math.floor(client.player.getX());
                wp.y = (int) Math.floor(client.player.getY());
                wp.z = (int) Math.floor(client.player.getZ());
                c.waypoints.add(wp);
                c.save();
            }
            case TODO -> {
                c.todos.add(text);
                c.save();
            }
            default -> {
                return;
            }
        }
        input.setText("");
    }

    // ------------------------------------------------------------ Eingaben

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (Hit hit : List.copyOf(hits)) {
                if (Ui.inside(click.x(), click.y(), hit.x, hit.y, hit.w, hit.h)) {
                    hit.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.round(vertical * 18)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput key) {
        if (key.key() == GLFW.GLFW_KEY_ESCAPE && page != Page.START) {
            go(Page.START);
            return true;
        }
        if (key.key() == GLFW.GLFW_KEY_ENTER || key.key() == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
