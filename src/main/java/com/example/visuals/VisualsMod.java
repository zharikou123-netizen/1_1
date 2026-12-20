package com.example.visuals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public class VisualsMod implements ClientModInitializer {
    public static final String MOD_ID = "visualsmod";
    public static final String CLIENT_NAME = "VISUALS";

    // ---- colors (ARGB) ----
    private static final int BG       = 0xC0101418;
    private static final int BORDER   = 0xFF2A323A;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFFA0A8B0;
    private static final int ACCENT   = 0xFF4ADE80; // green
    private static final int BAD      = 0xFFEF4444; // red
    private static final int BAR_BG   = 0xFF1E252B;

    private static float hpAnim = -1f;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "top_bar"),
                (g, dt) -> drawTopBar(g));
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "target_hud"),
                (g, dt) -> drawTargetHud(g));
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "potions"),
                (g, dt) -> drawPotions(g));
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------
    private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BG);
        g.outline(x, y, w, h, BORDER);
    }

    private static boolean hidden(Minecraft mc) {
        return mc.player == null || mc.level == null || mc.options.hideGui;
    }

    private static String time(int ticks) {
        int s = Math.max(0, ticks / 20);
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ------------------------------------------------------------------
    // top bar: [CLIENT | player | FPS]  [server | ping]
    // ------------------------------------------------------------------
    private static void drawTopBar(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc)) return;

        String[] row1 = { CLIENT_NAME, mc.getUser().getName(), mc.getFps() + " FPS" };

        String server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "singleplayer";
        int ping = 0;
        if (mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) ping = info.getLatency();
        }
        String[] row2 = { server, ping + " ms" };

        int y = 4;
        y = drawSegments(g, mc, 4, y, row1) + 3;
        drawSegments(g, mc, 4, y, row2);
    }

    /** draws one rounded-looking bar with " | " separated segments, returns y below it */
    private static int drawSegments(GuiGraphicsExtractor g, Minecraft mc, int x, int y, String[] parts) {
        int padX = 5, gap = 8;
        int h = mc.font.lineHeight + 6;
        int w = padX * 2 + gap * (parts.length - 1);
        for (String p : parts) w += mc.font.width(p);

        panel(g, x, y, w, h);
        int cx = x + padX;
        for (int i = 0; i < parts.length; i++) {
            g.text(mc.font, parts[i], cx, y + 4, i == 0 ? ACCENT : WHITE, false);
            cx += mc.font.width(parts[i]);
            if (i < parts.length - 1) {
                int sepX = cx + gap / 2;
                g.fill(sepX, y + 3, sepX + 1, y + h - 3, BORDER);
                cx += gap;
            }
        }
        return y + h;
    }

    // ------------------------------------------------------------------
    // target HUD: name + HP + bar (shown when looking at a living entity)
    // ------------------------------------------------------------------
    private static void drawTargetHud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc) || !(mc.crosshairPickEntity instanceof LivingEntity t)) {
            hpAnim = -1f;
            return;
        }

        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        if (hpAnim < 0) hpAnim = hp;
        hpAnim += (hp - hpAnim) * 0.15f; // smooth bar
        float frac = Math.max(0f, Math.min(1f, hpAnim / max));

        String name = t.getName().getString();
        String hpText = String.format("HP: %.1f", hp);

        int w = Math.max(110, mc.font.width(name) + 46);
        int h = 36;
        int x = 8;
        int y = g.guiHeight() / 2 - 60;

        panel(g, x, y, w, h);

        // face placeholder (colored square with initial)
        int fx = x + 5, fy = y + 5, fs = 26;
        g.fill(fx, fy, fx + fs, fy + fs, BAR_BG);
        g.outline(fx, fy, fs, fs, BORDER);
        String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        g.text(mc.font, initial, fx + (fs - mc.font.width(initial)) / 2, fy + (fs - mc.font.lineHeight) / 2 + 1, ACCENT, false);

        int tx = fx + fs + 6;
        g.text(mc.font, name, tx, y + 5, WHITE, true);
        g.text(mc.font, hpText, tx, y + 15, GRAY, false);

        int bx = tx, by = y + h - 8, bw = w - (tx - x) - 6, bh = 4;
        g.fill(bx, by, bx + bw, by + bh, BAR_BG);
        int barColor = frac > 0.5f ? ACCENT : (frac > 0.25f ? 0xFFFACC15 : BAD);
        g.fill(bx, by, bx + Math.round(bw * frac), by + bh, barColor);
    }

    // ------------------------------------------------------------------
    // potions panel: name + level on the left, time on the right
    // ------------------------------------------------------------------
    private static void drawPotions(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc)) return;

        List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
        if (effects.isEmpty()) return;
        effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration).reversed());

        int lineH = mc.font.lineHeight + 3;
        int w = 110;
        int h = 16 + effects.size() * lineH + 3;
        int x = 4;
        int y = g.guiHeight() - h - 40;

        panel(g, x, y, w, h);
        g.text(mc.font, "Potions", x + 5, y + 4, WHITE, false);
        g.fill(x + 3, y + 14, x + w - 3, y + 15, BORDER);

        int ry = y + 18;
        for (MobEffectInstance e : effects) {
            String label = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1);
            String t = e.isInfiniteDuration() ? "inf" : time(e.getDuration());
            int color = e.getEffect().value().isBeneficial() ? ACCENT : BAD;

            g.text(mc.font, label, x + 5, ry, color, false);
            g.text(mc.font, t, x + w - 5 - mc.font.width(t), ry, color, false);
            ry += lineH;
        }
    }
}
