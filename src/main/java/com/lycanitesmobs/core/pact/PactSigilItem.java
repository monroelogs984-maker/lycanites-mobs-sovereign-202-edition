package com.lycanitesmobs.core.pact;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A boss sigil (see PactSigils): use it to bind it to yourself permanently. **/
public class PactSigilItem extends Item {
    protected final PactSigils sigil;

    public PactSigilItem(Properties properties, PactSigils sigil) {
        super(properties.stacksTo(16).rarity(Rarity.EPIC).fireResistant());
        this.sigil = sigil;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        PactData data = PactData.get(player);
        if (!data.addSigil(this.sigil.id())) {
            player.displayClientMessage(Component.translatable("pact.lycanitesmobs.sigil.already").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        player.sendSystemMessage(Component.translatable("pact.lycanitesmobs.sigil.bound", stack.getHoverName()).withStyle(ChatFormatting.GOLD));
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.8F);
        Pacts.sync(player);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("pact.lycanitesmobs.sigil." + this.sigil.id() + ".effect", Math.round(PactSigils.BONUS * 100)).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("pact.lycanitesmobs.sigil.matched", String.join(", ", this.sigil.matched().stream()
                .map(c -> Component.translatable(c.nameKey()).getString()).toList()), Math.round(PactSigils.MATCHED_BONUS * 100)).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("pact.lycanitesmobs.sigil.use").withStyle(ChatFormatting.GRAY));
    }
}
