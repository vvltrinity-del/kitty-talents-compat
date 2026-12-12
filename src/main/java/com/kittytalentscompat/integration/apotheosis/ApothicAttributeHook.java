package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.entity.TalentedCat;
import dev.shadowsoffire.attributeslib.api.ALObjects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.UUID;

/**
 * Isolated ApothicAttributes modifier hook. Only class-loaded when {@code attributeslib} is installed.
 */
final class ApothicAttributeHook {
    private ApothicAttributeHook() {}

    private static final UUID UUID_CRIT_CHANCE = UUID.fromString("a701e410-5301-4c21-9001-000000000001");
    private static final UUID UUID_CRIT_DAMAGE = UUID.fromString("a701e410-5301-4c21-9001-000000000002");
    private static final UUID UUID_LIFE_STEAL = UUID.fromString("a701e410-5301-4c21-9001-000000000003");
    private static final UUID UUID_ARMOR_PIERCE = UUID.fromString("a701e410-5301-4c21-9001-000000000004");
    private static final UUID UUID_DODGE_CHANCE = UUID.fromString("a701e410-5301-4c21-9001-000000000005");

    static void apply(TalentedCat cat, ApothecatData.Profile profile) {
        set(cat, ALObjects.Attributes.CRIT_CHANCE.get(), UUID_CRIT_CHANCE, "Apothecat Crit Chance",
                profile.get(ApothecatData.Affix.CRIT_CHANCE), AttributeModifier.Operation.ADDITION);
        set(cat, ALObjects.Attributes.CRIT_DAMAGE.get(), UUID_CRIT_DAMAGE, "Apothecat Crit Damage",
                profile.get(ApothecatData.Affix.CRIT_DAMAGE), AttributeModifier.Operation.ADDITION);
        set(cat, ALObjects.Attributes.LIFE_STEAL.get(), UUID_LIFE_STEAL, "Apothecat Life Steal",
                profile.get(ApothecatData.Affix.LIFE_STEAL), AttributeModifier.Operation.ADDITION);
        set(cat, ALObjects.Attributes.ARMOR_PIERCE.get(), UUID_ARMOR_PIERCE, "Apothecat Armor Pierce",
                profile.get(ApothecatData.Affix.ARMOR_PIERCE), AttributeModifier.Operation.ADDITION);
        set(cat, ALObjects.Attributes.DODGE_CHANCE.get(), UUID_DODGE_CHANCE, "Apothecat Evasion",
                profile.get(ApothecatData.Affix.DODGE_CHANCE), AttributeModifier.Operation.ADDITION);
    }

    private static void set(TalentedCat cat, Attribute attr, UUID id, String name, float value, AttributeModifier.Operation op) {
        AttributeInstance inst = cat.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (value > 0.0001F) {
            inst.addTransientModifier(new AttributeModifier(id, name, value, op));
        }
    }
}
