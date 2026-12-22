package com.kittytalentscompat.integration.ftbteams;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import com.mojang.authlib.GameProfile;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.event.TeamEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * FTB Teams: your party counts as trusted.
 * <ul>
 *   <li>Teammates are added to your cats' trust list as Handlers, so they can command them; they are removed again when
 *       they leave the team (see {@link TeamTrust}).</li>
 *   <li>Your cats never hurt teammates or teammates' pets, including area hits and gunfire.</li>
 *   <li>Your cats defend a teammate who is attacked near them.</li>
 * </ul>
 */
public final class FtbTeamsCompat {
    private FtbTeamsCompat() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(FtbTeamsCompat.class);
        TeamEvent.PLAYER_JOINED_PARTY.register(e -> resyncAll());
        TeamEvent.PLAYER_LEFT_PARTY.register(e -> resyncAll());
        TeamEvent.PLAYER_CHANGED.register(e -> resyncAll());
        TeamEvent.PLAYER_LOGGED_IN.register(e -> resyncAll());
    }

    static boolean ready() {
        return FTBTeamsAPI.api().isManagerLoaded();
    }

    /** True if both are players in the same FTB party. */
    public static boolean sameTeam(UUID a, UUID b) {
        return ready() && !a.equals(b) && FTBTeamsAPI.api().getManager().arePlayersInSameTeam(a, b);
    }

    static Set<UUID> teammates(UUID owner) {
        if (!ready()) return Set.of();
        return FTBTeamsAPI.api().getManager().getTeamForPlayerID(owner).filter(Team::isPartyTeam).map(t -> {
            Set<UUID> mates = new HashSet<>(t.getMembers());
            mates.remove(owner);
            return mates;
        }).orElse(Set.of());
    }

    static void sync(TalentedCat cat) {
        UUID owner = cat.getOwnerUUID();
        if (owner == null || !ready() || cat.level().isClientSide) return;
        TeamTrust.sync(cat, teammates(owner), id -> nameOf(cat.getServer(), id));
    }

    private static String nameOf(MinecraftServer server, UUID id) {
        if (server == null) return "Teammate";
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) return online.getGameProfile().getName();
        return server.getProfileCache() == null ? "Teammate"
                : server.getProfileCache().get(id).map(GameProfile::getName).orElse("Teammate");
    }

    /** Team changes are rare: re-check every loaded cat. */
    static void resyncAll() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !ready()) return;
        for (ServerLevel level : server.getAllLevels()) {
            for (TalentedCat cat : level.getEntities(EntityTypeTest.forClass(TalentedCat.class), c -> c.isTame())) sync(cat);
        }
    }

    @SubscribeEvent
    public static void onCatLoaded(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof TalentedCat cat && cat.isTame()) sync(cat);
    }

    /** The player (or owner of the pet) on the receiving end, if any. */
    private static UUID sideOf(LivingEntity e) {
        if (e instanceof Player p) return p.getUUID();
        if (e instanceof TamableAnimal pet && pet.isTame()) return pet.getOwnerUUID();
        return null;
    }

    /** Cats never hurt teammates or their pets (melee, area hits, bullets they fired). */
    @SubscribeEvent
    public static void onAttack(LivingIncomingDamageEvent event) {
        Entity src = event.getSource().getEntity();
        if (!(src instanceof TalentedCat cat) || cat.level().isClientSide || cat.getOwnerUUID() == null) return;
        UUID victim = sideOf(event.getEntity());
        if (victim != null && sameTeam(cat.getOwnerUUID(), victim)) event.setCanceled(true);
    }

    /** Cats near an attacked teammate go for the attacker. */
    @SubscribeEvent
    public static void onPlayerHurt(LivingIncomingDamageEvent event) {
        if (!com.kittytalents.util.HurtTiming.lands(event)) return; // blocked or still in the hurt cooldown
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (attacker == victim || attacker instanceof Player || attacker instanceof TalentedCat || !ready()) return;
        UUID attackerSide = sideOf(attacker);
        if (attackerSide != null && (attackerSide.equals(victim.getUUID()) || sameTeam(attackerSide, victim.getUUID()))) return;
        for (TalentedCat cat : victim.serverLevel().getEntitiesOfClass(TalentedCat.class, victim.getBoundingBox().inflate(16.0D),
                c -> c.getOwnerUUID() != null && sameTeam(c.getOwnerUUID(), victim.getUUID()) && CatUtil.canFightFor(c)
                        && (c.getTarget() == null || !c.getTarget().isAlive()))) {
            cat.setTarget(attacker);
        }
    }
}
