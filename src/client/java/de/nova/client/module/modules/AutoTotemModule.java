package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** AutoTotem: legt automatisch einen Totem in die Offhand. */
public class AutoTotemModule extends Module {
    private final NumberSetting delay = addSetting("Verzoegerung (Ticks)", 2, 0, 20, 1);

    private int cooldown;

    public AutoTotemModule() {
        super("AutoTotem", "Totem automatisch in die Offhand", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.gameMode == null) return;
        if (cooldown-- > 0) return;
        if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;

        var inv = p.getInventory();
        int totemSlot = -1;
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) { totemSlot = i; break; }
        }
        if (totemSlot == -1) return;

        int containerId = p.containerMenu.containerId;
        // Offhand-Slot im Inventar-Menue ist 45
        mc.gameMode.handleInventoryMouseClick(containerId, totemSlot < 9 ? totemSlot + 36 : totemSlot, 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
        mc.gameMode.handleInventoryMouseClick(containerId, 45, 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
        mc.gameMode.handleInventoryMouseClick(containerId, totemSlot < 9 ? totemSlot + 36 : totemSlot, 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
        cooldown = delay.getInt();
    }
}
