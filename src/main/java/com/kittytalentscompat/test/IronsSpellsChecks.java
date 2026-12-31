package com.kittytalentscompat.test;

import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.events.SpellHealEvent;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.MinecraftForge;

/** Only loaded when Iron's Spells is: a cat's kill, its owner's spells and the bridge between them. */
final class IronsSpellsChecks {
    private IronsSpellsChecks() {}

    static void run(GameTestHelper h) {
        FakePlayer owner = CompatGameTests.joinOwner(h, new BlockPos(2, 2, 2));
        try {
            TalentedCat cat = CompatGameTests.cat(h, new BlockPos(2, 2, 3), owner, CatMode.FOLLOW, false);
            cat.setNoAi(true);

            // The crash: the first kill near the owner looked for a class Iron's Spells 3.15 no longer has.
            MagicData magic = MagicData.getPlayerMagicData(owner);
            magic.setMana(0.0F);
            Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
            zombie.setNoAi(true);
            zombie.hurt(h.getLevel().damageSources().mobAttack(cat), 1000.0F);
            h.assertTrue(magic.getMana() > 0.0F, "a cat's kill should give its owner mana");

            var spell = SpellRegistry.FIREBOLT_SPELL.get();
            var hit = new SpellDamageEvent(cat, 5.0F, SpellDamageSource.source(owner, spell));
            MinecraftForge.EVENT_BUS.post(hit);
            h.assertTrue(hit.isCanceled(), "the owner's spells should not hurt their cat");

            cat.setHealth(1.0F);
            MinecraftForge.EVENT_BUS.post(new SpellHealEvent(owner, owner, 10.0F, spell.getSchoolType()));
            h.assertTrue(cat.getHealth() > 1.0F, "a healing spell should reach the cat");

            cat.setTalentLevel(Talents.ALCHEMY_KITTY, 3);
            var cast = new SpellOnCastEvent(owner, spell.getSpellId(), 1, 100, spell.getSchoolType(), CastSource.SPELLBOOK);
            MinecraftForge.EVENT_BUS.post(cast);
            h.assertTrue(cast.getManaCost() < 100, "an arcane cat should make the spell cheaper");
        } finally {
            CompatGameTests.leave(h, owner);
        }
    }
}
