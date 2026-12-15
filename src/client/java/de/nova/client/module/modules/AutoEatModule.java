package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** AutoEat: isst automatisch, wenn der Hunger niedrig ist. */
public class AutoEatModule extends Module {
    private final NumberSetting threshold = addSetting("Ab Hunger", 16, 4, 19, 1);

    public AutoEatModule() {
        super("AutoEat", "Isst automatisch bei niedrigem Hunger", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        if (p.getFoodData().getFoodLevel() > threshold.getInt()) return;
        ItemStack held = p.getMainHandItem();
        if (!isFood(held)) {
            // passendes Essen im Inventar suchen
            var inv = p.getInventory();
            for (int i = 0; i < 9; i++) {
                if (isFood(inv.getItem(i))) {
                    inv.setSelectedSlot(i);
                    break;
                }
            }
            held = p.getMainHandItem();
        }
        if (isFood(held) && p.canEat(false)) {
            mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        }
    }

    private static boolean isFood(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD);
    }
}
