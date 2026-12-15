package de.nova.client.gui;

import de.nova.client.auth.AuthManager;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.net.URI;

/**
 * Login-Fenster im Spiel.
 *
 * <p>Nur zwei Felder (Benutzername + Passwort) und zwei Wege:
 * "Anmelden" und "Registrieren" (oeffnet die Webseite, dort geht es per Discord zu novaFynn1515).</p>
 */
public class LoginScreen extends Screen {
    private EditBox userBox;
    private EditBox passBox;
    private String status = "";
    private int statusColor = 0xFFAAAAAA;
    private boolean busy;

    public LoginScreen() {
        super(Component.literal("1515 Client Login"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 46;

        userBox = new EditBox(this.font, cx - 90, y, 180, 20, Component.literal("Benutzername"));
        userBox.setMaxLength(16);
        userBox.setHint(Component.literal("Benutzername"));
        addRenderableWidget(userBox);

        passBox = new EditBox(this.font, cx - 90, y + 26, 180, 20, Component.literal("Passwort"));
        passBox.setMaxLength(100);
        passBox.setHint(Component.literal("Passwort"));
        addRenderableWidget(passBox);

        addRenderableWidget(Button.builder(Component.literal("Anmelden"), b -> submit())
                .bounds(cx - 90, y + 54, 180, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Registrieren (Webseite / Discord)"), b -> openWeb())
                .bounds(cx - 90, y + 78, 180, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Discord (Hilfe / Zugang)"), b -> {
            try {
                ConfirmLinkScreen.confirmLinkNow(this, URI.create(de.nova.client.module.modules.DiscordModule.INVITE), true);
            } catch (Exception ignored) {}
        }).bounds(cx - 90, y + 104, 180, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Ohne Login spielen"), b -> this.onClose())
                .bounds(cx - 90, y + 128, 180, 20).build());

        setInitialFocus(userBox);
    }

    private void openWeb() {
        try {
            ConfirmLinkScreen.confirmLinkNow(this, URI.create(AuthManager.getWebUrl()), true);
        } catch (Exception e) {
            AuthManager.openWeb(AuthManager.getWebUrl(), failed -> {
                status = "Bitte im Browser oeffnen: " + failed;
                statusColor = 0xFFFF7B72;
            });
        }
    }

    private void submit() {
        if (busy) return;
        String u = userBox.getValue().trim();
        String p = passBox.getValue();
        if (u.isEmpty() || p.isEmpty()) {
            status = "Bitte Benutzername und Passwort eingeben.";
            statusColor = 0xFFFF7B72;
            return;
        }
        busy = true;
        status = "Bitte warten ...";
        statusColor = 0xFFAAAAAA;
        AuthManager.login(u, p, (ok, msg) -> {
            busy = false;
            if (ok) {
                Minecraft.getInstance().setScreen(new ClickGuiScreen());
            } else {
                status = msg;
                statusColor = 0xFFFF7B72;
            }
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int y = this.height / 2 - 46;
        // Logo-Kachel mit "1515"
        int accent = de.nova.client.config.ClientConfig.accent(255);
        int ls = 34;
        NovaLogo.drawBig(g, this.font, cx - ls / 2, y - 66, ls, accent);
        drawCentered(g, "1515 CLIENT", cx, y - 26, 0xFFFFFFFF);
        drawCentered(g, "by fynn1515", cx, y - 15, 0xFF8B98A8);
        drawCentered(g, status, cx, y + 158, statusColor);
        drawCentered(g, "Noch kein Account? Schreib fynn1515 auf Discord", cx, y + 176, 0xFF888888);
        drawCentered(g, "oder klick oben auf \"Registrieren\".", cx, y + 188, 0xFF888888);
    }

    private void drawCentered(GuiGraphics g, String text, int cx, int y, int color) {
        g.drawString(this.font, text, cx - this.font.width(text) / 2, y, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
