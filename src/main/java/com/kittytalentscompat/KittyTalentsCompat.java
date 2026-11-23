package com.kittytalentscompat;

import com.kittytalentscompat.integration.apotheosis.ApotheosisCompat;
import com.kittytalentscompat.integration.backpacks.BackpackCompat;
import com.kittytalentscompat.integration.corpse.CorpseGuard;
import com.kittytalentscompat.integration.create.CreateSeatsCompat;
import com.kittytalentscompat.integration.ftbquests.FtbQuestsCompat;
import com.kittytalentscompat.integration.ftbteams.FtbTeamsCompat;
import com.kittytalentscompat.integration.gateways.GatewaysCompat;
import com.kittytalentscompat.integration.lootr.LootrCompat;
import com.kittytalentscompat.integration.teleport.TeleportFollow;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Kitty Talents Compat: each integration turns on only when its mod is installed. Modded cat food is data only (item
 * tags in data/kittytalents/tags/items with optional entries). PlayerRevive support moved into Kitty Talents itself.
 */
@Mod(KittyTalentsCompat.MODID)
public class KittyTalentsCompat {
    public static final String MODID = "kittytalentscompat";
    public static final Logger LOGGER = LogManager.getLogger();

    public KittyTalentsCompat() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // No other mod needed.
            TeleportFollow.init();
            CorpseGuard.init();
            LOGGER.info("[KittyTalentsCompat] Teleport follow and corpse guard on");
            // Lambdas, not method references: a method reference loads its class when it is created, before the mod
            // check, and loading an integration class without its mod installed fails (NoClassDefFoundError).
            when("apotheosis", "Apotheosis", () -> ApotheosisCompat.init());
            when("sophisticatedbackpacks", "Sophisticated Backpacks", () -> BackpackCompat.init());
            when("lootr", "Lootr", () -> LootrCompat.init());
            when("ftbteams", "FTB Teams", () -> FtbTeamsCompat.init());
            when("ftbquests", "FTB Quests", () -> FtbQuestsCompat.init());
            when("create", "Create", () -> CreateSeatsCompat.init());
            when("gateways", "Gateways to Eternity", () -> GatewaysCompat.init());
        });
    }

    private static void when(String modId, String name, Runnable init) {
        if (!ModList.get().isLoaded(modId)) return;
        try {
            init.run();
            LOGGER.info("[KittyTalentsCompat] {} integration on", name);
        } catch (LinkageError | RuntimeException e) {
            // A changed mod API must not take the game down: that one integration stays off.
            LOGGER.error("[KittyTalentsCompat] {} integration failed to start and is off: {}", name, e.toString());
        }
    }
}
