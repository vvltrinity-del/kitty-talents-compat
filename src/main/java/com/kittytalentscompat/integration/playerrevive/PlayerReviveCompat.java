package com.kittytalentscompat.integration.playerrevive;

import com.kittytalents.api.CatGoalBand;
import com.kittytalents.api.event.RegisterCatGoalsEvent;
import com.kittytalents.entity.TalentedCat;
import net.minecraftforge.common.MinecraftForge;

public class PlayerReviveCompat {
    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(PlayerReviveCompat::onRegisterGoals);
    }

    /**
     * Kitty Talents 3.0 API: goals go into a CatBrain band once per cat. (Reviving a bleeding owner outranks fighting.) The old EntityJoinLevelEvent hook
     * added another copy of the goal on every chunk reload and dimension change.
     */
    private static void onRegisterGoals(RegisterCatGoalsEvent event) {
        TalentedCat cat = event.getCat();
        if (!cat.level().isClientSide) {
            event.addGoal(CatGoalBand.ORDERS, new CatReviveOwnerGoal(cat));
        }
    }
}
