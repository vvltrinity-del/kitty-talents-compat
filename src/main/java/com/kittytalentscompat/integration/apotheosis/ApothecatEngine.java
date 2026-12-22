package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.api.event.CatRewardEvent;
import com.kittytalents.core.progression.CatProgression;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.config.CompatConfig;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import org.joml.Vector3f;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime engine for Apothecats: applies deterministic attribute modifiers, drives Mythic archetype procs
 * (Nekomata Twin Spirit + Cheat Death, Bakeneko Curse, Apex Execute, Gilded Fortune, Aegis Bastion),
 * handles breeding inheritance, wild Apothic strays, and subtle rarity particles (kept separate from 5.3's glowing Captains).
 */
public final class ApothecatEngine {
    private ApothecatEngine() {}

    private static final ResourceLocation ID_HEALTH = id("health");
    private static final ResourceLocation ID_DAMAGE = id("damage");
    private static final ResourceLocation ID_SPEED = id("speed");
    private static final ResourceLocation ID_ARMOR = id("armor");
    private static final ResourceLocation ID_KB = id("kb");

    private static final long CHEAT_DEATH_CD = 2400L; // 2 minutes
    private static final Map<UUID, Integer> HIT_COUNTER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CHEAT_DEATH_READY = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> AEGIS_SHIELD_READY = new ConcurrentHashMap<>();
    private static boolean initialized = false;

    public static void init() {
        if (initialized) return;
        initialized = true;
        NeoForge.EVENT_BUS.register(ApothecatEngine.class);
    }

    /** Saves profile, applies all attributes + nameplate, and plays rarity sparkles. */
    public static void applyProfile(TalentedCat cat, ApothecatData.Profile profile, boolean announceParticles) {
        ApothecatData.save(cat, profile);
        applyAttributes(cat, profile);
        ApothecatData.applyNameplate(cat, profile);
        if (announceParticles && cat.level() instanceof ServerLevel sl) {
            spawnRarityParticles(sl, cat, profile, profile.isMythic() ? 22 : 12);
        }
    }

    public static void applyAttributes(TalentedCat cat, ApothecatData.Profile profile) {
        setMod(cat, Attributes.MAX_HEALTH, ID_HEALTH,
                profile.get(ApothecatData.Affix.MAX_HEALTH), AttributeModifier.Operation.ADD_VALUE);
        setMod(cat, Attributes.ATTACK_DAMAGE, ID_DAMAGE,
                profile.get(ApothecatData.Affix.ATTACK_DAMAGE), AttributeModifier.Operation.ADD_VALUE);
        setMod(cat, Attributes.MOVEMENT_SPEED, ID_SPEED,
                profile.get(ApothecatData.Affix.MOVEMENT_SPEED), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setMod(cat, Attributes.ARMOR, ID_ARMOR,
                profile.get(ApothecatData.Affix.ARMOR), AttributeModifier.Operation.ADD_VALUE);
        setMod(cat, Attributes.KNOCKBACK_RESISTANCE, ID_KB,
                profile.get(ApothecatData.Affix.KNOCKBACK_RESIST), AttributeModifier.Operation.ADD_VALUE);
        if (ModList.get().isLoaded("apothic_attributes")) {
            try {
                ApothicAttributeHook.apply(cat, profile);
            } catch (LinkageError | RuntimeException ignored) {}
        }
        if (cat.getHealth() < cat.getMaxHealth() && cat.tickCount < 5) {
            cat.setHealth(cat.getMaxHealth());
        }
    }

    private static ResourceLocation id(String affix) {
        return ResourceLocation.fromNamespaceAndPath(com.kittytalentscompat.KittyTalentsCompat.MODID, "apothecat_" + affix);
    }

    private static void setMod(TalentedCat cat, Holder<Attribute> attr, ResourceLocation id, float value, AttributeModifier.Operation op) {
        AttributeInstance inst = cat.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (value > 0.0001F) {
            inst.addTransientModifier(new AttributeModifier(id, value, op));
        }
    }

    public static boolean hasApothicAttrs() {
        return ModList.get().isLoaded("apothic_attributes");
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof TalentedCat cat)) return;
        ApothecatData.Profile existing = ApothecatData.get(cat);
        if (existing != null) {
            applyAttributes(cat, existing);
            return;
        }
        // Optional rare wild Apothic strays (only on truly fresh untamed wild cats once)
        if (!cat.isTame() && !cat.isBaby() && !CatUtil.peek(cat).getBoolean("wildRollDone")) {
            CatUtil.data(cat).putBoolean("wildRollDone", true);
            if (CompatConfig.COMMON.enableWildApothecats.get()
                    && cat.getRandom().nextDouble() < CompatConfig.COMMON.wildApothecatChance.get()) {
                ApothecatData.Tier tier = ApothecatData.Tier.rollWild(cat.getRandom());
                ApothecatData.Profile rolled = ApothecatData.roll(cat, tier, tier.rgb, tier.displayName, null, hasApothicAttrs(), cat.getRandom());
                applyProfile(cat, rolled, true);
            }
        }
    }

    @SubscribeEvent
    public static void onBreeding(BabyEntitySpawnEvent event) {
        if (!(event.getParentA() instanceof TalentedCat a) || !(event.getParentB() instanceof TalentedCat b)) return;
        if (!(event.getChild() instanceof TalentedCat child) || child.level().isClientSide()) return;
        if (!CompatConfig.COMMON.enableApothecatBreeding.get()) return;
        ApothecatData.Profile inherited = ApothecatData.rollOffspring(
                a, b, child, CompatConfig.COMMON.breedingApothecatChance.get(), hasApothicAttrs(), child.getRandom());
        if (inherited != null) {
            applyProfile(child, inherited, true);
            if (a.getOwner() instanceof ServerPlayer owner) {
                owner.sendSystemMessage(Component.translatable("message.kittytalentscompat.apothecat_born",
                        inherited.rarityName(), inherited.archetype().displayName, child.getCatVariant().getDisplayName())
                        .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(net.minecraft.network.chat.TextColor.fromRgb(inherited.colorRgb()))));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!com.kittytalents.util.HurtTiming.lands(event)) return; // blocked or still in the hurt cooldown

        // 1. Outgoing attacks by an Apothecat
        if (event.getSource().getEntity() instanceof TalentedCat cat) {
            ApothecatData.Profile p = ApothecatData.get(cat);
            if (p != null) {
                LivingEntity target = event.getEntity();
                float mult = 1.0F;

                // Base Warden bonus when guarding or near owner
                float warden = p.get(ApothecatData.Affix.BASE_WARDEN);
                if (warden > 0.0F && (cat.getCatMode() == CatMode.GUARD || (cat.getOwner() != null && cat.distanceToSqr(cat.getOwner()) <= 144.0D))) {
                    mult += warden;
                }

                // Archetype combat effects
                switch (p.archetype()) {
                    case NEKOMATA -> {
                        int hits = HIT_COUNTER.merge(cat.getUUID(), 1, Integer::sum);
                        if (hits % 4 == 0) {
                            float echoMult = p.isMythic() ? 0.35F : 0.18F;
                            mult += echoMult;
                            if (cat.level() instanceof ServerLevel sl) {
                                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(), 8, 0.25D, 0.25D, 0.25D, 0.03D);
                            }
                        }
                    }
                    case BAKENEKO -> {
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, p.isMythic() ? 100 : 60, 0));
                        if (p.isMythic()) {
                            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
                        }
                    }
                    case APEX -> {
                        if (target.getHealth() < target.getMaxHealth() * 0.40F) {
                            mult += p.isMythic() ? 0.30F : 0.12F;
                        }
                    }
                    default -> {}
                }

                // Ability Haste: trim active ability cooldowns slightly on each attack
                float haste = p.get(ApothecatData.Affix.COOLDOWN_HASTE);
                if (haste > 0.0F) {
                    long now = cat.level().getGameTime();
                    long trim = Math.max(4L, Math.round(haste * 30.0F));
                    for (String slot : new String[]{cat.getAbilitySlot1(), cat.getAbilitySlot2(), cat.getAbilitySlot3()}) {
                        if (slot != null && !slot.isEmpty()) {
                            long ready = cat.getAbilityCooldown(slot);
                            if (ready > now) cat.setAbilityCooldown(slot, Math.max(now, ready - trim));
                        }
                    }
                }

                if (mult != 1.0F) event.setAmount(event.getAmount() * mult);
            }
        }

        // 2. Incoming damage on an Apothecat
        if (event.getEntity() instanceof TalentedCat cat) {
            ApothecatData.Profile p = ApothecatData.get(cat);
            if (p != null) {
                float warden = p.get(ApothecatData.Affix.BASE_WARDEN);
                float dr = 0.0F;
                if (p.archetype() == ApothecatData.Archetype.AEGIS) dr += p.isMythic() ? 0.22F : 0.10F;
                if (warden > 0.0F && cat.getCatMode() == CatMode.GUARD) dr += warden * 0.5F;
                if (dr > 0.0F) {
                    event.setAmount(event.getAmount() * Math.max(0.45F, 1.0F - dr));
                }
                // Mythic Aegis grants nearby owner a brief Absorption shield on cooldown (20s)
                if (p.isMythic() && p.archetype() == ApothecatData.Archetype.AEGIS && cat.getOwner() instanceof ServerPlayer owner) {
                    long now = cat.level().getGameTime();
                    if (now >= AEGIS_SHIELD_READY.getOrDefault(cat.getUUID(), 0L) && cat.distanceToSqr(owner) <= 144.0D) {
                        AEGIS_SHIELD_READY.put(cat.getUUID(), now + 400L);
                        owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false));
                    }
                }
                // Mythic Bakeneko shadow escape burst when struck below 35% HP
                if (p.isMythic() && p.archetype() == ApothecatData.Archetype.BAKENEKO && cat.getHealth() - event.getAmount() < cat.getMaxHealth() * 0.35F) {
                    cat.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, true, false));
                    cat.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false));
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        // Mythic Nekomata Cheat Death (once per 2 minutes)
        if (event.getEntity() instanceof TalentedCat cat) {
            ApothecatData.Profile p = ApothecatData.get(cat);
            if (p != null && p.isMythic() && p.archetype() == ApothecatData.Archetype.NEKOMATA) {
                long now = cat.level().getGameTime();
                if (now >= CHEAT_DEATH_READY.getOrDefault(cat.getUUID(), 0L)) {
                    CHEAT_DEATH_READY.put(cat.getUUID(), now + CHEAT_DEATH_CD);
                    event.setCanceled(true);
                    cat.setHealth(Math.max(4.0F, cat.getMaxHealth() * 0.5F));
                    cat.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
                    cat.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                    cat.playSound(SoundEvents.TOTEM_USE, 0.9F, 1.35F);
                    if (cat.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cat.getX(), cat.getY() + 0.5D, cat.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.08D);
                    }
                    if (cat.getOwner() instanceof ServerPlayer owner) {
                        owner.sendSystemMessage(Component.translatable("message.kittytalentscompat.nekomata_revive", cat.getName())
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                    return;
                }
            }
        }

        // Gilded / Lucky Paws kill bonus XP & lucky drop
        if (event.getSource().getEntity() instanceof TalentedCat killer) {
            ApothecatData.Profile p = ApothecatData.get(killer);
            if (p != null) {
                float fortune = p.get(ApothecatData.Affix.FORTUNE_PAWS);
                if (fortune > 0.0F || p.archetype() == ApothecatData.Archetype.GILDED) {
                    int bonusXp = Math.max(4, Math.round(15.0F * (fortune + (p.archetype() == ApothecatData.Archetype.GILDED ? 0.25F : 0.0F))));
                    CatProgression.addXp(killer, bonusXp);
                    float dropChance = p.isMythic() && p.archetype() == ApothecatData.Archetype.GILDED ? 0.25F : fortune * 0.30F;
                    if (killer.getRandom().nextFloat() < dropChance) {
                        ItemStack drop = killer.getRandom().nextFloat() < 0.20F ? new ItemStack(Items.EMERALD) : new ItemStack(Items.GOLD_NUGGET, 2);
                        LivingEntity victim = event.getEntity();
                        victim.level().addFreshEntity(new ItemEntity(victim.level(), victim.getX(), victim.getY() + 0.3D, victim.getZ(), drop));
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCatReward(CatRewardEvent event) {
        ApothecatData.Profile p = ApothecatData.get(event.getCat());
        if (p == null) return;
        float fortune = p.get(ApothecatData.Affix.FORTUNE_PAWS);
        if (p.archetype() == ApothecatData.Archetype.GILDED || fortune > 0.0F) {
            float chance = fortune + (p.archetype() == ApothecatData.Archetype.GILDED ? 0.30F : 0.0F);
            ItemStack reward = event.getReward();
            if (!reward.isEmpty() && reward.getCount() < reward.getMaxStackSize() && event.getCat().getRandom().nextFloat() < chance) {
                ItemStack boosted = reward.copy();
                boosted.grow(1);
                event.setReward(boosted);
            }
        }
    }

    /** Subtle ambient rarity particles on Rare/Epic/Mythic cats once per second (never sets entity Glowing, preserving 5.3 Captains). */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(24.0D), ApothecatData::isApothic)) {
                    ApothecatData.Profile p = ApothecatData.get(cat);
                    if (p != null && p.tier().ordinal() >= ApothecatData.Tier.RARE.ordinal()) {
                        spawnRarityParticles(level, cat, p, p.isMythic() ? 3 : 1);
                    }
                }
            }
        }
    }

    public static void spawnRarityParticles(ServerLevel level, TalentedCat cat, ApothecatData.Profile p, int count) {
        float r = ((p.colorRgb() >> 16) & 0xFF) / 255.0F;
        float g = ((p.colorRgb() >> 8) & 0xFF) / 255.0F;
        float b = (p.colorRgb() & 0xFF) / 255.0F;
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(r, g, b), p.isMythic() ? 1.1F : 0.85F);
        level.sendParticles(dust, cat.getX(), cat.getY() + 0.55D, cat.getZ(), count, 0.30D, 0.25D, 0.30D, 0.01D);
    }
}
