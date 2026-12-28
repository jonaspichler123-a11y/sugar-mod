package de.sugar.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SugarScreen extends Screen {
    public static final int ACCENT = 0xFFF5A623;
    private static final int BG = 0xF2181628, PANEL = 0xFF221F38, TILE = 0xFF2B2746, HOVER = 0xFF37325A;
    private static final int ACTIVE = 0xFF3D3150, TEXT = 0xFFEDEBFA, MUTED = 0xFF9893B8, OWN = 0xFF5A4330;
    private static final Identifier LOGO =
            Identifier.fromNamespaceAndPath(SugarClient.ID, "textures/gui/logo.png");
    private static final String[] TABS = {"Module", "Nachrichten", "Sugar-Chat", "Studio"};

    private static int tab = 0;
    private static String partner = null;
    private static String query = "";

    private record Area(int x, int y, int w, int h, Runnable action) {}
    private record Module(String group, String name, ItemStack icon, boolean on, Runnable toggle) {}
    private record Line(FormattedCharSequence text, int width, boolean own, boolean first, boolean last) {}

    private final List<Area> areas = new ArrayList<>();
    private EditBox input;
    private int left, top, w, h, scroll, mx, my;

    public SugarScreen() {
        super(Component.literal("Sugar"));
    }

    @Override
    protected void init() {
        w = Math.min(420, width - 16);
        h = Math.min(250, height - 16);
        left = (width - w) / 2;
        top = (height - h) / 2;
        input = null;
        if (tab == 0) {
            input = field(left + 18, top + 36, w - 36, "Modul suchen...");
            input.setValue(query);
            input.setResponder(value -> {
                query = value;
                scroll = 0;
            });
        } else if (tab == 1 || tab == 2) {
            int x = tab == 1 ? left + 124 : left + 18;
            input = field(x, top + h - 20, left + w - x - 18, "Nachricht schreiben...");
        }
    }

    private EditBox field(int x, int y, int fw, String hint) {
        EditBox box = new EditBox(font, x, y, fw, 12, Component.literal(hint));
        box.setMaxLength(200);
        box.setBordered(false);
        box.setTextColor(TEXT);
        box.setHint(Component.literal(hint).withColor(MUTED & 0xFFFFFF));
        addRenderableWidget(box);
        setInitialFocus(box);
        return box;
    }

    private void open(int newTab) {
        tab = newTab;
        scroll = 0;
        rebuildWidgets();
    }

    /** Rechteck mit leicht abgerundeten Ecken. */
    private static void round(GuiGraphics g, int x, int y, int rw, int rh, int color) {
        g.fill(x + 2, y, x + rw - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + rw - 1, y + 2, color);
        g.fill(x, y + 2, x + rw, y + rh - 2, color);
        g.fill(x + 1, y + rh - 2, x + rw - 1, y + rh - 1, color);
        g.fill(x + 2, y + rh - 1, x + rw - 2, y + rh, color);
    }

    private boolean hovered(int x, int y, int bw, int bh) {
        return mx >= x && mx < x + bw && my >= y && my < y + bh;
    }

    private void button(GuiGraphics g, String label, int x, int y, int bw, int bh, boolean on, Runnable action) {
        round(g, x, y, bw, bh, on ? ACTIVE : hovered(x, y, bw, bh) ? HOVER : TILE);
        if (on) g.fill(x + 4, y + bh - 2, x + bw - 4, y + bh - 1, ACCENT);
        g.drawString(font, font.plainSubstrByWidth(label, bw - 8), x + 6, y + (bh - 8) / 2,
                on ? ACCENT : TEXT, false);
        areas.add(new Area(x, y, bw, bh, action));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        areas.clear();
        mx = mouseX;
        my = mouseY;
        round(g, left, top, w, h, BG);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, left + 9, top + 8, 0f, 0f, 98, 14, 195, 27, 195, 27);

        // Reiter rechtsbuendig
        int x = left + w - 8;
        for (int i = TABS.length - 1; i >= 0; i--) {
            int index = i;
            int bw = font.width(TABS[i]) + 12;
            x -= bw;
            button(g, TABS[i], x, top + 7, bw, 16, tab == i, () -> open(index));
            x -= 3;
        }
        g.fill(left + 8, top + 28, left + w - 8, top + 29, PANEL);

        switch (tab) {
            case 0 -> modules(g);
            case 1 -> messages(g);
            case 2 -> {
                chat(g, SugarClient.config.clanChat, left + 10, top + 34, w - 20, h - 62);
                inputBackground(g, left + 10, w - 20);
            }
            default -> studio(g);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private void inputBackground(GuiGraphics g, int x, int bw) {
        round(g, x, top + h - 25, bw, 18, TILE);
    }

    private List<Module> allModules() {
        Config c = SugarClient.config;
        return List.of(
                new Module("PvP", "Totem-Zaehler", new ItemStack(Items.TOTEM_OF_UNDYING), c.totemCounter,
                        () -> c.totemCounter = !c.totemCounter),
                new Module("PvP", "Ruestungswarnung", new ItemStack(Items.DIAMOND_CHESTPLATE), c.armorWarning,
                        () -> c.armorWarning = !c.armorWarning),
                new Module("PvP", "Fadenkreuz", new ItemStack(Items.TARGET), c.crosshair,
                        () -> c.crosshair = !c.crosshair),
                new Module("Texturen", "Anti-Leak", new ItemStack(Items.BEDROCK), Packs.isAntiLeak(),
                        Packs::toggleAntiLeak));
    }

    private void modules(GuiGraphics g) {
        round(g, left + 10, top + 33, w - 20, 18, TILE);
        String search = query.toLowerCase(Locale.ROOT).trim();
        List<Module> shown = allModules().stream()
                .filter(m -> (m.name() + " " + m.group()).toLowerCase(Locale.ROOT).contains(search))
                .toList();
        int cardW = (w - 20 - 3 * 6) / 4;
        int y = top + 58;
        for (String group : new String[]{"PvP", "Texturen"}) {
            List<Module> members = shown.stream().filter(m -> m.group().equals(group)).toList();
            if (members.isEmpty()) continue;
            g.drawString(font, group, left + 10, y, MUTED, false);
            y += 11;
            for (int i = 0; i < members.size(); i++) {
                card(g, members.get(i), left + 10 + i * (cardW + 6), y, cardW);
            }
            y += 62;
        }
        if (shown.isEmpty()) g.drawString(font, "Nichts gefunden.", left + 10, y, MUTED, false);
    }

    private void card(GuiGraphics g, Module m, int x, int y, int cw) {
        int ch = 56;
        if (m.on()) round(g, x - 1, y - 1, cw + 2, ch + 2, ACCENT);
        round(g, x, y, cw, ch, hovered(x, y, cw, ch) ? HOVER : m.on() ? ACTIVE : TILE);
        g.renderItem(m.icon(), x + cw / 2 - 8, y + 9);
        String name = font.plainSubstrByWidth(m.name(), cw - 4);
        g.drawString(font, name, x + (cw - font.width(name)) / 2, y + 31, TEXT, false);
        String state = m.on() ? "an" : "aus";
        g.drawString(font, state, x + (cw - font.width(state)) / 2, y + 43, m.on() ? ACCENT : MUTED, false);
        areas.add(new Area(x, y, cw, ch, () -> {
            m.toggle().run();
            SugarClient.config.save();
        }));
    }

    private void messages(GuiGraphics g) {
        round(g, left + 8, top + 33, 104, h - 40, PANEL);
        button(g, "+ Neuer Chat", left + 11, top + 36, 98, 16, partner == null, () -> {
            partner = null;
            scroll = 0;
        });
        List<String> names = new ArrayList<>(SugarClient.config.chats.keySet());
        int y = top + 56;
        for (int i = names.size() - 1; i >= 0 && y < top + h - 26; i--) {
            String name = names.get(i);
            button(g, name, left + 11, y, 98, 18, name.equals(partner), () -> {
                partner = name;
                scroll = 0;
            });
            y += 21;
        }
        if (partner == null) {
            g.drawString(font, "Kontakt waehlen oder unten", left + 120, top + 38, MUTED, false);
            g.drawString(font, "\"Name Nachricht\" eingeben.", left + 120, top + 50, MUTED, false);
        } else {
            g.drawString(font, partner, left + 120, top + 35, ACCENT, false);
            chat(g, SugarClient.config.chats.getOrDefault(partner, List.of()),
                    left + 118, top + 46, w - 126, h - 74);
        }
        inputBackground(g, left + 118, w - 126);
    }

    /** Verlauf als Sprechblasen: eigene rechts, fremde links. */
    private void chat(GuiGraphics g, List<String> entries, int x, int y, int cw, int ch) {
        List<Line> lines = new ArrayList<>();
        for (String entry : entries) {
            boolean own = entry.startsWith("Du: ")
                    || entry.startsWith(minecraft.getUser().getName() + ": ");
            String text = tab == 1 ? entry.substring(entry.indexOf(": ") + 2) : entry;
            List<FormattedCharSequence> parts = font.split(FormattedText.of(text), cw * 3 / 4);
            int widest = 0;
            for (FormattedCharSequence part : parts) widest = Math.max(widest, font.width(part));
            for (int i = 0; i < parts.size(); i++) {
                lines.add(new Line(parts.get(i), widest, own, i == 0, i == parts.size() - 1));
            }
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, lines.size() - 3)));
        g.enableScissor(x, y, x + cw, y + ch);
        int bottom = y + ch - 2;
        for (int i = lines.size() - 1 - scroll; i >= 0 && bottom > y; i--) {
            Line line = lines.get(i);
            int height = 10 + (line.first() ? 3 : 0) + (line.last() ? 3 : 0);
            bottom -= height;
            int bw = line.width() + 10;
            int bx = line.own() ? x + cw - bw : x;
            g.fill(bx, bottom, bx + bw, bottom + height, line.own() ? OWN : TILE);
            g.drawString(font, line.text(), bx + 5, bottom + (line.first() ? 4 : 1), TEXT, false);
            if (line.first()) bottom -= 3;
        }
        g.disableScissor();
    }

    private void studio(GuiGraphics g) {
        Config c = SugarClient.config;
        int n = Packs.COLOR_NAMES.length;
        int x = left + 10, bw = w - 20;
        button(g, "Totem-Farbe: " + Packs.COLOR_NAMES[c.totemColor], x, top + 36, bw, 22, false,
                () -> c.totemColor = (c.totemColor + 1) % n);
        button(g, "Totem-Groesse in der Hand: " + Math.round(c.totemScale * 100) + " %", x, top + 62, bw, 22,
                false, () -> c.totemScale = c.totemScale >= 1.25f ? 0.5f : c.totemScale + 0.25f);
        button(g, "Schwert-Farbe: " + Packs.COLOR_NAMES[c.swordColor], x, top + 88, bw, 22, false,
                () -> c.swordColor = (c.swordColor + 1) % n);
        button(g, "Niedriges Feuer: " + (c.lowFire ? "an" : "aus"), x, top + 114, bw, 22, c.lowFire,
                () -> c.lowFire = !c.lowFire);
        button(g, "Uebernehmen", x, top + 146, bw, 24, true, () -> {
            c.save();
            Packs.applyStudio();
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Area a : List.copyOf(areas)) {
            if (event.x() >= a.x() && event.x() < a.x() + a.w()
                    && event.y() >= a.y() && event.y() < a.y() + a.h()) {
                a.action().run();
                if (input != null) setFocused(input);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll += (int) Math.signum(scrollY) * 2;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((tab == 1 || tab == 2) && input != null
                && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            send(input.getValue().trim());
            return true;
        }
        return super.keyPressed(event);
    }

    private void send(String text) {
        if (text.isEmpty()) return;
        if (tab == 2) {
            Chats.command(SugarClient.config.clanCommand + " " + text);
        } else if (partner != null) {
            Chats.command("msg " + partner + " " + text);
        } else {
            String[] parts = text.split(" ", 2);
            if (parts.length < 2) return;
            partner = parts[0];
            Chats.command("msg " + parts[0] + " " + parts[1]);
        }
        input.setValue("");
        scroll = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
