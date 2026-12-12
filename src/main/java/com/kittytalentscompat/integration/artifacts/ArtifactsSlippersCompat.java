package com.kittytalentscompat.integration.artifacts;

import artifacts.item.wearable.feet.KittySlippersItem;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Artifacts integration (Kitty Slippers): wearing Kitty Slippers delights nearby owned cats,
 * granting them Swiftness I, cozy Regeneration I, heart particles, and periodic bonus bond!
 */
public final class ArtifactsSlippersCompat {
    private ArtifactsSlippersCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(ArtifactsSlippersCompat.class);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 60 != 0) return;
        boolean bondTick = event.getServer().getTickCount() % 600 == 0; // every 30s
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator() || !wearingKittySlippers(player)) continue;
                for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(12.0D),
                        c -> c.isAlive() && player.getUUID().equals(c.getOwnerUUID()) && !c.isIncapacitated())) {
                    if (cat.getTarget() != null) {
                        cat.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0, true, false));
                    }
                    if (cat.getHealth() < cat.getMaxHealth()) {
                        cat.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0, true, false));
                    }
                    if (bondTick) {
                        cat.gainBond("slippers", 1);
                        level.sendParticles(ParticleTypes.HEART, cat.getX(), cat.getY() + 0.65D, cat.getZ(), 2, 0.25D, 0.2D, 0.25D, 0.0D);
                    }
                }
            }
        }
    }

    private static boolean wearingKittySlippers(Player player) {
        if (isSlippers(player.getItemBySlot(EquipmentSlot.FEET))) return true;
        if (ModList.get().isLoaded("curios")) {
            return CuriosCheck.hasSlippers(player);
        }
        return false;
    }

    private static boolean isSlippers(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof KittySlippersItem;
    }

    private static final class CuriosCheck {
        static boolean hasSlippers(Player player) {
            try {
                return CuriosApi.getCuriosInventory(player)
                        .resolve()
                        .map(inv -> inv.findFirstCurio(ArtifactsSlippersCompat::isSlippers).isPresent())
                        .orElse(false);
            } catch (RuntimeException e) {
                return false;
            }
        }
    }
}
