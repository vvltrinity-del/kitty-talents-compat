package com.kittytalentscompat.integration.lootr;

import com.kittytalents.api.CatGoalBand;
import com.kittytalents.api.event.RegisterCatGoalsEvent;
import com.kittytalents.entity.TalentedCat;
import net.minecraftforge.common.MinecraftForge;

public class LootrCompat {
    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(LootrCompat::onRegisterGoals);
    }

    /**
     * Kitty Talents 3.0 API: goals go into a CatBrain band once per cat. (Looting chests near the owner never overrides following or combat.) The old EntityJoinLevelEvent hook
     * added another copy of the goal on every chunk reload and dimension change.
     */
    private static void onRegisterGoals(RegisterCatGoalsEvent event) {
        TalentedCat cat = event.getCat();
        if (!cat.level().isClientSide) {
            event.addGoal(CatGoalBand.NEEDS, new CatLootrGoal(cat));
        }
    }
}
