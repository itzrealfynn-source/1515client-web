package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.BoolSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * CrystalAura: stellt Endkristalle neben Gegner und sprengt sie.
 *
 * <p>Bewusst als "fairer" Auto-Crystal: nur in Reichweite, mit einstellbarer
 * Verzoegerung, und ohne die Ziel-Auswahl zu verstecken. Auf oeffentlichen
 * Servern ist das ein Bann-Grund.</p>
 */
public class CrystalAuraModule extends Module {
    private final NumberSetting range = addSetting("Reichweite", 4.5, 2.0, 6.0, 0.1);
    private final NumberSetting delay = addSetting("Verzoegerung (Ticks)", 3, 0, 20, 1);
    private final BoolSetting autoPlace = addBool("Kristalle setzen", true);
    private final BoolSetting autoBreak = addBool("Kristalle sprengen", true);
    private final BoolSetting render = addBool("Boxen zeichnen", true);

    private int cooldown;
    private BlockPos lastPlace;

    public CrystalAuraModule() {
        super("CrystalAura", "Endkristalle gegen Gegner (Crystal PvP)", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        lastPlace = null;
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        if (cooldown-- > 0) return;

        LivingEntity target = findTarget(mc);
        if (target == null) return;

        if (autoBreak.get()) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (!(e instanceof EndCrystal crystal)) continue;
                if (p.distanceTo(crystal) > range.get() + 1.0) continue;
                // Nur Kristalle sprengen, die dem Ziel gefaehrlich sind
                if (crystal.distanceTo(target) > 6.0) continue;
                mc.gameMode.attack(p, crystal);
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                cooldown = delay.getInt();
                return;
            }
        }

        if (autoPlace.get() && p.getMainHandItem().is(Items.END_CRYSTAL) || autoPlace.get() && p.getOffhandItem().is(Items.END_CRYSTAL)) {
            BlockPos pos = findPlacePos(mc, target);
            if (pos != null) {
                var hit = new net.minecraft.world.phys.BlockHitResult(
                        Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
                mc.gameMode.useItemOn(p, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                lastPlace = pos;
                cooldown = delay.getInt();
            }
        }
    }

    private LivingEntity findTarget(Minecraft mc) {
        LivingEntity best = null;
        double bestD = range.get() + 2.0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Player other) || other == mc.player) continue;
            double d = mc.player.distanceTo(other);
            if (d < bestD) {
                bestD = d;
                best = other;
            }
        }
        return best;
    }

    private BlockPos findPlacePos(Minecraft mc, LivingEntity target) {
        BlockPos base = target.blockPosition();
        BlockPos[] candidates = {
                base.offset(1, 0, 0), base.offset(-1, 0, 0), base.offset(0, 0, 1), base.offset(0, 0, -1),
                base.offset(1, 1, 0), base.offset(-1, 1, 0), base.offset(0, 1, 1), base.offset(0, 1, -1)
        };
        for (BlockPos pos : candidates) {
            if (mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get()) continue;
            var below = mc.level.getBlockState(pos.below());
            var at = mc.level.getBlockState(pos);
            if (!at.isAir() && !at.canBeReplaced()) continue;
            if (!below.is(Blocks.OBSIDIAN) && !below.is(Blocks.BEDROCK)) continue;
            if (pos.equals(lastPlace)) continue;
            return pos;
        }
        return null;
    }

    @Override
    public void onRender(float partialTick) {
        if (!render.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof EndCrystal crystal)) continue;
            if (mc.player == null || mc.player.distanceTo(crystal) > range.get() + 4) continue;
            Renderer3D.box(new AABB(crystal.blockPosition()).inflate(0.4), 0xFF55FF, 200);
        }
    }

    @Override
    public String getHudInfo() {
        return null;
    }
}
