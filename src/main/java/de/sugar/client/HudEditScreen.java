package de.sugar.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Karten mit der Maus verschieben. */
public class HudEditScreen extends Screen {
    private String dragging;
    private double offX;
    private double offY;

    public HudEditScreen() {
        super(Text.literal("HUD-Editor"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x90181628);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        boolean any = false;
        for (String id : Hud.IDS) {
            if (!Hud.enabled(id)) continue;
            any = true;
            List<String> lines = Hud.lines(id, true);
            int[] p = Hud.position(id, lines, width, height);
            Hud.card(ctx, id, lines, p[0], p[1]);
            if (Ui.inside(mouseX, mouseY, p[0], p[1], Hud.width(lines), Hud.height(lines))) {
                ctx.drawStrokedRectangle(p[0], p[1], Hud.width(lines), Hud.height(lines), Ui.SUGAR[2]);
            }
        }
        String hint = any ? "Karten ziehen, Esc speichert" : "Schalte zuerst im Menü eine HUD-Karte ein";
        ctx.drawTextWithShadow(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, height - 20, Ui.TEXT);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int i = Hud.IDS.length - 1; i >= 0; i--) {
            String id = Hud.IDS[i];
            if (!Hud.enabled(id)) continue;
            List<String> lines = Hud.lines(id, true);
            int[] p = Hud.position(id, lines, width, height);
            if (Ui.inside(click.x(), click.y(), p[0], p[1], Hud.width(lines), Hud.height(lines))) {
                dragging = id;
                offX = click.x() - p[0];
                offY = click.y() - p[1];
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (dragging == null) return super.mouseDragged(click, deltaX, deltaY);
        SugarClient.config.hud.put(dragging,
                new int[]{(int) Math.round(click.x() - offX), (int) Math.round(click.y() - offY)});
        SugarClient.config.hud.put(dragging, Hud.position(dragging, Hud.lines(dragging, true), width, height));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        SugarClient.config.save();
        client.setScreen(new SugarScreen());
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
