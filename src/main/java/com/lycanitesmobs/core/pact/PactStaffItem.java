package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.core.data.info.creature.CreatureInfo;
import com.lycanitesmobs.core.entity.base.TameableCreatureEntity;
import com.lycanitesmobs.core.item.summoningstaff.ItemStaffSummoning;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A Pact class's summoning staff. Summons like the basic staff, but for a player of its class: creatures sharing a
 * class element cost half the summoning focus and come out with Strength and Resistance for their whole summon, and
 * holding the staff (either hand) empowers Pact casts without spending a charge.
 */
public class PactStaffItem extends ItemStaffSummoning {
    public static final float COST_FACTOR = 0.5F;
    protected final PactClass pactClass;

    public PactStaffItem(Item.Properties properties, PactClass pactClass) {
        super(properties, "pact_staff_" + pactClass.id(), "pact_staff_" + pactClass.id());
        this.pactClass = pactClass;
    }

    public PactClass getPactClass() {
        return this.pactClass;
    }

    /** True if this staff boosts this creature for this player: their class is the staff's and shares an element with it. **/
    public boolean boosts(Player player, CreatureInfo creatureInfo) {
        return player != null && creatureInfo != null && Pacts.getClass(player) == this.pactClass && Pacts.sharesElement(this.pactClass, creatureInfo.getElements());
    }

    /** Extra focus cost multiplier for PortalEntity. **/
    public static float costFactor(ItemStaffSummoning staff, Player player, CreatureInfo creatureInfo) {
        return staff instanceof PactStaffItem pactStaff && pactStaff.boosts(player, creatureInfo) ? COST_FACTOR : 1;
    }

    /** True if the player holds their own class's staff in either hand (free empowered casts). **/
    public static boolean isHoldingOwn(Player player, PactClass pactClass) {
        return pactClass != null && (player.getMainHandItem().getItem() instanceof PactStaffItem main && main.pactClass == pactClass
                || player.getOffhandItem().getItem() instanceof PactStaffItem off && off.pactClass == pactClass);
    }

    @Override
    public void applyMinionBehaviour(TameableCreatureEntity minion, Player player) {
        super.applyMinionBehaviour(minion, player);
        if (this.boosts(player, minion.getCreatureInfo())) {
            int duration = this.getSummonDuration();
            minion.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 0));
            minion.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 0));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("pact.lycanitesmobs.staff.class", Component.translatable(this.pactClass.nameKey())).withColor(this.pactClass.color()));
        tooltip.add(Component.translatable("pact.lycanitesmobs.staff.effect").withStyle(ChatFormatting.GRAY));
    }
}
