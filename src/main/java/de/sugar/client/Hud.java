package de.sugar.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Kleine Karten auf dem Bildschirm, verschiebbar im HUD-Editor. */
public final class Hud {
    public static final String[] IDS = {"totem", "armor", "coords", "fps", "todo"};
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ARMOR_NAMES = {"Helm", "Brustplatte", "Hose", "Schuhe"};

    private Hud() {
    }

    public static boolean enabled(String id) {
        Config c = SugarClient.config;
        return switch (id) {
            case "totem" -> c.totemCounter;
            case "armor" -> c.armorWarning;
            case "coords" -> c.coords;
            case "fps" -> c.fpsPing;
            default -> c.todoHud;
        };
    }

    /** @param preview zeigt im Editor Beispielwerte, wenn eine Karte gerade leer waere */
    public static List<String> lines(String id, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<String> out = new ArrayList<>();
        if (mc.player != null) {
            switch (id) {
                case "totem" -> {
                    int count = 0;
                    for (int i = 0; i < mc.player.getInventory().size(); i++) {
                        ItemStack stack = mc.player.getInventory().getStack(i);
                        if (stack.isOf(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
                    }
                    out.add("Totems: " + count);
                }
                case "armor" -> {
                    for (int i = 0; i < ARMOR.length; i++) {
                        ItemStack stack = mc.player.getEquippedStack(ARMOR[i]);
                        if (stack.isEmpty() || !stack.isDamageable()) continue;
                        int left = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                        if (left <= 15) out.add(ARMOR_NAMES[i] + ": " + left + "%");
                    }
                }
                case "coords" -> out.add("X " + (int) Math.floor(mc.player.getX())
                        + "  Y " + (int) Math.floor(mc.player.getY())
                        + "  Z " + (int) Math.floor(mc.player.getZ()));
                case "fps" -> {
                    PlayerListEntry self = mc.getNetworkHandler() == null ? null
                            : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                    out.add(mc.getCurrentFps() + " FPS" + (self == null ? "" : "  " + self.getLatency() + " ms"));
                }
                default -> {
                    for (String todo : SugarClient.config.todos) {
                        if (out.size() == 6) break;
                        out.add("- " + todo);
                    }
                }
            }
        }
        if (out.isEmpty() && preview) {
            out.add(switch (id) {
                case "totem" -> "Totems: 5";
                case "armor" -> "Helm: 12%";
                case "coords" -> "X 0  Y 64  Z 0";
                case "fps" -> "120 FPS  25 ms";
                default -> "- To-do";
            });
        }
        return out;
    }

    public static int width(List<String> lines) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int w = 0;
        for (String s : lines) w = Math.max(w, tr.getWidth(s));
        return w + 12;
    }

    public static int height(List<String> lines) {
        return lines.size() * 11 + 6;
    }

    /** Position, immer innerhalb des Fensters. */
    public static int[] position(String id, List<String> lines, int screenW, int screenH) {
        int[] saved = SugarClient.config.hud.get(id);
        int x = 6;
        int y = 6;
        if (saved != null && saved.length == 2) {
            x = saved[0];
            y = saved[1];
        } else {
            for (String other : IDS) {
                if (other.equals(id)) break;
                y += 20;
            }
        }
        x = Math.max(0, Math.min(x, screenW - width(lines)));
        y = Math.max(0, Math.min(y, screenH - height(lines)));
        return new int[]{x, y};
    }

    public static void card(DrawContext ctx, String id, List<String> lines, int x, int y) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int h = height(lines);
        ctx.fill(x, y, x + width(lines), y + h, 0xB0181628);
        ctx.fillGradient(x, y, x + 2, y + h, Ui.SUGAR[0], Ui.SUGAR[4]);
        int color = id.equals("armor") ? Ui.RED : Ui.TEXT;
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawTextWithShadow(tr, lines.get(i), x + 7, y + 4 + i * 11, color);
        }
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof HudEditScreen) return;
        for (String id : IDS) {
            if (!enabled(id)) continue;
            List<String> lines = lines(id, false);
            if (lines.isEmpty()) continue;
            int[] p = position(id, lines, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
            card(ctx, id, lines, p[0], p[1]);
        }
    }
}
