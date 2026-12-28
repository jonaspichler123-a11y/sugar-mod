package de.sugar.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Hud {
    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(SugarClient.ID, "hud"),
                (g, delta) -> render(g));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            if (!SugarClient.config.crosshair) {
                vanilla.render(g, delta);
                return;
            }
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
            g.fill(x - 5, y, x - 1, y + 1, SugarScreen.YELLOW);
            g.fill(x + 2, y, x + 6, y + 1, SugarScreen.YELLOW);
            g.fill(x, y - 5, x + 1, y - 1, SugarScreen.YELLOW);
            g.fill(x, y + 2, x + 1, y + 6, SugarScreen.YELLOW);
        });
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = SugarClient.config;
        int y = 6;

        if (c.fps) y = line(g, "FPS " + mc.getFps(), y);
        // Bei aktivem Anti-Leak keine Koordinaten anzeigen
        if (c.coords && !Packs.isAntiLeak()) {
            var p = mc.player.blockPosition();
            y = line(g, "XYZ " + p.getX() + " " + p.getY() + " " + p.getZ(), y);
        }
        if (c.totemCounter) {
            int totems = 0;
            var inventory = mc.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(Items.TOTEM_OF_UNDYING)) totems += stack.getCount();
            }
            g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), 6, y);
            g.drawString(mc.font, "x " + totems, 26, y + 4, SugarScreen.YELLOW, true);
            y += 20;
        }
        if (c.armorWarning) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                ItemStack stack = mc.player.getItemBySlot(slot);
                if (!stack.isDamageableItem()) continue;
                int left = stack.getMaxDamage() - stack.getDamageValue();
                if (left * 100 / stack.getMaxDamage() < 15) {
                    g.renderItem(stack, 6, y);
                    g.drawString(mc.font, "Fast kaputt: " + left, 26, y + 4, 0xFFFF5555, true);
                    y += 20;
                }
            }
        }
    }

    private static int line(GuiGraphics g, String text, int y) {
        g.drawString(Minecraft.getInstance().font, text, 6, y, SugarScreen.YELLOW, true);
        return y + 11;
    }
}
