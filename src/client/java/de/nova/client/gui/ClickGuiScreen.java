package de.nova.client.gui;

import de.nova.client.auth.AuthManager;
import de.nova.client.config.ClientConfig;
import de.nova.client.config.Profiles;
import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.ModuleManager;
import de.nova.client.module.modules.DiscordModule;
import de.nova.client.module.modules.HudModule;
import de.nova.client.module.settings.BoolSetting;
import de.nova.client.module.settings.KeybindSetting;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.module.settings.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 1515 Client - Menue im Look der Referenzbilder:
 * schwebendes Fenster mit Nova-Logo, Tabs oben, Kategorien links,
 * Modul-Karten rechts mit Schalter, Beschreibung und ausklappbaren Einstellungen.
 */
public class ClickGuiScreen extends Screen {
    // ---- Farben ----
    private static final int C_DIM = 0x8C04060C;
    private static final int C_PANEL = 0xD92A2E35;
    private static final int C_PANEL_2 = 0xCC33383F;
    private static final int C_SIDE = 0xCC2A2E35;
    private static final int C_CARD = 0xCC3A3F47;
    private static final int C_CARD_HOVER = 0xE6474D57;
    private static final int C_LINE = 0x33FFFFFF;
    private static final int C_TEXT = 0xFFEAF0F8;
    private static final int C_MUTED = 0xFF7E8A9B;
    private static final int C_MUTED_2 = 0xFF56606E;
    private static final int C_ON = 0xFF7EE787;
    private static final int C_FAV = 0xFFFFD86B;
    private static final int C_BAD = 0xFFFF7B72;

    // ---- Layout ----
    private static final int HEADER_H = 34;
    private static final int FOOTER_H = 22;
    private static final int SIDE_W = 128;
    private static final int CARD_H = 40;
    private static final int CARD_GAP = 6;
    private static final int PAD = 10;

    // ---- Animation ----
    /** 0..1: wie weit das Fenster beim Oeffnen aufgeblendet ist. */
    private float open;
    /** 0..1 pro Tab: sanftes Einblenden beim Wechsel. */
    private final float[] tabAnim = new float[5];
    /** Gedämpfte Mausposition fuer den Akzent-Glow (folgt weich). */
    private float softX, softY;
    private long lastFrame = System.nanoTime();
    /** Hover- und Schalter-Animation je Modul. */
    private final java.util.Map<String, Float> cardHover = new java.util.HashMap<>();
    private final java.util.Map<String, Float> toggleAnim = new java.util.HashMap<>();

    private static final String[] TABS = {"Module", "HUD", "Slots", "Einstellungen", "Discord"};
    private static final int[] PRESETS = {
            0x4DD0E1, 0xFF55FF, 0x7EE787, 0xFFD700, 0xFF5555, 0x9B5DE5, 0xFF8844, 0xFFFFFF
    };

    private static final Set<String> FAVORITES = new HashSet<>();
    private static String search = "";
    private static int scroll;

    /** Angeklickte Flaeche: Modul-Karte (setting == null) oder eine Einstellung. */
    private record Hit(int x, int y, int w, int h, Module module, Setting setting, int action) {
        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private final int[] catY = new int[Category.values().length];
    private final int[] catH = new int[Category.values().length];

    private int tabIndex = 0;
    private Category selected = Category.COMBAT;

    private int px, py, pw, ph, contentX, contentY, contentW, contentH, cols, cardW;
    private Hit draggingSlider;

    public ClickGuiScreen() {
        super(Component.literal("1515 Client - by fynn1515"));
    }

    private int accent() { return ClientConfig.accent(255); }

    private int accentA(int a) { return ClientConfig.accent(a); }

    // ================= Layout =================

    @Override
    protected void init() {
        GradientTexture.ensure();
        hits.clear();

        pw = Math.min(560, this.width - 40);
        ph = Math.min(340, this.height - 40);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        contentX = px + SIDE_W + PAD;
        contentY = py + HEADER_H + 32;
        contentW = pw - SIDE_W - PAD * 2;
        contentH = ph - HEADER_H - FOOTER_H - 32;

        cols = contentW > 400 ? 2 : 1;
        cardW = (contentW - (cols - 1) * CARD_GAP) / cols;
        open = 0f;
        softX = this.width / 2f;
        softY = this.height / 2f;
        lastFrame = System.nanoTime();
    }

    // ================= Zeichnen =================

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hits.clear();
        updateAnim(mouseX, mouseY);

        // Hintergrund: Abdunklung blendet mit ein
        int dimA = (int) (((C_DIM >>> 24) & 0xFF) * open);
        g.fill(0, 0, this.width, this.height, (dimA << 24) | (C_DIM & 0xFFFFFF));

