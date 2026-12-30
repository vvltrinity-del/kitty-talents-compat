package com.kittytalentscompat;

import com.kittytalentscompat.command.CompatCommand;
import com.kittytalentscompat.config.CompatConfig;
import com.kittytalentscompat.integration.aircraft.ImmersiveAircraftCompat;
import com.kittytalentscompat.integration.ammobox.AmmoBoxCompat;
import com.kittytalentscompat.integration.apotheosis.ApotheosisCompat;
import com.kittytalentscompat.integration.arsnouveau.ArsNouveauCompat;
import com.kittytalentscompat.integration.artifacts.ArtifactsSlippersCompat;
import com.kittytalentscompat.integration.backpacks.BackpackCompat;
import com.kittytalentscompat.integration.bosses.BossSlayerCompat;
import com.kittytalentscompat.integration.champions.ChampionsCompat;
import com.kittytalentscompat.integration.corpse.CorpseGuard;
import com.kittytalentscompat.integration.create.CreateSeatsCompat;
import com.kittytalentscompat.integration.dummy.TargetDummyCompat;
import com.kittytalentscompat.integration.ftbchunks.FtbChunksCompat;
import com.kittytalentscompat.integration.ftbquests.FtbQuestsCompat;
import com.kittytalentscompat.integration.ftbteams.FtbTeamsCompat;
import com.kittytalentscompat.integration.gateways.GatewaysCompat;
import com.kittytalentscompat.integration.irons.IronsSpellsCompat;
import com.kittytalentscompat.integration.lootr.LootrCompat;
import com.kittytalentscompat.integration.puffish.PuffishSkillsCompat;
import com.kittytalentscompat.integration.relics.RelicsCompat;
import com.kittytalentscompat.integration.storage.SophisticatedStorageCompat;
import com.kittytalentscompat.integration.teleport.TeleportFollow;
import com.kittytalentscompat.network.CompatNetwork;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kitty Talents Compat 5.3.0: each integration turns on only when enabled in config and its mod is installed.
 * Modded cat food is data-only (optional tag entries in data/kittytalents/tags/items).
 */
@Mod(KittyTalentsCompat.MODID)
public class KittyTalentsCompat {
    public static final String MODID = "kittytalentscompat";
    public static final Logger LOGGER = LogManager.getLogger();

    private static final Map<String, String> STATUS = Collections.synchronizedMap(new LinkedHashMap<>());

