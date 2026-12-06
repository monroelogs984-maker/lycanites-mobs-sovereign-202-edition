package com.lycanitesmobs.core.mobarmor;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.item.equipment.ItemEquipmentPart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.stream.Stream;

/**
 * Recipe ingredient: a specific equipment part of at least a given level (mob armour needs level 2+ parts).
 * JSON: {"type": "lycanitesmobs:part_level", "item": "lycanitesmobs:equipmentpart_wargskull", "level": 2}
 */
public record PartLevelIngredient(Item item, int level) implements ICustomIngredient {
    public static final MapCodec<PartLevelIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(PartLevelIngredient::item),
            Codec.INT.optionalFieldOf("level", 2).forGetter(PartLevelIngredient::level)
    ).apply(instance, PartLevelIngredient::new));

    public static final DeferredRegister<IngredientType<?>> INGREDIENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, LycanitesMobs.MODID);
    public static final DeferredHolder<IngredientType<?>, IngredientType<PartLevelIngredient>> TYPE = INGREDIENT_TYPES.register("part_level", () -> new IngredientType<>(CODEC));

    public static void register(IEventBus modEventBus) {
        INGREDIENT_TYPES.register(modEventBus);
    }

    @Override
    public boolean test(ItemStack stack) {
        return stack.is(this.item) && this.item instanceof ItemEquipmentPart part && part.getPartLevel(stack) >= this.level;
    }

    /** What JEI and the recipe book show: the part at the required level. **/
    @Override
    public Stream<ItemStack> getItems() {
        ItemStack stack = new ItemStack(this.item);
        if (this.item instanceof ItemEquipmentPart part) {
            part.setLevel(stack, Math.max(this.level, part.getPartLevel(stack)));
        }
        return Stream.of(stack);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return TYPE.get();
    }
}
