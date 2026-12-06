package com.lycanitesmobs.client.model.item;

import com.lycanitesmobs.client.manager.TextureManager;
import com.lycanitesmobs.client.renderer.layer.item.LayerItem;
import com.lycanitesmobs.core.item.equipment.ItemEquipmentPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector4f;

public class ModelEquipmentPart extends ItemObjModel {
    /**
     * Constructor
     *
     * @param equipmentPart The equipment part item to render.
     */
    public ModelEquipmentPart(ItemEquipmentPart equipmentPart) {
        this.initModel("equipmentpart_" + equipmentPart.getModelName(), "equipment/" + equipmentPart.getModelName());
    }

    /**
     * Gets the texture for the provided item and layer.
     *
     * @param itemStack The item to get the texture for.
     * @param layer     The later to get the texture for, null for the base layer.
     * @return The texture to render.
     */
    @Override
    public ResourceLocation getTexture(ItemStack itemStack, LayerItem layer) {
        if (!(itemStack.getItem() instanceof ItemEquipmentPart)) {
            return null;
        }
        ItemEquipmentPart itemEquipmentPart = (ItemEquipmentPart) itemStack.getItem();

        String suffix = "";
        if (layer != null && layer.textureSuffix != null && !layer.textureSuffix.isEmpty()) {
            suffix = "_" + layer.textureSuffix;
        }

        String folder = this.useAlternateTextures(itemEquipmentPart) ? "redux/" : "";
        String textureName = folder + itemEquipmentPart.itemName.toLowerCase().replace("equipmentpart_", "") + suffix;
        if (TextureManager.getTexture(textureName) == null)
            TextureManager.addTexture(textureName, "textures/equipment/" + textureName + ".png");
        return TextureManager.getTexture(textureName);
    }

    private int checkedGeneration = -1;
    private boolean alternateTextures = false;

    /**
     * S202: a part that borrows another part's model (modelName) has its texture painted for that model's UV layout. When
     * a resource pack (Lycanite Redux) replaces the donor's texture, it replaces the donor's model too, so the part
     * switches to its textures/equipment/redux/ variant, painted for that pack's layout. Rechecked after every reload.
     */
    private boolean useAlternateTextures(ItemEquipmentPart part) {
        String own = part.itemName.replace("equipmentpart_", "");
        if (own.equals(part.getModelName())) {
            return false;
        }
        if (this.checkedGeneration != com.lycanitesmobs.client.manager.ModelManager.reloadGeneration) {
            this.checkedGeneration = com.lycanitesmobs.client.manager.ModelManager.reloadGeneration;
            var resources = net.minecraft.client.Minecraft.getInstance().getResourceManager();
            var donor = resources.getResource(ResourceLocation.fromNamespaceAndPath(com.lycanitesmobs.LycanitesMobs.MODID, "textures/equipment/" + part.getModelName() + ".png"));
            var mine = resources.getResource(ResourceLocation.fromNamespaceAndPath(com.lycanitesmobs.LycanitesMobs.MODID, "textures/equipment/" + own + ".png"));
            var alternate = resources.getResource(ResourceLocation.fromNamespaceAndPath(com.lycanitesmobs.LycanitesMobs.MODID, "textures/equipment/redux/" + own + ".png"));
            this.alternateTextures = donor.isPresent() && mine.isPresent() && alternate.isPresent()
                    && !donor.get().sourcePackId().equals(mine.get().sourcePackId());
        }
        return this.alternateTextures;
    }

    /**
     * Gets the render color for the provided item and layer.
     *
     * @param partName  The name of the model part to render.
     * @param itemStack The item to get the texture for.
     * @param layer     The later to get the texture for, null for the base layer.
     * @param loop      The render animation tick for looping effects.
     * @return The part color to render.
     */
    @Override
    public Vector4f getPartColor(String partName, ItemStack itemStack, LayerItem layer, float loop) {
        if (!(itemStack.getItem() instanceof ItemEquipmentPart)) {
            return super.getPartColor(partName, itemStack, layer, loop);
        }
        ItemEquipmentPart itemEquipmentPart = (ItemEquipmentPart) itemStack.getItem();

        if (layer != null) {
            return layer.getPartColor(partName, itemStack, loop);
        }

        return new Vector4f(1, 1, 1, 1);
    }
}
