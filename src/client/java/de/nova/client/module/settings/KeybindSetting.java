package de.nova.client.module.settings;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Tastenbelegung: ein einzelner Key, der ein Modul ein-/ausschaltet.
 * Gespeichert wird der GLFW-Keycode (z. B. 82 = R); 0 heisst "keine Taste".
 */
public class KeybindSetting extends Setting {
    private int key;
    /** GUI: wartet gerade auf einen Tastendruck? */
    private boolean listening;

    public KeybindSetting(String name, int defaultKey) {
        super(name);
        this.key = defaultKey;
    }

    public int getKey() { return key; }

    public void setKey(int key) {
        this.key = key;
        this.listening = false;
    }

    public void clear() { setKey(0); }

    public boolean isListening() { return listening; }

    public void startListening() { listening = true; }

    /** Nimmt einen Tastendruck an, wenn gerade gewartet wird. */
    public boolean accept(int keyCode) {
        if (!listening) return false;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            listening = false;
            return true;
        }
        setKey(keyCode);
        return true;
    }

    public static String nameOf(int key) {
        if (key <= 0) return "-";
        try {
            return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString().toUpperCase(java.util.Locale.ROOT);
        } catch (Exception e) {
            return GLFW.glfwGetKeyName(key, 0) == null ? "Taste " + key
                    : GLFW.glfwGetKeyName(key, 0).toUpperCase(java.util.Locale.ROOT);
        }
    }

    /** Ist die Taste gerade gedrueckt? (fuer das Abfragen im Tick) */
    public boolean isDown() {
        if (key <= 0) return false;
        long win = Minecraft.getInstance().getWindow().handle();
        return GLFW.glfwGetKey(win, key) == GLFW.GLFW_PRESS;
    }

    @Override
    public String display() { return listening ? "..." : nameOf(key); }

    /** Linksklick: Belegung aendern. */
    @Override
    public void click() { startListening(); }

    /** Rechtsklick: Belegung loeschen. */
    @Override
    public void rightClick() { clear(); }
}
