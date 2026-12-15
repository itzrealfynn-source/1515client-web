package de.nova.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.nova.client.auth.AuthManager;
import de.nova.client.gui.ClickGuiScreen;
import de.nova.client.gui.LoginScreen;
import de.nova.client.module.Module;
import de.nova.client.module.ModuleManager;
import de.nova.client.module.modules.HudModule;
import de.nova.client.render.Renderer3D;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class NovaClient implements ClientModInitializer {
    public static final String MOD_ID = "client1515";
    private static KeyMapping guiKey;
    private static KeyMapping loginKey;
    private static KeyMapping logoutKey;

    @Override
    public void onInitializeClient() {
        AuthManager.init();
        de.nova.client.config.Profiles.loadMeta();
        de.nova.client.config.ClientConfig.load();
        ModuleManager.init();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.client1515.gui",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_RSHIFT,
                category
        ));

        loginKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.client1515.login",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_L,
                category
        ));

        logoutKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.client1515.logout",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_END,
                category
        ));

        // Beim Schliessen des Spiels Sitzung freigeben, damit der Zugang sofort frei ist
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            de.nova.client.config.ClientConfig.save(); // Module + Einstellungen sichern
            AuthManager.shutdown();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(AuthManager.isLoggedIn() ? new ClickGuiScreen() : new LoginScreen());
                }
            }

            // Strg + L: Login-Fenster jederzeit oeffnen (auch mitten im Spiel)
            while (loginKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new LoginScreen());
            }

            // Ende-Taste: im Spiel abmelden
            while (logoutKey.consumeClick()) {
                if (AuthManager.isLoggedIn()) {
                    AuthManager.logout();
                    if (client.player != null) {
                        client.player.displayClientMessage(
                                Component.literal("[1515] Abgemeldet - der Zugang ist jetzt wieder frei."), false);
                    }
                    client.setScreen(new LoginScreen());
                }
            }
            AuthManager.tick();

            // Nachricht vom Betreiber (z. B. Hinweis oder Sperre) einmal im Chat anzeigen
            String note = AuthManager.takeMessage();
            if (note != null && client.player != null) {
                client.player.displayClientMessage(Component.literal("[1515] " + note), false);
            }

            if (AuthManager.isLoggedIn()) ModuleManager.tick(client);
            de.nova.client.hud.SpotifyHud.tick();   // im Hintergrund, max. alle 2 s
        });

        WorldRenderEvents.BEFORE_TRANSLUCENT.register(Renderer3D::onWorldRender);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "module_list"),
                NovaClient::renderHud
        );
    }

    private static void renderHud(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        int screenW = g.guiWidth();
        if (mc.options.hideGui || mc.player == null) return;
        // Nur im Spiel, nicht im Hauptmenue
        if (mc.screen != null && !(mc.screen instanceof de.nova.client.gui.ClickGuiScreen)) {
            if (!(mc.screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen)) return;
        }

        var hud = ModuleManager.get(HudModule.class);
        boolean showWatermark = hud == null || hud.showWatermark();
        boolean showList = hud == null || hud.showList();

        if (showWatermark) {
            String title = "1515";
            String ver = " Client";
            String by = "  fynn1515";
            int x = 4, y = 4;
            int accent = de.nova.client.config.ClientConfig.accent(255);
            g.fill(x - 2, y - 2, x + mc.font.width(title + ver + by) + 22, y + 11, 0x90000000);
            de.nova.client.gui.NovaLogo.drawSmall(g, x, y - 1, accent);   // Logo-Kachel wie im Web
            int tx = x + 14;
            g.drawString(mc.font, title, tx, y, accent);
            int w1 = mc.font.width(title);
            g.drawString(mc.font, ver, tx + w1, y, 0xFFFFFFFF);
            g.drawString(mc.font, by, tx + w1 + mc.font.width(ver), y, 0xFF8B98A8);
        }

        boolean showSpotify = hud == null || hud.showSpotify();
        if (showSpotify) renderSpotify(g, screenW);
        if (!showList) return;

        // Modul-Liste rechts oben, alphabetisch, gruen = an
        var active = new java.util.ArrayList<Module>();
        for (Module m : ModuleManager.all()) {
            if (m.isEnabled() && m != hud) active.add(m);
        }
        active.sort(java.util.Comparator.comparing(Module::getName));
        int y = 4;
        for (Module m : active) {
            String info = m.getHudInfo();
            String text = info == null ? m.getName() : m.getName() + " " + info;
            int w = mc.font.width(text);
            int x = screenW - w - 6;
            g.fill(x - 3, y - 1, x + w + 3, y + 10, 0x90000000);
            g.fill(x + w + 1, y - 1, x + w + 3, y + 10, de.nova.client.config.ClientConfig.accent(255));
            g.drawString(mc.font, text, x, y, 0xFF7EE787);
            y += 11;
        }
    }

    /** Spotify-Anzeige unten rechts: Titel, Artist, Fortschritt und Restzeit. */
    private static void renderSpotify(GuiGraphics g, int screenW) {
        Minecraft mc = Minecraft.getInstance();
        var t = de.nova.client.hud.SpotifyHud.track();
        if (!t.valid()) return;

        int accent = de.nova.client.config.ClientConfig.accent(255);
        int w = 150, h = 34;
        int x = screenW - w - 6;
        int y = g.guiHeight() - h - 6;

        // Karte
        g.fill(x, y, x + w, y + h, 0xC0121519);
        g.fill(x, y, x + 2, y + h, accent);

        // Noten-Symbol (klein, aus Flaechen)
        g.fill(x + 8, y + 8, x + 10, y + 15, accent);
        g.fill(x + 10, y + 8, x + 15, y + 10, accent);
        g.fill(x + 12, y + 15, x + 15, y + 17, accent);

        String title = mc.font.plainSubstrByWidth(t.title(), w - 34);
        String artist = mc.font.plainSubstrByWidth(t.artist(), w - 34);
        g.drawString(mc.font, title, x + 20, y + 5, 0xFFFFFFFF);
        g.drawString(mc.font, artist, x + 20, y + 15, 0xFF8B98A8);

        // Fortschritt
        int bx = x + 8, bw = w - 16, by = y + 25;
        g.fill(bx, by, bx + bw, by + 2, 0x40FFFFFF);
        long len = Math.max(1, t.lengthMs());
        float f = Math.max(0f, Math.min(1f, t.positionMs() / (float) len));
        g.fill(bx, by, bx + (int) (bw * f), by + 2, accent);

        // Zeiten: links gehoert, rechts Rest
        String now = de.nova.client.hud.SpotifyHud.time(t.positionMs());
        String rest = "-" + de.nova.client.hud.SpotifyHud.time(Math.max(0, len - t.positionMs()));
        g.drawString(mc.font, now, bx, by + 4, 0xFF7E8A9B);
        g.drawString(mc.font, rest, bx + bw - mc.font.width(rest), by + 4, 0xFF7E8A9B);
    }
}
