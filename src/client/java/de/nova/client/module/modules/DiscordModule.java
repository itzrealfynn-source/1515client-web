package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;

/**
 * Discord-Button im Menue: oeffnet den 1515 Client Discord.
 * Der Link ist ein Platzhalter, bis der Server existiert.
 */
public class DiscordModule extends Module {
    /** Hier spaeter die echte Einladung eintragen. */
    public static final String INVITE = "https://discord.gg/novaclient";

    public DiscordModule() {
        super("Discord", "Discord vom 1515 Client oeffnen", Category.MISC);
    }
}
