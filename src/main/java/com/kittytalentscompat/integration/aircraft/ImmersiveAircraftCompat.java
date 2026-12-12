package com.kittytalentscompat.integration.aircraft;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import immersive_aircraft.entity.VehicleEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Immersive Aircraft: when the owner boards an aircraft or airship, nearby following cats automatically take free
 * passenger seats and disembark safely next to the owner when they land and get out.
 */
public final class ImmersiveAircraftCompat {
    private ImmersiveAircraftCompat() {}

    private static final double GATHER_RADIUS = 14.0D;

    private record Flight(int vehicleId, Set<UUID> cats) {}
    private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(ImmersiveAircraftCompat.class);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 10 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) tick(level, player);
        }
    }

    private static void tick(ServerLevel level, ServerPlayer owner) {
        Entity vehicle = owner.getVehicle();
        boolean flying = vehicle instanceof VehicleEntity;
        Flight flight = FLIGHTS.get(owner.getUUID());
        if (flight != null && (!flying || vehicle.getId() != flight.vehicleId())) {
            disembark(level, owner, flight);
            FLIGHTS.remove(owner.getUUID());
            flight = null;
        }
        if (!flying) return;
        VehicleEntity aircraft = (VehicleEntity) vehicle;
        if (flight == null) {
            flight = new Flight(aircraft.getId(), new HashSet<>());
            FLIGHTS.put(owner.getUUID(), flight);
        }
        if (aircraft.getPassengers().size() >= aircraft.getPassengerSpace()) return;
        List<TalentedCat> cats = CatUtil.ownedCatsNear(level, owner.getUUID(), owner.position(), GATHER_RADIUS, CatUtil::isFollowing);
        for (TalentedCat cat : cats) {
            if (aircraft.getPassengers().size() >= aircraft.getPassengerSpace()) break;
            if (cat.startRiding(aircraft, true)) {
                flight.cats().add(cat.getUUID());
            }
        }
    }

    private static void disembark(ServerLevel level, ServerPlayer owner, Flight flight) {
        for (UUID id : flight.cats()) {
            if (level.getEntity(id) instanceof TalentedCat cat && cat.isPassenger() && cat.getVehicle() instanceof VehicleEntity) {
                cat.stopRiding();
                CatUtil.teleportNear(cat, owner.blockPosition());
            }
        }
    }

    @SubscribeEvent
    public static void onLogOut(PlayerEvent.PlayerLoggedOutEvent event) {
        FLIGHTS.remove(event.getEntity().getUUID());
    }
}
