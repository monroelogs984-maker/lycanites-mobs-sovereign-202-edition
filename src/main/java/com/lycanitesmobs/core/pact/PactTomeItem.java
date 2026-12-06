package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.block.special.BlockSummoningPedestal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * A Pact Tome for one class. Use it on a Summoning Pedestal to join the class. Switching from another class also
 * consumes one typed Soulstone (Demon, Undead, ...; not the plain craftable one) from the inventory, and class
 * experience starts over.
 */
public class PactTomeItem extends Item {
    protected final PactClass pactClass;

    public PactTomeItem(Properties properties, PactClass pactClass) {
        super(properties);
        this.pactClass = pactClass;
    }

    public PactClass getPactClass() {
        return this.pactClass;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof BlockSummoningPedestal)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        PactData data = PactData.get(serverPlayer);
        PactClass current = data.getPactClass();
        if (current == this.pactClass) {
            // Your own class's tome on a pedestal starts the Pact Trial (level 3) that unlocks the ultimate.
            if (data.getLevel() >= 3 && !data.hasUltimate()) {
                return PactTrials.start(serverPlayer, this.pactClass, context.getClickedPos().above()) ? InteractionResult.CONSUME : InteractionResult.FAIL;
            }
            serverPlayer.displayClientMessage(Component.translatable("pact.lycanitesmobs.message.already", Component.translatable(this.pactClass.nameKey())).withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }
        if (current != null && !player.isCreative()) {
            int soulstoneSlot = findTypedSoulstone(serverPlayer);
            if (soulstoneSlot < 0) {
                serverPlayer.displayClientMessage(Component.translatable("pact.lycanitesmobs.message.need_soulstone", Component.translatable(current.nameKey())).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            serverPlayer.getInventory().getItem(soulstoneSlot).shrink(1);
        }
        data.setPactClass(this.pactClass);
        Pacts.sync(serverPlayer);
        if (!player.isCreative()) {
            context.getItemInHand().shrink(1);
        }
        serverPlayer.sendSystemMessage(Component.translatable("pact.lycanitesmobs.message.joined", Component.translatable(this.pactClass.nameKey()),
                Component.translatable(this.pactClass.abilities().get(0).nameKey())).withColor(this.pactClass.color()));
        context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        return InteractionResult.CONSUME;
    }

    /** Inventory slot of a typed soulstone (lycanitesmobs:soulstone_<type>), or -1. **/
    private static int findTypedSoulstone(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (LycanitesMobs.MODID.equals(id.getNamespace()) && id.getPath().startsWith("soulstone_")) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("pact.lycanitesmobs.tome.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("pact.lycanitesmobs.tome.elements", String.join(", ", this.pactClass.elements().stream()
                .map(e -> Character.toUpperCase(e.charAt(0)) + e.substring(1)).toList())).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("pact.lycanitesmobs.tome.passive").append(" ").append(Component.translatable(this.pactClass.passiveKey())).withStyle(ChatFormatting.GOLD));
        for (PactAbility ability : this.pactClass.abilities()) {
            Component prefix = ability.isUltimate() ? Component.translatable("pact.lycanitesmobs.tome.ultimate") : Component.literal(ability.level() + ".");
            tooltip.add(Component.empty().append(prefix).append(" ").append(Component.translatable(ability.nameKey())).append(": ")
                    .append(Component.translatable(ability.descriptionKey())).withStyle(ability.isUltimate() ? ChatFormatting.GOLD : ChatFormatting.DARK_AQUA));
        }
        tooltip.add(Component.translatable("pact.lycanitesmobs.tome.trial").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("pact.lycanitesmobs.tome.empower").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("pact.lycanitesmobs.tome.switch").withStyle(ChatFormatting.DARK_GRAY));
    }
}
