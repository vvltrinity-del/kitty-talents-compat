package com.kittytalentscompat.integration.ftbquests;

import com.kittytalents.entity.TalentedCat;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.KillTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

/**
 * FTB Quests: a cat's kill counts toward its owner's kill tasks, exactly as if the owner had made it (FTB Quests only
 * credits kills whose killer is the player). Cats' kills already count for Bountiful bounties: Bountiful credits a tamed
 * animal's owner itself.
 */
public final class FtbQuestsCompat {
    private FtbQuestsCompat() {}

    private static List<KillTask> killTasks;
    private static ServerQuestFile cachedFor;
    private static long cachedAt;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(FtbQuestsCompat.class);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof TalentedCat cat) || cat.getOwnerUUID() == null || cat.getServer() == null) return;
        ServerPlayer owner = cat.getServer().getPlayerList().getPlayer(cat.getOwnerUUID());
        ServerQuestFile file = ServerQuestFile.INSTANCE;
        if (owner == null || owner instanceof FakePlayer || file == null) return;
        List<KillTask> tasks = killTasks(file, cat.level().getGameTime());
        if (tasks.isEmpty()) return;
        TeamData data = file.getOrCreateTeamData(owner);
        for (KillTask task : tasks) {
            if (data.getProgress(task) < task.getMaxProgress() && data.canStartTasks(task.getQuest())) {
                task.kill(data, event.getEntity());
            }
        }
    }

    /** All kill tasks, re-collected once a minute (and whenever the quest file is replaced) to pick up quest edits. */
    private static List<KillTask> killTasks(ServerQuestFile file, long now) {
        if (killTasks == null || cachedFor != file || now - cachedAt > 1200 || now < cachedAt) {
            killTasks = file.collect(KillTask.class);
            cachedFor = file;
            cachedAt = now;
        }
        return killTasks;
    }
}
