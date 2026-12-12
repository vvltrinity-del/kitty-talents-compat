package com.kittytalentscompat.integration.ammobox;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.config.CompatConfig;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * TaCZ + Applied Ammo Box + Curios for Ammo Box:
 * Nearby gun-armed Talented Cats automatically resupply their ammo pouch from their owner's
 * Curios Ammo Box, inventory Ammo Box, or linked AE2 Wireless Ammo Box (even pulling each cat's
 * specific gun caliber straight from the linked ME Network!).
 */
public final class AmmoBoxCompat {
    private static boolean curiosLoaded;
    private static boolean appliedAmmoBoxLoaded;

    private AmmoBoxCompat() {}

    public static void init() {
        curiosLoaded = ModList.get().isLoaded("curios");
        appliedAmmoBoxLoaded = ModList.get().isLoaded("applied_ammo_box");
        MinecraftForge.EVENT_BUS.register(AmmoBoxCompat.class);
    }

    @SubscribeEvent
    public static void onCatTick(LivingEvent.LivingTickEvent event) {
        if (!CompatConfig.COMMON.enableAmmoBoxResupply.get()) return;
        if (!(event.getEntity() instanceof TalentedCat cat)) return;
        if (cat.level().isClientSide || !cat.isTame() || !cat.isAlive()) return;
        if (((cat.tickCount + cat.getId()) % 20) != 0) return;
        if (!cat.hasEquippedGun()) return;

        if (!(cat.getOwner() instanceof ServerPlayer owner) || !owner.isAlive()) return;
        if (owner.level() != cat.level()) return;

        int range = CompatConfig.COMMON.ammoBoxResupplyRange.get();
        if (owner.distanceToSqr(cat) > (double) range * (double) range) return;

        ItemStack gun = cat.getEquippedWeapon();
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) return;

        Optional<CommonGunIndex> optIndex = TimelessAPI.getCommonGunIndex(iGun.getGunId(gun));
        if (optIndex.isEmpty() || optIndex.get().getGunData() == null) return;

        ResourceLocation neededAmmoId = optIndex.get().getGunData().getAmmoId();
        if (neededAmmoId == null) return;

        int magSize = Math.max(1, optIndex.get().getGunData().getAmmoAmount());
        int targetReserve = Math.min(64, Math.max(magSize * 2, 16));
        SimpleContainer pouch = cat.getAmmoPouch();

        int currentPouchAmmo = countMatchingAmmoInPouch(pouch, gun, neededAmmoId);
        if (currentPouchAmmo >= magSize) return; // Still has at least one full reload ready.

        int want = targetReserve - currentPouchAmmo;
        if (want <= 0) return;

        ItemStack sample = AmmoItemBuilder.create().setId(neededAmmoId).setCount(1).build();
        if (sample.isEmpty()) return;
        int space = availablePouchSpace(pouch, sample);
        if (space <= 0) return;
        want = Math.min(want, space);

        List<ItemStack> boxes = collectOwnerAmmoBoxes(owner);
        if (boxes.isEmpty()) return;

        int totalPulled = 0;
        for (ItemStack boxStack : boxes) {
            if (want <= 0) break;
            int pulled = extractFromBox(owner, boxStack, neededAmmoId, want);
            if (pulled <= 0) continue;

            int inserted = insertIntoPouch(pouch, neededAmmoId, pulled);
            int leftover = pulled - inserted;
            if (leftover > 0) {
                refundToBox(owner, boxStack, neededAmmoId, leftover);
            }
            totalPulled += inserted;
            want -= inserted;
        }

