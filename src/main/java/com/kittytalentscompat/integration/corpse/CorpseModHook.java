package com.kittytalentscompat.integration.corpse;

import de.maxhenkel.corpse.entities.CorpseEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/** The only class that touches the Corpse mod; loaded only when it is installed. */
final class CorpseModHook {
    private CorpseModHook() {}

    /** True if the owner's corpse, with items still in it, lies near the spot. */
    static boolean corpseHere(Level level, BlockPos spot, UUID owner) {
        for (CorpseEntity corpse : level.getEntitiesOfClass(CorpseEntity.class, new AABB(spot).inflate(8.0D))) {
            if (!corpse.isEmpty() && corpse.getCorpseUUID().map(owner::equals).orElse(false)) return true;
        }
        return false;
    }
}
