package com.kittytalentscompat.integration.ftbteams;

import com.kittytalents.core.perm.TrustRole;
import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Keeps a cat's trust list in step with its owner's team, without touching anything the owner set up by hand: a teammate
 * who isn't trusted yet is added as a Handler (may command the cat), and only the entries added here are removed when
 * that player leaves the team. If the owner removes an added teammate by hand, it stays removed. No FTB classes here,
 * so this is testable without FTB Teams.
 */
public final class TeamTrust {
    private TeamTrust() {}

    static final String KEY = "team_trust";

    /** @param teammates the owner's teammates (not the owner) @param names a display name for each new entry */
    public static void sync(TalentedCat cat, Set<UUID> teammates, Function<UUID, String> names) {
        Set<UUID> added = new HashSet<>();
        for (Tag t : CatUtil.peek(cat).getList(KEY, Tag.TAG_INT_ARRAY)) added.add(NbtUtils.loadUUID(t));
        Set<UUID> before = Set.copyOf(added);
        for (UUID id : teammates) {
            if (!added.contains(id) && !cat.getTrustedPlayers().containsKey(id)) {
                cat.addTrustedPlayer(id, names.apply(id));
                cat.setTrustRole(id, TrustRole.HANDLER);
                added.add(id);
            }
        }
        added.removeIf(id -> {
            if (teammates.contains(id)) return false;
            if (cat.getTrustedPlayers().containsKey(id)) cat.removeTrustedPlayer(id);
            return true;
        });
        if (added.equals(before)) return;
        CompoundTag data = CatUtil.data(cat);
        if (added.isEmpty()) {
            data.remove(KEY);
        } else {
            ListTag list = new ListTag();
            for (UUID id : added) list.add(NbtUtils.createUUID(id));
            data.put(KEY, list);
        }
    }

    /** The teammates this add-on added to the cat's trust list. */
    public static Set<UUID> added(TalentedCat cat) {
        Set<UUID> out = new HashSet<>();
        for (Tag t : CatUtil.peek(cat).getList(KEY, Tag.TAG_INT_ARRAY)) out.add(NbtUtils.loadUUID(t));
        return out;
    }
}
