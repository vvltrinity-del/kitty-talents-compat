package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.entity.TalentedCat;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;


/**
 * Isolated ApothicAttributes modifier hook. Only class-loaded when {@code apothic_attributes} is installed.
 */
final class ApothicAttributeHook {
    private ApothicAttributeHook() {}


    static void apply(TalentedCat cat, ApothecatData.Profile profile) {
        set(cat, ALObjects.Attributes.CRIT_CHANCE, "crit_chance",
                profile.get(ApothecatData.Affix.CRIT_CHANCE), AttributeModifier.Operation.ADD_VALUE);
        set(cat, ALObjects.Attributes.CRIT_DAMAGE, "crit_damage",
                profile.get(ApothecatData.Affix.CRIT_DAMAGE), AttributeModifier.Operation.ADD_VALUE);
        set(cat, ALObjects.Attributes.LIFE_STEAL, "life_steal",
                profile.get(ApothecatData.Affix.LIFE_STEAL), AttributeModifier.Operation.ADD_VALUE);
        set(cat, ALObjects.Attributes.ARMOR_PIERCE, "armor_pierce",
                profile.get(ApothecatData.Affix.ARMOR_PIERCE), AttributeModifier.Operation.ADD_VALUE);
        set(cat, ALObjects.Attributes.DODGE_CHANCE, "dodge_chance",
                profile.get(ApothecatData.Affix.DODGE_CHANCE), AttributeModifier.Operation.ADD_VALUE);
    }

    private static void set(TalentedCat cat, Holder<Attribute> attr, String affix, float value, AttributeModifier.Operation op) {
        AttributeInstance inst = cat.getAttribute(attr);
        if (inst == null) return;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(com.kittytalentscompat.KittyTalentsCompat.MODID, "apothecat_" + affix);
        inst.removeModifier(id);
        if (value > 0.0001F) {
            inst.addTransientModifier(new AttributeModifier(id, value, op));
        }
    }
}
