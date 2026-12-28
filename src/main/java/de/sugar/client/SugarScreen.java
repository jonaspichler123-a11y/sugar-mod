package de.sugar.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class SugarScreen extends Screen {
    public static final int YELLOW = 0xFFFFD23F;
    private static final int DARK = 0xF01B1710, TILE = 0xFF2C2618, TEXT = 0xFFFFF6D5, GREY = 0xFF9C9274;
    private static final String[] TABS = {"Module", "Nachrichten", "Sugar-Chat", "Studio"};

    private static int tab = 0;
    private static String partner = null;

    private record Area(int x, int y, int w, int h, Runnable action) {}

    private final List<Area> areas = new ArrayList<>();
    private EditBox input;
    private int left, top, w, h, scroll;

    public SugarScreen() {
        super(Component.literal("Sugar"));
    }

    @Override
    protected void init() {
        w = Math.min(420, width - 20);
        h = Math.min(250, height - 20);
        left = (width - w) / 2;
        top = (height - h) / 2;
        input = null;
        if (tab == 1 || tab == 2) {
            int x = tab == 1 ? left + 116 : left + 10;
            input = new EditBox(font, x, top + h - 24, left + w - x - 10, 16, Component.literal("Nachricht"));
            input.setMaxLength(200);
            addRenderableWidget(input);
            setInitialFocus(input);
        }
    }

    private void open(int newTab) {
        tab = newTab;
        scroll = 0;
        rebuildWidgets();
    }

    private void button(GuiGraphics g, String label, int x, int y, int bw, int bh, boolean on, Runnable action) {
        g.fill(x, y, x + bw, y + bh, on ? YELLOW : TILE);
        g.drawString(font, font.plainSubstrByWidth(label, bw - 6), x + 5, y + (bh - 8) / 2,
                on ? 0xFF1B1710 : TEXT, false);
        areas.add(new Area(x, y, bw, bh, action));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        areas.clear();
        g.fill(left - 2, top - 2, left + w + 2, top + h + 2, YELLOW);
        g.fill(left, top, left + w, top + h, DARK);
        g.drawString(font, "SUGAR", left + 10, top + 9, YELLOW, true);
        int x = left + 60;
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            int bw = font.width(TABS[i]) + 10;
            button(g, TABS[i], x, top + 5, bw, 16, tab == i, () -> open(index));
            x += bw + 4;
        }
        switch (tab) {
            case 0 -> modules(g);
            case 1 -> messages(g);
            case 2 -> history(g, SugarClient.config.clanChat, left + 10, w - 20);
            default -> studio(g);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private void modules(GuiGraphics g) {
        Config c = SugarClient.config;
        tile(g, 0, "Totem-Zaehler", c.totemCounter, () -> c.totemCounter = !c.totemCounter);
        tile(g, 1, "Ruestungswarnung", c.armorWarning, () -> c.armorWarning = !c.armorWarning);
        tile(g, 2, "Koordinaten", c.coords, () -> c.coords = !c.coords);
        tile(g, 3, "FPS-Anzeige", c.fps, () -> c.fps = !c.fps);
        tile(g, 4, "Sugar-Fadenkreuz", c.crosshair, () -> c.crosshair = !c.crosshair);
        tile(g, 5, "Anti-Leak-Pack", Packs.isAntiLeak(), Packs::toggleAntiLeak);
    }

    private void tile(GuiGraphics g, int i, String name, boolean on, Runnable toggle) {
        int tw = (w - 30) / 2;
        button(g, name + (on ? ": AN" : ": AUS"), left + 10 + (i % 2) * (tw + 10), top + 30 + (i / 2) * 30,
                tw, 24, on, () -> {
                    toggle.run();
                    SugarClient.config.save();
                });
    }

    private void messages(GuiGraphics g) {
        List<String> names = new ArrayList<>(SugarClient.config.chats.keySet());
        int y = top + 28;
        for (int i = names.size() - 1; i >= 0 && y < top + h - 20; i--) {
            String name = names.get(i);
            button(g, name, left + 8, y, 100, 16, name.equals(partner), () -> {
                partner = name;
                scroll = 0;
            });
            y += 19;
        }
        if (partner == null) {
            g.drawString(font, "Kontakt waehlen oder unten", left + 116, top + 32, GREY, false);
            g.drawString(font, "\"Name Nachricht\" eingeben.", left + 116, top + 44, GREY, false);
        } else {
            g.drawString(font, partner, left + 116, top + 28, YELLOW, false);
            button(g, "Neu", left + w - 40, top + 25, 30, 14, false, () -> partner = null);
            history(g, SugarClient.config.chats.getOrDefault(partner, List.of()), left + 116, w - 126);
        }
    }

    private void history(GuiGraphics g, List<String> entries, int x, int maxWidth) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String entry : entries) lines.addAll(font.split(FormattedText.of(entry), maxWidth));
        int visible = (h - 70) / 10;
        scroll = Math.max(0, Math.min(scroll, lines.size() - visible));
        int end = lines.size() - scroll;
        int y = top + 42;
        for (int i = Math.max(0, end - visible); i < end; i++) {
            g.drawString(font, lines.get(i), x, y, TEXT, false);
            y += 10;
        }
    }

    private void studio(GuiGraphics g) {
        Config c = SugarClient.config;
        int n = Packs.COLOR_NAMES.length;
        button(g, "Totem-Farbe: " + Packs.COLOR_NAMES[c.totemColor], left + 10, top + 30, w - 20, 22, false,
                () -> c.totemColor = (c.totemColor + 1) % n);
        button(g, "Totem-Groesse in der Hand: " + Math.round(c.totemScale * 100) + " %", left + 10, top + 57,
                w - 20, 22, false, () -> c.totemScale = c.totemScale >= 1.25f ? 0.5f : c.totemScale + 0.25f);
        button(g, "Schwert-Farbe: " + Packs.COLOR_NAMES[c.swordColor], left + 10, top + 84, w - 20, 22, false,
                () -> c.swordColor = (c.swordColor + 1) % n);
        button(g, "Niedriges Feuer: " + (c.lowFire ? "AN" : "AUS"), left + 10, top + 111, w - 20, 22, c.lowFire,
                () -> c.lowFire = !c.lowFire);
        button(g, "Uebernehmen", left + 10, top + 143, w - 20, 24, true, () -> {
            c.save();
            Packs.applyStudio();
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Area a : List.copyOf(areas)) {
            if (event.x() >= a.x && event.x() < a.x + a.w && event.y() >= a.y && event.y() < a.y + a.h) {
                String before = partner;
                a.action.run();
                if (before != partner && input != null) input.setValue("");
                if (input != null) setFocused(input);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll += (int) Math.signum(scrollY) * 3;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (input != null && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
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