        drawFrame(g);
        drawHeader(g, mouseX, mouseY);

        // Inhalt des aktiven Tabs gleitet leicht nach oben ein
        int slide = (int) ((1f - tabAnim[tabIndex]) * 8);
        g.pose().pushMatrix();
        g.pose().translate(0f, slide);
        switch (tabIndex) {
            case 0 -> drawModulesTab(g, mouseX, mouseY - slide);
            case 1 -> drawHudTab(g, mouseX, mouseY - slide);
            case 2 -> drawSlotsTab(g, mouseX, mouseY - slide);
            case 3 -> drawSettingsTab(g, mouseX, mouseY - slide);
            default -> drawDiscordTab(g, mouseX, mouseY - slide);
        }
        g.pose().popMatrix();

        drawFooter(g);
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Rechnet Oeffnungs-, Tab- und Maus-Animationen weiter. */
    private void updateAnim(int mouseX, int mouseY) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        float speed = Math.min(1f, dt * 9f);          // weich, aber nicht traege
        open = Math.min(1f, open + speed);
        for (int i = 0; i < tabAnim.length; i++) {
            float target = i == tabIndex ? 1f : 0f;
            tabAnim[i] += (target - tabAnim[i]) * Math.min(1f, dt * 14f);
        }
        softX += (mouseX - softX) * Math.min(1f, dt * 12f);
        softY += (mouseY - softY) * Math.min(1f, dt * 12f);
    }

    private void drawFrame(GuiGraphics g) {
        // Fensterflaeche abgerundet (wie Bild 2): kein Streifenmuster, keine harte Kante
        roundFill(g, px, py, pw, ph, 0xD92A2E35);
        roundOutline(g, px, py, pw, ph, 0x1AFFFFFF);
        // feine Akzentlinie ganz oben
        g.fill(px + 12, py + 1, px + pw - 12, py + 2, accentA(150));
    }

    // ---------- abgerundete Flaechen (Maske aus GradientTexture) ----------

