package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.manager.ObjectManager;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

/**
 * Class armour: one creature-drop armour set per Pact class, ported from Glenn's Lycanites Kin (MIT) sets. Any player
 * can wear it; wearing your own class's full set strengthens the class passive (see Pacts):
 * Paladin heals 1 health every 5s, Rogue backstabs x1.7, Warlock lifesteal 20%, Pyromancer burns attackers, Frostcaller
 * slows attackers harder and freezes them, Warden +4 armour and +0.6 knockback resistance, Stormcaller +20% speed and
 * jump, Venomancer also ignores wither and poisons attackers.
 */
public class PactArmor {
    public enum Set {
        ROC_FEATHER(PactClass.PALADIN, "roc"),
        ARGUS_SCALE(PactClass.ROGUE, "argus"),
        REAPER_BONE(PactClass.WARLOCK, "reaper"),
        SALAMANDER_SCALE(PactClass.PYROMANCER, "salamander"),
        FROSTWEAVER_SILK(PactClass.FROSTCALLER, "frostweaver"),
        JOUSTE_SHELL(PactClass.WARDEN, "jouste"),
        IORAY_MEMBRANE(PactClass.STORMCALLER, "ioray"),
        VESPID_CHITIN(PactClass.VENOMANCER, "vespid");

        public final PactClass pactClass;
        public final String creature;
        DeferredHolder<ArmorMaterial, ArmorMaterial> material;

        Set(PactClass pactClass, String creature) {
            this.pactClass = pactClass;
            this.creature = creature;
        }

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    /** Iron-like protection with a little toughness; durability x22 (iron is x15). Repaired with the set's material. **/
    public static final int DURABILITY = 22;

    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, LycanitesMobs.MODID);

    static {
        for (Set set : Set.values()) {
            set.material = MATERIALS.register(set.id(), () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 2);
                        map.put(ArmorItem.Type.LEGGINGS, 5);
                        map.put(ArmorItem.Type.CHESTPLATE, 6);
                        map.put(ArmorItem.Type.HELMET, 2);
                        map.put(ArmorItem.Type.BODY, 5);
                    }),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, set.id()))),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, set.id()))),
                    1.0F,
                    0.0F));
        }
    }

    public static void register(IEventBus modEventBus) {
        MATERIALS.register(modEventBus);
    }

    /** Called from ItemManager: the 8 creature materials and their 32 armour pieces. **/
    public static void registerItems() {
        for (Set set : Set.values()) {
            ObjectManager.addItem(set.id(), () -> new Item(new Item.Properties()));
            for (ArmorItem.Type type : new ArmorItem.Type[] {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
                ObjectManager.addItem(set.id() + "_" + type.getName(), () -> new PactArmorItem(set, type,
                        new Item.Properties().durability(type.getDurability(DURABILITY))));
            }
        }
    }

    /** True if the player wears all four pieces of their class's set. **/
    public static boolean hasFullSet(Player player, PactClass pactClass) {
        if (pactClass == null) {
            return false;
        }
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(player.getItemBySlot(slot).getItem() instanceof PactArmorItem armor) || armor.set.pactClass != pactClass) {
                return false;
            }
        }
        return true;
    }

    public static class PactArmorItem extends ArmorItem {
        public final Set set;

        public PactArmorItem(Set set, Type type, Properties properties) {
            super(set.material, type, properties);
            this.set = set;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("pact.lycanitesmobs.armor.set", Component.translatable(this.set.pactClass.nameKey())).withColor(this.set.pactClass.color()));
            tooltip.add(Component.translatable("pact.lycanitesmobs.armor.bonus." + this.set.pactClass.id()).withStyle(ChatFormatting.GRAY));
        }
    }
}
