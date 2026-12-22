package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.entity.CatVariant;
import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cat-native Apothic ascension data ("Apothecats").
 * Stored in the cat's Forge PersistentData under {@code kittytalentscompat.apothecat}, so it survives
 * Cat Carriers, Habitats, dimension travel, and server restarts cleanly with zero core KittyTalents changes.
 *
 * <p>Has zero compile-time dependency on Apotheosis classes so core logic and GameTests run standalone.</p>
 */
public final class ApothecatData {
    private ApothecatData() {}

    public static final String KEY = "apothecat";

    /** Mirrors Apotheosis's 5 built-in LootRarity tiers plus color and affix counts. */
    public enum Tier {
        COMMON("apotheosis:common", "Common", 0x9E9E9E, 1, 0.25F),
        UNCOMMON("apotheosis:uncommon", "Uncommon", 0x33FF33, 2, 0.45F),
        RARE("apotheosis:rare", "Rare", 0x5577FF, 3, 0.65F),
        EPIC("apotheosis:epic", "Epic", 0xBB33FF, 4, 0.85F),
        MYTHIC("apotheosis:mythic", "Mythic", 0xED7014, 4, 1.00F);

        public final String rarityId;
        public final String displayName;
        public final int rgb;
        public final int affixCount;
        /** Normalized power scale (0.25 .. 1.00) used to roll balanced cat-native affix magnitudes. */
        public final float scale;

        Tier(String rarityId, String displayName, int rgb, int affixCount, float scale) {
            this.rarityId = rarityId;
            this.displayName = displayName;
            this.rgb = rgb;
            this.affixCount = affixCount;
            this.scale = scale;
        }

        public boolean isMythic() { return this == MYTHIC; }

        public Tier next() {
            int i = ordinal() + 1;
            return i < values().length ? values()[i] : this;
        }

        public static Tier fromRarityId(String id) {
            if (id == null || id.isEmpty()) return COMMON;
            String low = id.toLowerCase(Locale.ROOT);
            for (Tier t : values()) {
                if (t.rarityId.equals(low) || t.name().equalsIgnoreCase(low) || low.endsWith(":" + t.name().toLowerCase(Locale.ROOT))) {
                    return t;
                }
            }
            // Any higher custom tier (e.g. ancient) maps to MYTHIC power.
            if (low.contains("ancient") || low.contains("mythic") || low.contains("relic")) return MYTHIC;
            if (low.contains("epic")) return EPIC;
            if (low.contains("rare")) return RARE;
            if (low.contains("uncommon")) return UNCOMMON;
            return COMMON;
        }

        public static Tier rollWild(RandomSource r) {
            float roll = r.nextFloat();
            if (roll < 0.04F) return MYTHIC;
            if (roll < 0.16F) return EPIC;
            if (roll < 0.40F) return RARE;
            if (roll < 0.72F) return UNCOMMON;
            return COMMON;
        }
    }

    /** Five folklore & combat archetypes paired with the cat's breed (e.g. Mythic Nekomata Maneki Neko). */
    public enum Archetype {
        NEKOMATA("nekomata", "Nekomata", "Twin Spirit: 4th hit echoes magic + Cheat Death"),
        BAKENEKO("bakeneko", "Bakeneko", "Phantom Curse: Curses foes + Shadow Escape"),
        APEX("apex", "Apex", "Predator's Fang: Executes weakened targets"),
        GILDED("gilded", "Gilded", "Fortune Bringer: Bonus loot, gifts & XP"),
        AEGIS("aegis", "Aegis", "Bastion Guard: Damage reduction + Owner Shield");

        public final String id;
        public final String displayName;
        public final String mythicTraitDesc;

        Archetype(String id, String displayName, String mythicTraitDesc) {
            this.id = id;
            this.displayName = displayName;
            this.mythicTraitDesc = mythicTraitDesc;
        }

