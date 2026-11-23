package com.kittytalentscompat.integration.create;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Create: when the owner sits down on a train, a moving contraption or a seat block, the cats following them take free
 * seats nearby (contraption seats, or seat blocks within a few blocks), and they get off next to the owner when the owner
 * stands up. Checked twice a second.
 */
public final class CreateSeatsCompat {
    private CreateSeatsCompat() {}

    private static final double GATHER = 12.0D;
    private static final int SEAT_BLOCK_RADIUS = 4;

    /** Owner -> the seat entity they sit on and the cats this add-on seated with them. */
    private record Ride(int vehicleId, Set<UUID> cats) {}
    private static final Map<UUID, Ride> RIDES = new HashMap<>();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(CreateSeatsCompat.class);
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
        boolean seated = vehicle instanceof AbstractContraptionEntity || vehicle instanceof SeatEntity;
        Ride ride = RIDES.get(owner.getUUID());
        if (ride != null && (!seated || vehicle.getId() != ride.vehicleId())) {
            getOff(level, owner, ride);
            RIDES.remove(owner.getUUID());
            ride = null;
        }
        if (!seated) return;
        if (ride == null) {
            ride = new Ride(vehicle.getId(), new HashSet<>());
            RIDES.put(owner.getUUID(), ride);
        }
        // Every check, so cats that catch up later still find a seat.
        List<TalentedCat> cats = CatUtil.ownedCatsNear(level, owner.getUUID(), owner.position(), GATHER, CatUtil::isFollowing);
        for (TalentedCat cat : cats) {
            if (seat(level, vehicle, cat)) ride.cats().add(cat.getUUID());
            else break; // no free seat left
        }
    }

    private static boolean seat(ServerLevel level, Entity vehicle, TalentedCat cat) {
        if (vehicle instanceof AbstractContraptionEntity ace) {
            Contraption c = ace.getContraption();
            if (c == null) return false;
            Set<Integer> used = new HashSet<>(c.getSeatMapping().values());
            for (int i = 0; i < c.getSeats().size(); i++) {
                if (!used.contains(i)) {
                    ace.addSittingPassenger(cat, i);
                    return cat.isPassenger();
                }
            }
            return false;
        }
        BlockPos free = freeSeatBlock(level, vehicle.blockPosition());
        if (free == null) return false;
        SeatBlock.sitDown(level, free, cat);
        return cat.isPassenger();
    }

    @Nullable
    private static BlockPos freeSeatBlock(ServerLevel level, BlockPos around) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-SEAT_BLOCK_RADIUS, -1, -SEAT_BLOCK_RADIUS),
                around.offset(SEAT_BLOCK_RADIUS, 1, SEAT_BLOCK_RADIUS))) {
            if (level.getBlockState(p).getBlock() instanceof SeatBlock && !SeatBlock.isSeatOccupied(level, p)) {
                double d = p.distSqr(around);
                if (d < bestD) {
                    bestD = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    private static void getOff(ServerLevel level, ServerPlayer owner, Ride ride) {
        for (UUID id : ride.cats()) {
            if (level.getEntity(id) instanceof TalentedCat cat && cat.isPassenger()
                    && (cat.getVehicle() instanceof AbstractContraptionEntity || cat.getVehicle() instanceof SeatEntity)) {
                cat.stopRiding();
                CatUtil.teleportNear(cat, owner.blockPosition());
            }
        }
    }

    @SubscribeEvent
    public static void onLogOut(PlayerEvent.PlayerLoggedOutEvent event) {
        RIDES.remove(event.getEntity().getUUID());
    }
}
