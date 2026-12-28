package de.sugar.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Farben aus dem SUGAR-Logo und kleine Zeichenhilfen. */
public final class Ui {
    public static final int[] SUGAR = {0xFFEC9E02, 0xFFECB115, 0xFFECC529, 0xFFECD83D, 0xFFECEC50};
    public static final int BG = 0xF0181628;
    public static final int CARD = 0xFF231F38;
    public static final int CARD_HOVER = 0xFF302A48;
    public static final int LINE = 0xFF3A3356;
    public static final int TEXT = 0xFFF4F1E6;
    public static final int MUTED = 0xFF9E9E9E;
    public static final int GREEN = 0xFF6FD66F;
    public static final int RED = 0xFFE8604C;
    public static final int DARK = 0xFF231208;

    private static final Identifier LOGO = Identifier.of("sugarclient", "textures/gui/logo.png");
    private static final int LOGO_W = 484;
    private static final int LOGO_H = 64;

    private Ui() {
    }

    /** Farbe im Verlauf, t von 0 (orange) bis 1 (gelb). */
    public static int gradient(float t) {
        float f = Math.max(0, Math.min(1, t)) * (SUGAR.length - 1);
        int i = Math.min((int) f, SUGAR.length - 2);
        float p = f - i;
        int a = SUGAR[i];
        int b = SUGAR[i + 1];
        int r = Math.round((a >> 16 & 255) * (1 - p) + (b >> 16 & 255) * p);
        int g = Math.round((a >> 8 & 255) * (1 - p) + (b >> 8 & 255) * p);
        int bl = Math.round((a & 255) * (1 - p) + (b & 255) * p);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    /** Vollflaechige Textur, z. B. ein Symbol oder eine Farbe. */
    public static void blit(DrawContext ctx, Identifier id, int x, int y, int w, int h) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h, w, h);
    }

    /** Farbe aus dem SUGAR-Logo, i von 0 bis 4. */
    public static int shade(int i) {
        return SUGAR[Math.max(0, Math.min(SUGAR.length - 1, i))];
    }

    public static void gradientBar(DrawContext ctx, int x, int y, int w, int h) {
        int steps = Math.min(32, Math.max(1, w));
        for (int i = 0; i < steps; i++) {
            ctx.fill(x + w * i / steps, y, x + w * (i + 1) / steps, y + h, gradient(i / (float) steps));
        }
    }

    public static void gradientText(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        for (int i = 0; i < s.length(); i++) {
            String c = s.substring(i, i + 1);
            ctx.drawTextWithShadow(tr, c, x, y, gradient(s.length() < 2 ? 0 : i / (float) (s.length() - 1)));
            x += tr.getWidth(c);
        }
    }

    public static void logo(DrawContext ctx, int x, int y, int height) {
        int width = LOGO_W * height / LOGO_H;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0f, 0f, width, height,
                LOGO_W, LOGO_H, LOGO_W, LOGO_H);
    }

    /** Innerer Bereich einer abgerundeten Flaeche. */
    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