        public static Archetype fromId(String id) {
            if (id != null) {
                for (Archetype a : values()) {
                    if (a.id.equalsIgnoreCase(id) || a.name().equalsIgnoreCase(id)) return a;
                }
            }
            return NEKOMATA;
        }

        /** Picks an archetype with thematic breed affinity while still allowing any exciting roll. */
        public static Archetype rollFor(TalentedCat cat, RandomSource r) {
            if (cat.isNekomata() && r.nextFloat() < 0.50F) return NEKOMATA;
            CatVariant v = cat.getCatVariant();
            if (v != null && r.nextFloat() < 0.45F) {
                switch (v) {
                    case GOLDEN_MANEKI, TREASURE, GOLD, EMERALD -> { return r.nextBoolean() ? GILDED : NEKOMATA; }
                    case TIGER, PANTHER, SNOW_LEOPARD, NETHERITE, DIAMOND -> { return APEX; }
                    case GHOST_PHANTOM, VOID_ENDER, ALL_BLACK -> { return BAKENEKO; }
                    case BRITISH_SHORTHAIR, IRON, STEEL, INDUSTRIAL -> { return AEGIS; }
                    default -> {}
                }
            }
            Archetype[] all = values();
            return all[r.nextInt(all.length)];
        }
    }

    /** Cat-native affixes: vanilla attributes, ApothicAttributes, and feline-only mechanics. */
    public enum Affix {
        MAX_HEALTH("max_health", "Vitality", 2.0F, 12.0F, false, false),
        ATTACK_DAMAGE("attack_damage", "Ferocity", 0.8F, 5.0F, false, false),
        MOVEMENT_SPEED("movement_speed", "Swift Paws", 0.04F, 0.18F, true, false),
        ARMOR("armor", "Iron Fur", 1.5F, 7.0F, false, false),
        KNOCKBACK_RESIST("knockback_resist", "Steadfast", 0.10F, 0.45F, true, false),
        // ApothicAttributes-backed (gracefully ignored if apothic_attributes is absent)
        CRIT_CHANCE("crit_chance", "Crit Chance", 0.06F, 0.28F, true, true),
        CRIT_DAMAGE("crit_damage", "Crit Damage", 0.12F, 0.55F, true, true),
        LIFE_STEAL("life_steal", "Life Steal", 0.04F, 0.16F, true, true),
        ARMOR_PIERCE("armor_pierce", "Armor Pierce", 1.5F, 7.0F, false, true),
        DODGE_CHANCE("dodge_chance", "Evasion", 0.04F, 0.16F, true, true),
        // Feline-only passive affixes
        COOLDOWN_HASTE("cooldown_haste", "Ability Haste", 0.08F, 0.28F, true, false),
        FORTUNE_PAWS("fortune_paws", "Lucky Paws", 0.10F, 0.40F, true, false),
        BASE_WARDEN("base_warden", "Base Warden", 0.08F, 0.28F, true, false);

        public final String id;
        public final String label;
        public final float min;
        public final float max;
        public final boolean percent;
        public final boolean requiresApothicAttrs;

        Affix(String id, String label, float min, float max, boolean percent, boolean requiresApothicAttrs) {
            this.id = id;
            this.label = label;
            this.min = min;
            this.max = max;
            this.percent = percent;
            this.requiresApothicAttrs = requiresApothicAttrs;
        }

        public float rollValue(Tier tier, RandomSource r) {
            float lo = min + (max - min) * Math.max(0.0F, tier.scale - 0.25F);
            float hi = min + (max - min) * tier.scale;
            float val = lo + r.nextFloat() * Math.max(0.01F, hi - lo);
            return Math.round(val * 100.0F) / 100.0F;
        }

        public String format(float value) {
            if (percent) {
                return "+" + Math.round(value * 100.0F) + "% " + label;
            }
            return "+" + String.format(Locale.ROOT, "%.1f", value) + " " + label;
        }

        @Nullable
        public static Affix fromId(String id) {
            for (Affix a : values()) {
                if (a.id.equalsIgnoreCase(id)) return a;
            }
            return null;
        }
    }

