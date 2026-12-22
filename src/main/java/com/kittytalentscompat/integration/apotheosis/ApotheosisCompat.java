package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.network.CompatNetwork;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * Apotheosis 5.3 ("Apothecats" + Apothecat Forge Menu):
 * <ul>
 *   <li><b>Right-click</b> your cat with an Apotheosis rarity material (Common..Mythic / Godforged Pearl):
 *       ascends or rerolls the <b>cat itself</b> into an Apothecat with that rarity, a folklore/combat Archetype,
 *       cat-native ApothicAttributes + feline affixes, colored nameplate, and Mythic signature trait.</li>
 *   <li><b>Sneak + Right-click</b> your cat with any Apotheosis rarity material:
 *       opens the dedicated <b>Apothecat Forge Menu</b> where you can inspect the cat's Apothic stats, reroll
 *       the cat, roll any individual slot (Weapon, Tool, Helmet, Chestplate, Leggings, Boots), or
 *       <b>Reforge All Equipped Gear</b> in one click using the needed stack of rarity materials.</li>
 * </ul>
 */
public final class ApotheosisCompat {
    private ApotheosisCompat() {}

    public static void init() {
        ApothecatEngine.init();
        NeoForge.EVENT_BUS.register(ApotheosisCompat.class);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof TalentedCat cat)) return;
        Player player = event.getEntity();
        if (!cat.isOwnedBy(player)) return;
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || !RarityRegistry.isMaterial(held.getItem())) return;
        DynamicHolder<LootRarity> holder = RarityRegistry.getMaterialRarity(held.getItem());
        if (holder == null || !holder.isBound()) return;

        if (!cat.level().isClientSide && player instanceof ServerPlayer sp) {
            if (player.isShiftKeyDown()) {
                // Sneak + right-click opens the dedicated Kitty Talents Apothecat Forge Menu!
                sendForgeScreen(sp, cat, held.getItem(), holder.get());
            } else {
                // Normal right-click ascends/rerolls the cat itself!
                ascendCatWithMaterial(sp, cat, held.getItem(), holder.get(), true);
            }
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(cat.level().isClientSide));
        event.setCanceled(true);
    }

    /** Server-side handler for buttons clicked inside the Apothecat Forge Menu. */
    public static void handleForgeAction(ServerPlayer player, CompatNetwork.ForgeActionPacket pkt) {
        if (!(player.level().getEntity(pkt.catId) instanceof TalentedCat cat)) return;
        if (!cat.isAlive() || !cat.isOwnedBy(player)) return;
        if (cat.distanceToSqr(player) > 144.0D) return;
        Item matItem = pkt.materialTemplate.getItem();
        if (!RarityRegistry.isMaterial(matItem)) return;
        DynamicHolder<LootRarity> holder = RarityRegistry.getMaterialRarity(matItem);
        if (holder == null || !holder.isBound()) return;
        LootRarity rarity = holder.get();

        switch (pkt.action) {
            case CompatNetwork.ForgeActionPacket.ACTION_ASCEND_CAT ->
                    ascendCatWithMaterial(player, cat, matItem, rarity, true);
            case CompatNetwork.ForgeActionPacket.ACTION_REFORGE_SLOT -> {
                if (pkt.slotIndex >= 0 && pkt.slotIndex < 6) {
                    reforgeSingleSlot(player, cat, pkt.slotIndex, matItem, rarity);
                }
            }
            case CompatNetwork.ForgeActionPacket.ACTION_REFORGE_ALL ->
                    reforgeAllGear(player, cat, matItem, rarity);
            default -> {}
        }

        // Refresh the open menu immediately with updated cat/gear/material counts
        sendForgeScreen(player, cat, matItem, rarity);
    }

    private static void ascendCatWithMaterial(ServerPlayer player, TalentedCat cat, Item matItem, LootRarity rarity, boolean announce) {
        if (!consumeMaterials(player, matItem, 1)) return;
        String rarityId = RarityRegistry.INSTANCE.getKey(rarity).toString();
        ApothecatData.Tier tier = ApothecatData.Tier.fromRarityId(rarityId);
        int rgb = rarity.color().getValue();
        String rName = rarity.toComponent().getString();
        ApothecatData.Profile profile = ApothecatData.roll(cat, tier, rgb, rName, null, ApothecatEngine.hasApothicAttrs(), cat.getRandom());
        ApothecatEngine.applyProfile(cat, profile, true);

        cat.playSound(profile.isMythic() ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ENCHANTMENT_TABLE_USE,
                0.9F, profile.isMythic() ? 1.15F : 1.25F);
        if (announce) {
            String breed = cat.getCatVariant() != null ? cat.getCatVariant().getDisplayName() : "Cat";
            player.sendSystemMessage(Component.translatable("message.kittytalentscompat.apothecat_ascended",
                    cat.getName().getString(), profile.rarityName(), profile.archetype().displayName, breed)
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
            for (var e : profile.affixes().entrySet()) {
                player.sendSystemMessage(ApothecatData.formatAffixLine(e.getKey(), e.getValue()));
            }
            if (profile.isMythic()) {
                player.sendSystemMessage(Component.literal("  ✦ " + profile.archetype().mythicTraitDesc).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private static void reforgeSingleSlot(ServerPlayer player, TalentedCat cat, int slot, Item matItem, LootRarity rarity) {
        ItemStack current = getGearSlot(cat, slot);
        if (!affixable(current)) return;
        if (!consumeMaterials(player, matItem, 1)) return;
        ItemStack rolled = LootController.createLootItem(current.copy(), rarity, GenContext.forPlayer(cat.getRandom(), player));
        setGearSlot(cat, slot, rolled);
        cat.syncEquipment();
        cat.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.85F, 1.2F);
    }

    /** Rolls EVERY affixable equipped item (weapon, tool, and all 4 armor pieces) using the needed stack of rarity materials. */
    private static void reforgeAllGear(ServerPlayer player, TalentedCat cat, Item matItem, LootRarity rarity) {
        int rolledCount = 0;
        for (int slot = 0; slot < 6; slot++) {
            ItemStack current = getGearSlot(cat, slot);
            if (!affixable(current)) continue;
            if (!consumeMaterials(player, matItem, 1)) break;
            ItemStack rolled = LootController.createLootItem(current.copy(), rarity, GenContext.forPlayer(cat.getRandom(), player));
            setGearSlot(cat, slot, rolled);
            rolledCount++;
        }
        if (rolledCount > 0) {
            cat.syncEquipment();
            cat.playSound(SoundEvents.ANVIL_USE, 0.75F, 1.3F);
            cat.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.85F, 1.15F);
            int rgb = rarity.color().getValue();
            player.sendSystemMessage(Component.translatable("message.kittytalentscompat.apothecat_reforged_all",
                    rolledCount, cat.getName().getString(), rarity.toComponent().getString())
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
        }
    }

    public static void sendForgeScreen(ServerPlayer player, TalentedCat cat, Item matItem, LootRarity rarity) {
        ApothecatData.Profile profile = ApothecatData.get(cat);
        CompoundTag profileTag = profile != null ? profile.toTag() : new CompoundTag();
        String breed = cat.getCatVariant() != null ? cat.getCatVariant().getDisplayName() : "Cat";
        int count = countMaterials(player, matItem);

        ItemStack[] gear = new ItemStack[6];
        String[] gRar = new String[6];
        int[] gRgb = new int[6];
        boolean[] gAff = new boolean[6];
        for (int i = 0; i < 6; i++) {
            ItemStack s = getGearSlot(cat, i);
            gear[i] = s.copy();
            gAff[i] = affixable(s);
            if (!s.isEmpty()) {
                DynamicHolder<LootRarity> r = AffixHelper.getRarity(s);
                if (r != null && r.isBound()) {
                    gRar[i] = r.get().toComponent().getString();
                    gRgb[i] = r.get().color().getValue();
                } else {
                    gRar[i] = "";
                    gRgb[i] = 0x888888;
                }
            } else {
                gRar[i] = "";
                gRgb[i] = 0x666666;
            }
        }

        CompatNetwork.sendToPlayer(player, new CompatNetwork.OpenForgePacket(
                cat.getId(), cat.getName().getString(), breed, profileTag,
                new ItemStack(matItem), count, rarity.toComponent().getString(), rarity.color().getValue(),
                player.getAbilities().instabuild, gear, gRar, gRgb, gAff));
    }

    /** Slots: 0=Weapon, 1=Tool, 2=Head, 3=Chest, 4=Legs, 5=Feet. */
    private static ItemStack getGearSlot(TalentedCat cat, int slot) {
        return switch (slot) {
            case 0 -> cat.getEquippedWeapon();
            case 1 -> cat.getEquippedTool();
            case 2 -> cat.getArmorSlotItem(1);
            case 3 -> cat.getArmorSlotItem(2);
            case 4 -> cat.getArmorSlotItem(3);
            case 5 -> cat.getArmorSlotItem(4);
            default -> ItemStack.EMPTY;
        };
    }

    private static void setGearSlot(TalentedCat cat, int slot, ItemStack stack) {
        switch (slot) {
            case 0 -> cat.setEquippedWeapon(stack);
            case 1 -> cat.setEquippedTool(stack);
            case 2 -> cat.setArmorSlotItem(1, stack);
            case 3 -> cat.setArmorSlotItem(2, stack);
            case 4 -> cat.setArmorSlotItem(3, stack);
            case 5 -> cat.setArmorSlotItem(4, stack);
            default -> {}
        }
    }

    private static boolean affixable(ItemStack stack) {
        return !stack.isEmpty() && !LootCategory.forItem(stack).isNone();
    }

    private static int countMaterials(Player player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    private static boolean consumeMaterials(Player player, Item item, int amount) {
        if (player.getAbilities().instabuild) return true;
        if (countMaterials(player, item) < amount) return false;
        int left = amount;
        // Prefer held main/offhand stack first
        for (ItemStack hand : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (left <= 0) break;
            if (hand.is(item)) {
                int take = Math.min(left, hand.getCount());
                hand.shrink(take);
                left -= take;
            }
        }
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        return left == 0;
    }
}