    /** Graue, leicht durchsichtige Flaeche (Ecken 2px abgerundet, ohne Textur). */
    private void roundFill(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, color);
        g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, color);
    }

    /** Nur die Kante einer abgerundeten Flaeche. */
    private void roundOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        roundTint(g, x, y, w, h, color);
        roundTint(g, x + 1, y + 1, w - 2, h - 2, 0x00000000);
    }

    private void roundTint(GuiGraphics g, int x, int y, int w, int h, int color) {
        roundFill(g, x, y, w, h, color);
    }

    private void drawHeader(GuiGraphics g, int mouseX, int mouseY) {
        // Logo-Kachel wie auf der Webseite + Wortmarke, sauber auf einer Linie
        int ls = 22;
        int lx = px + 12;
        int ly = py + (HEADER_H - ls) / 2;
        NovaLogo.drawBig(g, this.font, lx, ly, ls, accent());

        int textX = lx + ls + 9;
        int baseY = py + (HEADER_H - 8) / 2;          // Text optisch mittig
        g.drawString(this.font, "1515", textX, baseY, C_TEXT);
        int w1 = this.font.width("1515");
        g.drawString(this.font, " CLIENT", textX + w1, baseY, accent());
        int w2 = this.font.width(" CLIENT");
        g.drawString(this.font, "  V2", textX + w1 + w2, baseY, C_MUTED_2);

        // Tabs: beginnen erst nach der Wortmarke, damit oben nichts kollidiert
        int tx = textX + w1 + w2 + this.font.width("  V2") + 18;
        int ty = py + 9, th = 17;
        for (int i = 0; i < TABS.length; i++) {
            int w = this.font.width(TABS[i]) + 16;
            boolean on = i == tabIndex;
            boolean hover = mouseX >= tx && mouseX < tx + w && mouseY >= ty && mouseY < ty + th;
            if (on) {
                pill(g, tx, ty, w, th, accentA(34));
                g.drawString(this.font, TABS[i], tx + 8, ty + 5, C_TEXT);
                g.fill(tx + 8, ty + th - 1, tx + w - 8, ty + th, accent());
            } else {
                if (hover) pill(g, tx, ty, w, th, 0x14FFFFFF);
                g.drawString(this.font, TABS[i], tx + 8, ty + 5, C_MUTED);
            }
            tx += w + 4;
        }

        // Nutzer-Chip
        String user = AuthManager.isLoggedIn() ? Minecraft.getInstance().getUser().getName() : "offline";
        int uw = this.font.width(user) + 28;
        int ux = px + pw - uw - 10;
        pill(g, ux, py + 9, uw, 17, 0x14FFFFFF);
        g.fill(ux + 8, py + 16, ux + 12, py + 20, AuthManager.isLoggedIn() ? C_ON : C_BAD);
        g.drawString(this.font, user, ux + 17, py + 14, AuthManager.isLoggedIn() ? C_TEXT : C_MUTED);

        g.fill(px + 1, py + HEADER_H, px + pw - 1, py + HEADER_H + 1, C_LINE);
    }

    /** Abgerundete Flaeche (fuer Tabs, Chips) - 2px Radius, aus Zeilen gezeichnet. */
    private void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
    }

    private void drawFooter(GuiGraphics g) {
        int fy = py + ph - FOOTER_H;

        String left = AuthManager.isLoggedIn()
                ? "Angemeldet als " + Minecraft.getInstance().getUser().getName()
                : "Nicht angemeldet";
        g.drawString(this.font, left, px + 10, fy + 7, AuthManager.isLoggedIn() ? C_ON : C_BAD);

        String right = "Rechtsklick = Taste loeschen  -  Rechts-Shift = schliessen";
        g.drawString(this.font, right, px + pw - 10 - this.font.width(right), fy + 7, C_MUTED_2);
    }

    // ---- Tab: Module ----

    private void drawModulesTab(GuiGraphics g, int mouseX, int mouseY) {
        drawSidebar(g, mouseX, mouseY);
        drawSearch(g);

        List<Module> list = filtered();

        g.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
        int y = contentY - scroll;
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = contentX + (i % cols) * (cardW + CARD_GAP);
            if (y + CARD_H > contentY && y < contentY + contentH) {
                drawCard(g, m, x, y, cardW, mouseX, mouseY);
            }
            y += CARD_H + CARD_GAP;
            if (m.isExpanded()) {
                y = drawSettings(g, m, contentX, y, contentW, mouseX, mouseY);
            }
        }
        g.disableScissor();

        if (list.isEmpty()) {
            String empty = "Keine Module gefunden";
            g.drawString(this.font, empty, contentX + (contentW - this.font.width(empty)) / 2,
                    contentY + contentH / 2, C_MUTED_2);
        }

        // Scrollbalken
        int total = 0;
        for (Module m : list) {
            total += CARD_H + CARD_GAP + (m.isExpanded() ? settingsHeight(m) : 0);
        }
        if (total > contentH) {
            int barH = Math.max(20, contentH * contentH / total);
            int maxScroll = Math.max(1, total - contentH);
            int barY = contentY + (int) ((contentH - barH) * Math.min(1f, scroll / (float) maxScroll));
            g.fill(contentX + contentW - 2, contentY, contentX + contentW - 1, contentY + contentH, 0x18FFFFFF);
            g.fill(contentX + contentW - 2, barY, contentX + contentW - 1, barY + barH, accentA(180));
        }
    }

    private int settingsHeight(Module m) {
        int h = 4 + 18;   // + Tastenbelegung
        for (Setting s : m.getSettings()) {
            h += (s instanceof NumberSetting) ? 26 : 18;
        }
        return h;
    }

    private void drawSidebar(GuiGraphics g, int mouseX, int mouseY) {
        int sy = py + HEADER_H + 4;
        int sh = ph - HEADER_H - FOOTER_H - 8;
        roundFill(g, px + 8, sy, SIDE_W - 16, sh, 0xCC2A2E35);
        roundOutline(g, px + 8, sy, SIDE_W - 16, sh, 0x10FFFFFF);

        int y = sy + 8;
        for (Category c : Category.values()) {
            int h = 22;
            boolean on = c == selected;
            boolean hover = mouseX >= px + 6 && mouseX < px + SIDE_W - 6 && mouseY >= y && mouseY < y + h;
            if (on) {
                g.fill(px + 6, y, px + SIDE_W - 6, y + h, accentA(26));
                g.fill(px + 6, y + 2, px + 8, y + h - 2, accent());
            } else if (hover) {
                g.fill(px + 6, y, px + SIDE_W - 6, y + h, 0x12FFFFFF);
            }
            g.drawString(this.font, c.label(), px + 15, y + 7, on ? C_TEXT : C_MUTED);
            String cs = Integer.toString(ModuleManager.byCategory(c).size());
            g.drawString(this.font, cs, px + SIDE_W - 13 - this.font.width(cs), y + 7,
                    on ? accent() : C_MUTED_2);
            catY[c.ordinal()] = y;
            catH[c.ordinal()] = h;
            y += h + 1;
        }

        g.drawString(this.font, "V2 - 1.21.11", px + 12, py + ph - FOOTER_H - 16, C_MUTED_2);
    }

    private void drawSearch(GuiGraphics g) {
        int sy = py + HEADER_H + 7;
        int sx = contentX;
        int sw = contentW - 4;
        roundFill(g, sx, sy, sw, 20, 0xCC3A3F47);
        g.fill(sx, sy, sx + sw, sy + 1, C_LINE);
        // Lupe
        g.fill(sx + 8, sy + 7, sx + 13, sy + 8, C_MUTED_2);
        g.fill(sx + 8, sy + 7, sx + 9, sy + 12, C_MUTED_2);
        g.fill(sx + 12, sy + 11, sx + 13, sy + 12, C_MUTED_2);
        g.fill(sx + 13, sy + 12, sx + 15, sy + 13, C_MUTED_2);

        String text = search.isEmpty() ? "Module suchen ..." : search;
        g.drawString(this.font, text, sx + 19, sy + 6, search.isEmpty() ? C_MUTED_2 : C_TEXT);
        if (!search.isEmpty() && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = sx + 19 + this.font.width(search) + 1;
            g.fill(cx, sy + 5, cx + 1, sy + 15, accent());
        }
    }

    private void drawCard(GuiGraphics g, Module m, int x, int y, int w, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + CARD_H
                && mouseY >= contentY && mouseY < contentY + contentH;
        boolean on = m.isEnabled();
        // Hover weich einblenden statt hart umschalten
        String key = m.getName();
        float hv = cardHover.getOrDefault(key, 0f);
        hv += ((hover ? 1f : 0f) - hv) * 0.35f;
        cardHover.put(key, hv);
        int bg = hover ? C_CARD_HOVER : C_CARD;

        roundFill(g, x, y, w, CARD_H, bg);
        if (on) roundOutline(g, x, y, w, CARD_H, accentA(110));
        else roundOutline(g, x, y, w, CARD_H, 0x14FFFFFF);

        // Status-Punkt
        g.fill(x + 9, y + 10, x + 15, y + 16, on ? accent() : C_MUTED_2);
        if (on) g.fill(x + 11, y + 12, x + 13, y + 14, 0xFFFFFFFF);

        // Name + Beschreibung
        g.drawString(this.font, m.getName(), x + 21, y + 9, on ? C_TEXT : 0xFFC9D3E0);
        g.drawString(this.font, this.font.plainSubstrByWidth(m.getDescription(), w - 34),
                x + 21, y + 22, C_MUTED_2);

        // Favorit
        g.drawString(this.font, "*", x + w - 19, y + 9,
                FAVORITES.contains(m.getName()) ? C_FAV : C_MUTED_2);

        // Schalter
        int tw = 18, th = 9;
        int tx = x + w - 22 - tw - 8, ty = y + 16;
        float tAnim = toggleAnim.getOrDefault(key, on ? 1f : 0f);
        tAnim += ((on ? 1f : 0f) - tAnim) * 0.4f;
        toggleAnim.put(key, tAnim);
        int twFill = (int) (tw * tAnim);
        g.fill(tx, ty, tx + tw, ty + th, 0xFF2A3441);
        if (twFill > 0) g.fill(tx, ty, tx + twFill, ty + th, accent());
        int knob = th - 2;
        int kx = tx + 1 + (int) ((tw - knob - 2) * tAnim);
        g.fill(kx, ty + 1, kx + knob, ty + th - 1, on ? 0xFFFFFFFF : 0xFF8794A6);

        // Pfeil fuer Einstellungen
        if (m.hasSettings()) {
            String arrow = m.isExpanded() ? "v" : ">";
            g.drawString(this.font, arrow, x + w - 10 - this.font.width(arrow), y + 22, C_MUTED_2);
        }

        hits.add(new Hit(x, y, w, CARD_H, m, null, 0));
    }

    private int drawSettings(GuiGraphics g, Module m, int x, int y, int w, int mouseX, int mouseY) {
        int inner = w - 16;

        // --- Tastenbelegung (immer vorhanden) ---
        {
            KeybindSetting kb = m.getKeybind();
            int h = 18;
            boolean hover = mouseX >= x + 8 && mouseX < x + 8 + inner && mouseY >= y && mouseY < y + h;
            g.fill(x + 8, y, x + 8 + inner, y + h, hover ? 0x14FFFFFF : 0x0AFFFFFF);
            g.fill(x + 8, y, x + 9, y + h, accentA(90));
            g.drawString(this.font, "Tastenbelegung", x + 15, y + 5, C_MUTED);

            String v = kb.display();
            int vw = Math.max(16, this.font.width(v) + 10);
            int vx = x + 8 + inner - vw - 6;
            boolean lit = kb.isListening() || (kb.getKey() > 0 && kb.isDown());
            g.fill(vx, y + 2, vx + vw, y + h - 2, lit ? accentA(60) : 0xFF1A2230);
            if (lit) g.fill(vx, y + h - 3, vx + vw, y + h - 2, accent());
            g.drawString(this.font, v, vx + (vw - this.font.width(v)) / 2, y + 5,
                    kb.isListening() ? C_TEXT : (kb.getKey() > 0 ? C_TEXT : C_MUTED_2));
            hits.add(new Hit(x + 8, y, inner, h, m, null, 6));   // 6 = Tastenbelegung
            y += h;
        }

        for (Setting s : m.getSettings()) {
            int h = (s instanceof NumberSetting) ? 26 : 18;
            boolean hover = mouseX >= x + 8 && mouseX < x + 8 + inner && mouseY >= y && mouseY < y + h;
            g.fill(x + 8, y, x + 8 + inner, y + h, hover ? 0x14FFFFFF : 0x0AFFFFFF);
            g.fill(x + 8, y, x + 9, y + h, accentA(90));

            g.drawString(this.font, s.getName(), x + 15,
                    y + (h - 8) / 2 - (s instanceof NumberSetting ? 6 : 0), C_MUTED);

            if (s instanceof NumberSetting n) {
                String v = n.display();
                g.drawString(this.font, v, x + 8 + inner - 8 - this.font.width(v), y + 4, C_TEXT);
                int bx = x + 15, by = y + h - 9, bw = inner - 22;
                g.fill(bx, by, bx + bw, by + 2, 0xFF2A3441);
                int fw = (int) (bw * n.fraction());
                g.fill(bx, by, bx + fw, by + 2, accent());
                g.fill(bx + Math.max(0, fw - 2), by - 2, bx + fw + 2, by + 4, 0xFFFFFFFF);
            } else if (s instanceof BoolSetting b) {
                boolean on = b.get();
                int tw = 16, th = 8;
                int tx = x + 8 + inner - tw - 6, ty = y + (h - th) / 2;
                g.fill(tx, ty, tx + tw, ty + th, on ? accent() : 0xFF2A3441);
                int knob = th - 2;
                int kx = on ? tx + tw - knob - 1 : tx + 1;
                g.fill(kx, ty + 1, kx + knob, ty + th - 1, on ? 0xFFFFFFFF : 0xFF8794A6);
            } else if (s instanceof ModeSetting mo) {
                String v = mo.display();
                int vx = x + 8 + inner - 8 - this.font.width(v);
                g.drawString(this.font, v, vx, y + (h - 8) / 2, accent());
                g.drawString(this.font, "<", vx - 9, y + (h - 8) / 2, C_MUTED_2);
            }
            hits.add(new Hit(x + 8, y, inner, h, m, s, 0));
            y += h;
        }
        return y + 4;
    }

    private List<Module> filtered() {
        List<Module> out = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        for (Module m : ModuleManager.byCategory(selected)) {
            if (!q.isEmpty()) {
                String hay = (m.getName() + " " + m.getDescription()).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            out.add(m);
        }
        return out;
    }

    // ---- Tab: HUD ----

    private void drawHudTab(GuiGraphics g, int mouseX, int mouseY) {
        HudModule hud = ModuleManager.get(HudModule.class);
        int y = contentY;
        g.drawString(this.font, "HUD", contentX, y, C_TEXT);
        g.drawString(this.font, "Was im Spiel angezeigt wird", contentX, y + 12, C_MUTED_2);
        y += 30;

        if (hud == null) return;
        for (Setting s : hud.getSettings()) {
            y = drawSwitchRow(g, s, contentX, y, contentW, mouseX, mouseY);
        }

        y += 8;
        g.drawString(this.font, "Vorschau", contentX, y, C_MUTED);
        y += 14;
        g.fill(contentX, y, contentX + contentW, y + 54, 0x66000000);
        g.drawString(this.font, "1515", contentX + 8, y + 8, accent());
        g.drawString(this.font, " Client", contentX + 8 + this.font.width("1515"), y + 8, C_TEXT);
        String[] lines = {"KillAura", "Flight", "ESP", "CustomSky Nacht"};
        for (int i = 0; i < lines.length; i++) {
            g.drawString(this.font, lines[i], contentX + contentW - 8 - this.font.width(lines[i]),
                    y + 8 + i * 11, C_ON);
        }
    }

    private int drawSwitchRow(GuiGraphics g, Setting s, int x, int y, int w, int mouseX, int mouseY) {
        int h = 22;
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        g.fill(x, y, x + w, y + h, hover ? C_CARD_HOVER : C_CARD);
        g.fill(x, y, x + 2, y + h, accentA(120));
        g.drawString(this.font, s.getName(), x + 12, y + 7, C_TEXT);
        if (s instanceof BoolSetting b) {
            boolean on = b.get();
            int tw = 20, th = 10;
            int tx = x + w - tw - 8, ty = y + 6;
            g.fill(tx, ty, tx + tw, ty + th, on ? accent() : 0xFF2A3441);
            int knob = th - 2;
            int kx = on ? tx + tw - knob - 1 : tx + 1;
            g.fill(kx, ty + 1, kx + knob, ty + th - 1, on ? 0xFFFFFFFF : 0xFF8794A6);
        } else {
            String v = s.display();
            g.drawString(this.font, v, x + w - 8 - this.font.width(v), y + 7, accent());
        }
        hits.add(new Hit(x, y, w, h, ModuleManager.get(HudModule.class), s, 0));
        return y + h + 4;
    }

    // ---- Tab: Einstellungen ----

    // ---- Tab: Slots (Profile) ----

    private void drawSlotsTab(GuiGraphics g, int mouseX, int mouseY) {
        int y = contentY;
        g.drawString(this.font, "Slots", contentX, y, C_TEXT);
        g.drawString(this.font, "Module, Einstellungen und Tastenbelegung speichern", contentX, y + 12, C_MUTED_2);
        y += 30;

        for (int slot = 1; slot <= Profiles.SLOTS; slot++) {
            int h = 34;
            boolean empty = Profiles.isEmpty(slot);
            boolean hover = mouseX >= contentX && mouseX < contentX + contentW && mouseY >= y && mouseY < y + h;
            roundFill(g, contentX, y, contentW, h, hover ? C_CARD_HOVER : C_CARD);
            if (Profiles.startSlot() == slot) roundOutline(g, contentX, y, contentW, h, accentA(160));
            g.fill(contentX + 3, y + 6, contentX + 5, y + h - 6, empty ? 0x33FFFFFF : accentA(160));

            String title = Profiles.name(slot);
            g.drawString(this.font, title, contentX + 12, y + 6, empty ? C_MUTED : C_TEXT);
            String sub = empty ? "leer - noch nichts gespeichert"
                    : Profiles.activeCount(slot) + " Module an  -  " + timeAgo(Profiles.savedAt(slot));
            g.drawString(this.font, sub, contentX + 12, y + 19, C_MUTED_2);

            // Buttons rechts: Speichern / Laden / Start
            int bw = 46, bh = 14;
            int bx = contentX + contentW - 12 - bw * 3 - 8;
            boolean startOn = Profiles.startSlot() == slot;
            smallButton(g, bx, y + 10, bw, bh, "Speichern", mouseX, mouseY, accentA(40));
            smallButton(g, bx + bw + 4, y + 10, bw, bh, "Laden", mouseX, mouseY, empty ? 0x18FFFFFF : 0x22FFFFFF);
            smallButton(g, bx + (bw + 4) * 2, y + 10, bw, bh, startOn ? "Start *" : "Start",
                    mouseX, mouseY, startOn ? accentA(90) : 0x22FFFFFF);

            hits.add(new Hit(contentX, y, contentW, h, null, null, 20 + slot));   // 21..25 = Speichern
            y += h + 4;
        }

        y += 6;
        g.drawString(this.font, "Start: dieser Slot wird beim Anmelden automatisch geladen.", contentX, y, C_MUTED);
        y += 12;
        String cur = Profiles.startSlot() == 0 ? "Start-Slot: aus"
                : "Start-Slot: " + Profiles.name(Profiles.startSlot());
        g.drawString(this.font, cur, contentX, y, Profiles.startSlot() == 0 ? C_MUTED_2 : accent());
        int ax = contentX + this.font.width(cur) + 10;
        smallButton(g, ax, y - 3, 40, 14, "Aus", mouseX, mouseY, 0x22FFFFFF);
        hits.add(new Hit(ax, y - 3, 40, 14, null, null, 26));
    }

    /** Kleiner Knopf mit Hover-Effekt. */
    private void smallButton(GuiGraphics g, int x, int y, int w, int h, String label,
                             int mouseX, int mouseY, int bg) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        roundFill(g, x, y, w, h, hover ? accentA(70) : bg);
        g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 4,
                hover ? C_TEXT : 0xFFE3E9F2);
    }

    /** "vor 3 Min", "vor 2 Std", "gestern" ... */
    private static String timeAgo(long millis) {
        if (millis <= 0) return "nie";
        long s = (System.currentTimeMillis() - millis) / 1000;
        if (s < 60) return "gerade eben";
        if (s < 3600) return "vor " + (s / 60) + " Min";
        if (s < 86400) return "vor " + (s / 3600) + " Std";
        return "vor " + (s / 86400) + " Tagen";
    }

    private void drawSettingsTab(GuiGraphics g, int mouseX, int mouseY) {
        int y = contentY;
        g.drawString(this.font, "Einstellungen", contentX, y, C_TEXT);
        g.drawString(this.font, "Farbe, Sitzung und Verhalten", contentX, y + 12, C_MUTED_2);
        y += 30;

        // Akzentfarbe mit Presets
        int h = 26;
        boolean hover = mouseX >= contentX && mouseX < contentX + contentW && mouseY >= y && mouseY < y + h;
        g.fill(contentX, y, contentX + contentW, y + h, hover ? C_CARD_HOVER : C_CARD);
        g.fill(contentX, y, contentX + 2, y + h, accentA(120));
        g.drawString(this.font, "Akzentfarbe", contentX + 12, y + 9, C_TEXT);
        int sw = 16;
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = contentX + contentW - 12 - (PRESETS.length - i) * (sw + 4);
            g.fill(sx, y + 6, sx + sw, y + 6 + sw - 2, PRESETS[i]);
            if (PRESETS[i] == ClientConfig.getAccent()) g.fill(sx, y + 6, sx + sw, y + 7, 0xFFFFFFFF);
        }
        hits.add(new Hit(contentX, y, contentW, h, null, null, 1));
        y += h + 4;

        y = drawActionRow(g, "Eigene Farbe waehlen", "Farbrad mit Hex-Wert", contentX, y, contentW, mouseX, mouseY, 2);
        y = drawActionRow(g, "Discord oeffnen", "Support, Updates, Zugang", contentX, y, contentW, mouseX, mouseY, 3);
        y = drawActionRow(g, "Abmelden", "Gibt den Zugang fuer andere frei", contentX, y, contentW, mouseX, mouseY, 4);

        y += 8;
        g.drawString(this.font, "Version V2 (2.0.0) - Fabric 1.21.11 - by fynn1515", contentX, y, C_MUTED_2);
    }

    private int drawActionRow(GuiGraphics g, String label, String sub, int x, int y, int w,
                              int mouseX, int mouseY, int action) {
        int h = 24;
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        g.fill(x, y, x + w, y + h, hover ? C_CARD_HOVER : C_CARD);
        g.fill(x, y, x + 2, y + h, accentA(120));
        g.drawString(this.font, label, x + 12, y + 4, C_TEXT);
        g.drawString(this.font, sub, x + 12, y + 14, C_MUTED_2);
        g.drawString(this.font, ">", x + w - 12, y + 8, accent());
        hits.add(new Hit(x, y, w, h, null, null, action));
        return y + h + 4;
    }

    // ---- Tab: Discord ----

    private void drawDiscordTab(GuiGraphics g, int mouseX, int mouseY) {
        int y = contentY;
        g.drawString(this.font, "Discord", contentX, y, C_TEXT);
        g.drawString(this.font, "Community, Support und neue Versionen", contentX, y + 12, C_MUTED_2);
        y += 34;

        int h = 54;
        boolean hover = mouseX >= contentX && mouseX < contentX + contentW && mouseY >= y && mouseY < y + h;
        g.fill(contentX, y, contentX + contentW, y + h, hover ? C_CARD_HOVER : C_CARD);
        g.fill(contentX, y, contentX + 2, y + h, accentA(160));
        g.drawString(this.font, "1515 Client - Discord", contentX + 14, y + 11, C_TEXT);
        g.drawString(this.font, DiscordModule.INVITE, contentX + 14, y + 24, accent());
        g.drawString(this.font, "Klick = im Browser oeffnen", contentX + 14, y + 37, C_MUTED_2);
        hits.add(new Hit(contentX, y, contentW, h, null, null, 5));

        y += h + 10;
        g.drawString(this.font, "Zugang bekommst du per DM an fynn1515 auf Discord.", contentX, y, C_MUTED);
    }

    // ================= Eingaben =================

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int button = event.button();
        if (button == 0 && clickHeader(mx, my)) return true;
        if (button == 0 && clickSidebar(mx, my)) return true;

        for (Hit h : hits) {
            if (!h.inside(mx, my)) continue;

            if (h.module() == null && h.setting() == null) {
                switch (h.action()) {
                    case 1 -> {
                        int sw = 16;
                        for (int i = 0; i < PRESETS.length; i++) {
                            int sx = h.x() + h.w() - 12 - (PRESETS.length - i) * (sw + 4);
                            if (mx >= sx && mx < sx + sw) {
                                ClientConfig.setAccent(PRESETS[i]);
                                return true;
                            }
                        }
                    }
                    case 2 -> Minecraft.getInstance().setScreen(new ColorPickerScreen(this));
                    case 3, 5 -> ConfirmLinkScreen.confirmLinkNow(this, URI.create(DiscordModule.INVITE), true);
                    case 4 -> {
                        AuthManager.logout();
                        Minecraft.getInstance().setScreen(new LoginScreen());
                    }
                    default -> { }
                }
                return true;
            }

            if (h.action() >= 21 && h.action() <= 25) {   // Slots
                int slot = h.action() - 20;
                int bw = 46, bh = 14;
                int bx = h.x() + h.w() - 12 - bw * 3 - 8;
                int by = h.y() + 10;
                if (button == 0) {
                    if (mx >= bx && mx < bx + bw) {                 // Speichern
                        Profiles.save(slot);
                    } else if (mx >= bx + bw + 4 && mx < bx + bw * 2 + 4) {   // Laden
                        Profiles.load(slot);
                    } else if (mx >= bx + (bw + 4) * 2 && mx < bx + (bw + 4) * 2 + bw) {  // Start
                        Profiles.setStartSlot(Profiles.startSlot() == slot ? 0 : slot);
                    }
                } else if (button == 1) {
                    Profiles.load(slot);      // Rechtsklick = laden
                }
                return true;
            }
            if (h.action() == 26) {   // Start-Slot aus
                Profiles.setStartSlot(0);
                return true;
            }
            if (h.action() == 6) {   // Tastenbelegung
                if (button == 0) h.module().getKeybind().startListening();
                else if (button == 1) {
                    h.module().getKeybind().clear();
                    ClientConfig.save();
                }
                return true;
            }
            if (h.setting() != null) {
                Setting s = h.setting();
                if (s instanceof NumberSetting n) {
                    if (button == 0) {
                        draggingSlider = h;
                        setSlider(n, h, mx);
                    } else if (button == 1) {
                        n.setFraction(0.5f);
                    }
                } else if (button == 0) {
                    s.click();
                    ClientConfig.save();
                } else if (button == 1) {
                    s.rightClick();
                    ClientConfig.save();
                }
                return true;
            }

            Module m = h.module();
            int switchX = h.x() + h.w() - 22 - 18 - 8;
            int starX = h.x() + h.w() - 22;
            if (button == 0 && mx >= switchX && mx < switchX + 18) {
                m.toggle();
                ClientConfig.save();
                return true;
            }
            if (button == 0 && mx >= starX - 2) {
                if (!FAVORITES.remove(m.getName())) FAVORITES.add(m.getName());
                return true;
            }
            if (button == 0) {
                if (m.hasSettings()) m.setExpanded(!m.isExpanded());
                else {
                    m.toggle();
                    ClientConfig.save();
                }
                return true;
            }
            if (button == 1) {
                m.toggle();
                ClientConfig.save();
                return true;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void setSlider(NumberSetting n, Hit h, double mx) {
        int bx = h.x() + 7, bw = h.w() - 22;
        n.setFraction((float) ((mx - bx) / (double) bw));
    }

    private boolean clickHeader(double mx, double my) {
        // Startposition genau wie in drawHeader (nach der Wortmarke)
        int ls = 22, lx = px + 12;
        int textX = lx + ls + 9;
        int tx = textX + this.font.width("1515") + this.font.width(" CLIENT") + this.font.width("  V2") + 18;
        int ty = py + 9, th = 17;
        for (int i = 0; i < TABS.length; i++) {
            int w = this.font.width(TABS[i]) + 16;
            if (mx >= tx && mx < tx + w && my >= ty && my < ty + th) {
                tabIndex = i;
                scroll = 0;
                return true;
            }
            tx += w + 4;
        }
        return false;
    }

    private boolean clickSidebar(double mx, double my) {
        for (Category c : Category.values()) {
            int y = catY[c.ordinal()];
            int h = catH[c.ordinal()];
            if (mx >= px + 6 && mx < px + SIDE_W - 6 && my >= y && my < y + h) {
                selected = c;
                scroll = 0;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        if (draggingSlider != null) {
            ClientConfig.save();
            draggingSlider = null;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
        if (draggingSlider != null && draggingSlider.setting() instanceof NumberSetting n) {
            setSlider(n, draggingSlider, event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (mx >= contentX && mx < contentX + contentW && my >= contentY && my < contentY + contentH) {
            scroll = Math.max(0, scroll - (int) (vAmount * 20));
            return true;
        }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        char c = (char) event.codepoint();
        if (c >= 32 && c != 127 && search.length() < 24) {
            search += c;
            scroll = 0;
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int key = event.key();
        // Wartet eine Karte auf eine Taste? Dann diese uebernehmen.
        for (Module m : ModuleManager.all()) {
            KeybindSetting kb = m.getKeybind();
            if (kb.isListening() && kb.accept(key)) {
                ClientConfig.save();
                return true;
            }
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT || key == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