    /** Immutable snapshot of a cat's Apothic state. */
    public record Profile(Tier tier, int colorRgb, String rarityName, Archetype archetype, Map<Affix, Float> affixes) {
        public float get(Affix affix) {
            return affixes.getOrDefault(affix, 0.0F);
        }

        public boolean isMythic() {
            return tier.isMythic();
        }

        public MutableComponent headerComponent(String breedName) {
            return Component.literal("★ " + rarityName + " " + archetype.displayName + " • " + breedName)
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(colorRgb)).withBold(isMythic()));
        }

        public CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putString("tier", tier.rarityId);
            t.putInt("rgb", colorRgb);
            t.putString("rarityName", rarityName);
            t.putString("archetype", archetype.id);
            ListTag list = new ListTag();
            for (Map.Entry<Affix, Float> e : affixes.entrySet()) {
                CompoundTag a = new CompoundTag();
                a.putString("id", e.getKey().id);
                a.putFloat("val", e.getValue());
                list.add(a);
            }
            t.put("affixes", list);
            return t;
        }

        @Nullable
        public static Profile fromTag(CompoundTag t) {
            if (t == null || t.isEmpty() || !t.contains("tier")) return null;
            Tier tier = Tier.fromRarityId(t.getString("tier"));
            int rgb = t.contains("rgb") ? t.getInt("rgb") : tier.rgb;
            String rName = t.contains("rarityName") && !t.getString("rarityName").isEmpty() ? t.getString("rarityName") : tier.displayName;
            Archetype arch = Archetype.fromId(t.getString("archetype"));
            Map<Affix, Float> map = new EnumMap<>(Affix.class);
            ListTag list = t.getList("affixes", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag a = list.getCompound(i);
                Affix aff = Affix.fromId(a.getString("id"));
                if (aff != null) map.put(aff, a.getFloat("val"));
            }
            return new Profile(tier, rgb, rName, arch, Collections.unmodifiableMap(map));
        }
    }

    public static boolean isApothic(TalentedCat cat) {
        return CatUtil.peek(cat).contains(KEY, Tag.TAG_COMPOUND);
    }

    @Nullable
    public static Profile get(TalentedCat cat) {
        CompoundTag peek = CatUtil.peek(cat);
        if (!peek.contains(KEY, Tag.TAG_COMPOUND)) return null;
        return Profile.fromTag(peek.getCompound(KEY));
    }

    public static void save(TalentedCat cat, Profile profile) {
        CatUtil.data(cat).put(KEY, profile.toTag());
    }

    /** Rolls a fresh cat-native Apothic profile for the given tier, color, and archetype. */
    public static Profile roll(TalentedCat cat, Tier tier, int colorRgb, String rarityName,
                               @Nullable Archetype forcedArchetype, boolean allowApothicAttrs, RandomSource r) {
        Archetype arch = forcedArchetype != null ? forcedArchetype : Archetype.rollFor(cat, r);
        List<Affix> pool = new ArrayList<>();
        for (Affix a : Affix.values()) {
            if (!a.requiresApothicAttrs || allowApothicAttrs) pool.add(a);
        }
        // Archetype guarantees one thematic signature affix
        Affix signature = switch (arch) {
            case NEKOMATA -> Affix.COOLDOWN_HASTE;
            case BAKENEKO -> allowApothicAttrs ? Affix.LIFE_STEAL : Affix.MOVEMENT_SPEED;
            case APEX -> allowApothicAttrs ? Affix.CRIT_CHANCE : Affix.ATTACK_DAMAGE;
            case GILDED -> Affix.FORTUNE_PAWS;
            case AEGIS -> Affix.BASE_WARDEN;
        };
        Map<Affix, Float> rolled = new EnumMap<>(Affix.class);
        rolled.put(signature, signature.rollValue(tier, r));
        pool.remove(signature);

        while (rolled.size() < tier.affixCount && !pool.isEmpty()) {
            Affix pick = pool.remove(r.nextInt(pool.size()));
            rolled.put(pick, pick.rollValue(tier, r));
        }
        return new Profile(tier, colorRgb, rarityName, arch, Collections.unmodifiableMap(rolled));
    }

    /**
     * Deterministic-rule breeding inheritance for Apothecats:
     * - Two Apothic parents: guaranteed Apothic kitten, chance to step up +1 rarity tier and 60% parent archetype lock.
     * - One Apothic parent: 55% chance to inherit Apothic status at parent tier (or -1 tier).
     * - Two normal parents: {@code baseChance} chance to spontaneously awaken as Common/Uncommon/Rare Apothic.
     */
    @Nullable
    public static Profile rollOffspring(TalentedCat parentA, TalentedCat parentB, TalentedCat child,
                                        double baseChance, boolean allowApothicAttrs, RandomSource r) {
        Profile pa = get(parentA);
        Profile pb = get(parentB);
        if (pa != null && pb != null) {
            Tier best = pa.tier().ordinal() >= pb.tier().ordinal() ? pa.tier() : pb.tier();
            // 25% chance to ascend +1 tier when breeding two Apothic parents!
            Tier childTier = r.nextFloat() < 0.25F ? best.next() : best;
            Archetype arch = r.nextFloat() < 0.60F
                    ? (r.nextBoolean() ? pa.archetype() : pb.archetype())
                    : Archetype.rollFor(child, r);
            return roll(child, childTier, childTier.rgb, childTier.displayName, arch, allowApothicAttrs, r);
        }
        Profile single = pa != null ? pa : pb;
        if (single != null) {
            if (r.nextFloat() < 0.55F) {
                Archetype arch = r.nextFloat() < 0.50F ? single.archetype() : Archetype.rollFor(child, r);
                return roll(child, single.tier(), single.colorRgb(), single.rarityName(), arch, allowApothicAttrs, r);
            }
            return null;
        }
        if (baseChance > 0.0D && r.nextDouble() < baseChance) {
            Tier t = r.nextFloat() < 0.15F ? Tier.RARE : (r.nextFloat() < 0.45F ? Tier.UNCOMMON : Tier.COMMON);
            return roll(child, t, t.rgb, t.displayName, null, allowApothicAttrs, r);
        }
        return null;
    }

    /** Styles the cat's nameplate in its rarity color while keeping any player-given custom name permanently intact. */
    public static void applyNameplate(TalentedCat cat, Profile profile) {
        String breed = cat.getCatVariant() != null ? cat.getCatVariant().getDisplayName() : "Cat";
        String generated = "[" + profile.rarityName() + "] " + profile.archetype().displayName + " " + breed;
        String baseName;
        if (cat.hasCustomName() && cat.getCustomName() != null) {
            String raw = cat.getCustomName().getString();
            CompoundTag data = CatUtil.peek(cat);
            if (data.getBoolean("autoApothicName")) {
                String lastAuto = data.getString("autoApothicText");
                boolean stillAuto = !lastAuto.isEmpty()
                        ? raw.equals(lastAuto)
                        : (raw.startsWith("[") && raw.contains("] "));
                if (stillAuto) {
                    baseName = generated;
                    CatUtil.data(cat).putString("autoApothicText", baseName);
                } else {
                    // Player manually renamed this Apothecat -> permanently lock their custom name!
                    baseName = raw;
                    CatUtil.data(cat).putBoolean("autoApothicName", false);
                    CatUtil.data(cat).remove("autoApothicText");
                }
            } else {
                baseName = raw;
            }
        } else {
            baseName = generated;
            CatUtil.data(cat).putBoolean("autoApothicName", true);
            CatUtil.data(cat).putString("autoApothicText", baseName);
        }
        cat.setCustomName(Component.literal(baseName)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(profile.colorRgb()))));
    }

    public static MutableComponent formatAffixLine(Affix affix, float value) {
        return Component.literal("  • " + affix.format(value)).withStyle(ChatFormatting.AQUA);
    }
}
