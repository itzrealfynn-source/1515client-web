package de.nova.client.module;

import de.nova.client.module.modules.*;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {}

    public static void init() {
        // Combat
        MODULES.add(new KillAuraModule());
        MODULES.add(new CrystalAuraModule());
        MODULES.add(new SurroundModule());
        MODULES.add(new AutoTrapModule());
        MODULES.add(new AutoTotemModule());

        // Movement
        MODULES.add(new SprintModule());
        MODULES.add(new SpeedModule());
        MODULES.add(new FlightModule());
        MODULES.add(new BoatFlyModule());
        MODULES.add(new NoFallModule());
        MODULES.add(new VelocityModule());
        MODULES.add(new ScaffoldModule());

        // Render
        MODULES.add(new FullbrightModule());
        MODULES.add(new EntityEspModule());
        MODULES.add(new BlockEspModule());
        MODULES.add(new StorageEspModule());
        MODULES.add(new TracerModule());
        MODULES.add(new NoRenderModule());
        MODULES.add(new CustomSkyModule());

        // World
        MODULES.add(new XRayModule());
        MODULES.add(new ChunkFinderModule());
        MODULES.add(new NukerModule());

        // Player
        MODULES.add(new AutoToolModule());
        MODULES.add(new AutoEatModule());
        MODULES.add(new ObsecModule());

        // Misc
        MODULES.add(new HudModule());
        MODULES.add(new TimerModule());
        MODULES.add(new DiscordModule());
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.getCategory() == c) out.add(m);
        return out;
    }

    /** Einfacher Zugriff fuer andere Module (z. B. HUD fragt, ob Fullbright an ist). */
    public static <T extends Module> T get(Class<T> type) {
        for (Module m : MODULES) if (type.isInstance(m)) return type.cast(m);
        return null;
    }

    public static void tick(Minecraft mc) {
        // Tastenbelegungen auch im Menue pruefen, damit sie sofort greifen
        if (mc.screen == null) for (Module m : MODULES) m.pollKeybind();
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        for (Module m : MODULES) {
            if (m.isEnabled()) m.onTick(mc);
        }
    }

    public static void render(float partialTick) {
        for (Module m : MODULES) {
            if (m.isEnabled()) m.onRender(partialTick);
        }
    }

    public static void disableAll() {
        for (Module m : MODULES) m.setEnabled(false);
    }
}