    public KittyTalentsCompat() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CompatConfig.SPEC);
        CompatNetwork.register();
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    public static Map<String, String> integrationStatuses() {
        synchronized (STATUS) {
            return new LinkedHashMap<>(STATUS);
        }
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CompatCommand.init();

            // Built-in bridges (no other mod required)
            always("Teleport Follow", CompatConfig.COMMON.enableTeleportFollow.get(), () -> TeleportFollow.init());
            always("Corpse Guard", CompatConfig.COMMON.enableCorpseGuard.get(), () -> CorpseGuard.init());
            always("Boss Slayer", CompatConfig.COMMON.enableBossSlayer.get(), () -> BossSlayerCompat.init());

            // Lambdas, NEVER method references: a method reference loads its target class before ModList.isLoaded!
            when("apotheosis", "Apothecats (Apotheosis)", CompatConfig.COMMON.enableApothecats.get(), "com.kittytalentscompat.integration.apotheosis.ApotheosisCompat", () -> ApotheosisCompat.init());
            when("sophisticatedbackpacks", "Sophisticated Backpacks", CompatConfig.COMMON.enableSophisticatedBackpacks.get(), "com.kittytalentscompat.integration.backpacks.BackpackCompat", () -> BackpackCompat.init());
            when("sophisticatedstorage", "Sophisticated Storage", CompatConfig.COMMON.enableSophisticatedStorage.get(), "com.kittytalentscompat.integration.storage.SophisticatedStorageCompat", () -> SophisticatedStorageCompat.init());
            when("lootr", "Lootr", CompatConfig.COMMON.enableLootr.get(), "com.kittytalentscompat.integration.lootr.LootrCompat", () -> LootrCompat.init());
            when("ftbteams", "FTB Teams", CompatConfig.COMMON.enableFtbTeams.get(), "com.kittytalentscompat.integration.ftbteams.FtbTeamsCompat", () -> FtbTeamsCompat.init());
            when("ftbchunks", "FTB Chunks", CompatConfig.COMMON.enableFtbChunks.get(), "com.kittytalentscompat.integration.ftbchunks.FtbChunksCompat", () -> FtbChunksCompat.init());
            when("ftbquests", "FTB Quests", CompatConfig.COMMON.enableFtbQuests.get(), "com.kittytalentscompat.integration.ftbquests.FtbQuestsCompat", () -> FtbQuestsCompat.init());
            when("create", "Create Seats", CompatConfig.COMMON.enableCreateSeats.get(), "com.kittytalentscompat.integration.create.CreateSeatsCompat", () -> CreateSeatsCompat.init());
            when("immersive_aircraft", "Immersive Aircraft", CompatConfig.COMMON.enableImmersiveAircraft.get(), "com.kittytalentscompat.integration.aircraft.ImmersiveAircraftCompat", () -> ImmersiveAircraftCompat.init());
            when("gateways", "Gateways to Eternity", CompatConfig.COMMON.enableGateways.get(), "com.kittytalentscompat.integration.gateways.GatewaysCompat", () -> GatewaysCompat.init());
            when("champions", "Champions", CompatConfig.COMMON.enableChampions.get(), "com.kittytalentscompat.integration.champions.ChampionsCompat", () -> ChampionsCompat.init());
            when("artifacts", "Artifacts (Kitty Slippers)", CompatConfig.COMMON.enableArtifactsSlippers.get(), "com.kittytalentscompat.integration.artifacts.ArtifactsSlippersCompat", () -> ArtifactsSlippersCompat.init());
            when("dummmmmmy", "Target Dummy", CompatConfig.COMMON.enableTargetDummy.get(), "com.kittytalentscompat.integration.dummy.TargetDummyCompat", () -> TargetDummyCompat.init());
            when("puffish_skills", "Puffish's Skills", CompatConfig.COMMON.enablePuffishSkills.get(), "com.kittytalentscompat.integration.puffish.PuffishSkillsCompat", () -> PuffishSkillsCompat.init());
            when("relics", "Relics", CompatConfig.COMMON.enableRelics.get(), "com.kittytalentscompat.integration.relics.RelicsCompat", () -> RelicsCompat.init());
            when("tacz", "Ammo Box Resupply (TaCZ / Applied / Curios)", CompatConfig.COMMON.enableAmmoBoxResupply.get(), "com.kittytalentscompat.integration.ammobox.AmmoBoxCompat", () -> AmmoBoxCompat.init());
            when("irons_spellbooks", "Iron's Spells 'n Spellbooks", CompatConfig.COMMON.enableIronsSpellbooks.get(), "com.kittytalentscompat.integration.irons.IronsSpellsCompat", () -> IronsSpellsCompat.init());
            when("ars_nouveau", "Ars Nouveau", CompatConfig.COMMON.enableArsNouveau.get(), "com.kittytalentscompat.integration.arsnouveau.ArsNouveauCompat", () -> ArsNouveauCompat.init());
        });
    }

    private static void always(String name, boolean enabled, Runnable init) {
        if (!enabled) {
            STATUS.put(name, "DISABLED");
            return;
        }
        try {
            init.run();
            STATUS.put(name, "ON");
            LOGGER.info("[KittyTalentsCompat] {} integration on", name);
        } catch (LinkageError | RuntimeException e) {
            STATUS.put(name, "ERROR");
            LOGGER.error("[KittyTalentsCompat] {} integration failed to start and is off: {}", name, e.toString());
        }
    }

    private static void when(String modId, String name, boolean enabled, String bridge, Runnable init) {
        if (!ModList.get().isLoaded(modId)) {
            STATUS.put(name, "MOD NOT INSTALLED");
            return;
        }
        if (!enabled) {
            STATUS.put(name, "DISABLED");
            return;
        }
        try {
            com.kittytalentscompat.util.BridgeCheck.verify(bridge);
            init.run();
            STATUS.put(name, "ON");
            LOGGER.info("[KittyTalentsCompat] {} integration on", name);
        } catch (LinkageError | RuntimeException e) {
            STATUS.put(name, "ERROR");
            LOGGER.error("[KittyTalentsCompat] {} integration failed to start and is off: {}", name, e.toString());
        }
    }
}
