package com.kittytalentscompat.integration.jade;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.KittyTalentsCompat;
import com.kittytalentscompat.integration.apotheosis.ApothecatData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.Map;

/**
 * Jade plugin showing an Apothecat's rarity, folklore archetype, rolled affixes, and Mythic signature trait
 * right on the HUD card when looking at the cat. Jade discovers {@link WailaPlugin} only when Jade is installed.
 */
@WailaPlugin
public class CompatJadePlugin implements IWailaPlugin {
    public static final ResourceLocation APOTHECAT_UID = ResourceLocation.fromNamespaceAndPath(KittyTalentsCompat.MODID, "apothecat");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(new ApothecatServerProvider(), TalentedCat.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(new ApothecatClientProvider(), TalentedCat.class);
    }

    public static class ApothecatServerProvider implements IServerDataProvider<EntityAccessor> {
        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (accessor.getEntity() instanceof TalentedCat cat) {
                ApothecatData.Profile profile = ApothecatData.get(cat);
                if (profile != null) {
                    data.put(ApothecatData.KEY, profile.toTag());
                    data.putString("ktc_breed", cat.getCatVariant() != null ? cat.getCatVariant().getDisplayName() : "Cat");
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return APOTHECAT_UID;
        }
    }

    public static class ApothecatClientProvider implements IEntityComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            CompoundTag serverData = accessor.getServerData();
            if (!serverData.contains(ApothecatData.KEY)) return;
            ApothecatData.Profile profile = ApothecatData.Profile.fromTag(serverData.getCompound(ApothecatData.KEY));
            if (profile == null) return;
            String breed = serverData.getString("ktc_breed");
            tooltip.add(profile.headerComponent(breed.isEmpty() ? "Cat" : breed));
            for (Map.Entry<ApothecatData.Affix, Float> e : profile.affixes().entrySet()) {
                tooltip.add(ApothecatData.formatAffixLine(e.getKey(), e.getValue()));
            }
            if (profile.isMythic()) {
                tooltip.add(Component.literal("✦ " + profile.archetype().mythicTraitDesc).withStyle(ChatFormatting.GOLD));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return APOTHECAT_UID;
        }
    }
}
