package com.kittytalentscompat;

import com.kittytalentscompat.integration.apotheosis.ApotheosisCompat;
import com.kittytalentscompat.integration.backpacks.BackpackCompat;
import com.kittytalentscompat.integration.lootr.LootrCompat;
import com.kittytalentscompat.integration.playerrevive.PlayerReviveCompat;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(KittyTalentsCompat.MODID)
public class KittyTalentsCompat {
    public static final String MODID = "kittytalentscompat";
    public static final Logger LOGGER = LogManager.getLogger();

    public KittyTalentsCompat() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (ModList.get().isLoaded("apotheosis")) {
                LOGGER.info("[KittyTalentsCompat] Initializing Apotheosis compatibility");
                ApotheosisCompat.init();
            }
            if (ModList.get().isLoaded("sophisticatedbackpacks") || ModList.get().isLoaded("curios")) {
                LOGGER.info("[KittyTalentsCompat] Initializing Sophisticated Backpacks compatibility");
                BackpackCompat.init();
            }
            if (ModList.get().isLoaded("lootr")) {
                LOGGER.info("[KittyTalentsCompat] Initializing Lootr compatibility");
                LootrCompat.init();
            }
            if (ModList.get().isLoaded("playerrevive")) {
                LOGGER.info("[KittyTalentsCompat] Initializing PlayerRevive compatibility");
                PlayerReviveCompat.init();
            }
        });
    }
}