        if (totalPulled > 0) {
            cat.playSound(SoundEvents.ARMOR_EQUIP_IRON, 0.35F, 1.55F);
        }
    }

    private static List<ItemStack> collectOwnerAmmoBoxes(ServerPlayer owner) {
        List<ItemStack> boxes = new ArrayList<>();
        // 1. Check Curios slots first (supports curios_for_ammo_box AND applied_ammo_box worn in Curios!)
        if (curiosLoaded) {
            CuriosAmmoBoxLookup.collect(owner, boxes);
        }
        // 2. Check owner's offhand and main inventory
        ItemStack offhand = owner.getOffhandItem();
        if (isAmmoBox(offhand)) boxes.add(offhand);
        for (ItemStack stack : owner.getInventory().items) {
            if (isAmmoBox(stack)) boxes.add(stack);
        }
        return boxes;
    }

    private static boolean isAmmoBox(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IAmmoBox;
    }

    private static int extractFromBox(ServerPlayer owner, ItemStack boxStack, ResourceLocation ammoId, int want) {
        if (appliedAmmoBoxLoaded && AppliedAmmoBoxBridge.isWirelessAmmoBox(boxStack)) {
            return AppliedAmmoBoxBridge.extractAmmo(owner, boxStack, ammoId, want);
        }
        if (!(boxStack.getItem() instanceof IAmmoBox box)) return 0;

        if (box.isAllTypeCreative(boxStack)
                || (box.isCreative(boxStack) && ammoId.equals(box.getAmmoId(boxStack)))) {
            return want;
        }
        if (!ammoId.equals(box.getAmmoId(boxStack))) return 0;

        int stored = box.getAmmoCount(boxStack);
        if (stored <= 0) return 0;
        int take = Math.min(want, stored);
        box.setAmmoCount(boxStack, stored - take);
        return take;
    }

    private static void refundToBox(ServerPlayer owner, ItemStack boxStack, ResourceLocation ammoId, int amount) {
        if (amount <= 0) return;
        if (appliedAmmoBoxLoaded && AppliedAmmoBoxBridge.isWirelessAmmoBox(boxStack)) {
            AppliedAmmoBoxBridge.refundAmmo(owner, boxStack, ammoId, amount);
            return;
        }
        if (boxStack.getItem() instanceof IAmmoBox box) {
            if (box.isAllTypeCreative(boxStack) || box.isCreative(boxStack)) return;
            box.setAmmoCount(boxStack, box.getAmmoCount(boxStack) + amount);
        }
    }

    private static int countMatchingAmmoInPouch(SimpleContainer pouch, ItemStack gun, ResourceLocation ammoId) {
        int total = 0;
        for (int i = 0; i < pouch.getContainerSize(); i++) {
            ItemStack s = pouch.getItem(i);
            if (s.isEmpty()) continue;
            IAmmo iAmmo = IAmmo.getIAmmoOrNull(s);
            if (iAmmo != null && ammoId.equals(iAmmo.getAmmoId(s))) {
                total += s.getCount();
            } else if (s.getItem() instanceof IAmmoBox box && box.isAmmoBoxOfGun(gun, s)) {
                if (box.isCreative(s) || box.isAllTypeCreative(s)) return 9999;
                total += box.getAmmoCount(s);
            }
        }
        return total;
    }

    private static int availablePouchSpace(SimpleContainer pouch, ItemStack sample) {
        int maxStack = Math.min(sample.getMaxStackSize(), pouch.getMaxStackSize());
        int space = 0;
        for (int i = 0; i < pouch.getContainerSize(); i++) {
            ItemStack s = pouch.getItem(i);
            if (s.isEmpty()) {
                space += maxStack;
            } else if (ItemStack.isSameItemSameTags(s, sample) && s.getCount() < maxStack) {
                space += (maxStack - s.getCount());
            }
        }
        return space;
    }

    private static int insertIntoPouch(SimpleContainer pouch, ResourceLocation ammoId, int amount) {
        int remaining = amount;
        ItemStack template = AmmoItemBuilder.create().setId(ammoId).setCount(1).build();
        int maxStack = Math.min(template.getMaxStackSize(), pouch.getMaxStackSize());

        // First merge into existing stacks
        for (int i = 0; i < pouch.getContainerSize() && remaining > 0; i++) {
            ItemStack s = pouch.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameTags(s, template) && s.getCount() < maxStack) {
                int add = Math.min(remaining, maxStack - s.getCount());
                s.grow(add);
                remaining -= add;
            }
        }
        // Then fill empty slots
        for (int i = 0; i < pouch.getContainerSize() && remaining > 0; i++) {
            if (pouch.getItem(i).isEmpty()) {
                int add = Math.min(remaining, maxStack);
                ItemStack toPlace = AmmoItemBuilder.create().setId(ammoId).setCount(add).build();
                pouch.setItem(i, toPlace);
                remaining -= add;
            }
        }
        if (remaining < amount) {
            pouch.setChanged();
        }
        return amount - remaining;
    }

    /** Isolated inner helper so Curios classes are only loaded when Curios is installed. */
    private static final class CuriosAmmoBoxLookup {
        static void collect(ServerPlayer owner, List<ItemStack> out) {
            CuriosApi.getCuriosInventory(owner).ifPresent(inv -> {
                var equipped = inv.getEquippedCurios();
                for (int i = 0; i < equipped.getSlots(); i++) {
                    ItemStack s = equipped.getStackInSlot(i);
                    if (!s.isEmpty() && s.getItem() instanceof IAmmoBox) {
                        out.add(s);
                    }
                }
            });
        }
    }
}
