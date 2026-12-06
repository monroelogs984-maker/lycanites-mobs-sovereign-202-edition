package com.lycanitesmobs.client.mobarmor;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.client.manager.ModelManager;
import com.lycanitesmobs.client.obj.geometry.ObjPart;
import com.lycanitesmobs.client.obj.geometry.Vertex;
import com.lycanitesmobs.client.obj.model.ObjModel;
import com.lycanitesmobs.core.mobarmor.MobArmor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mob armour worn as pieces of the actual creature (2026-12-06, experimental): the creature's OBJ model is split by part
 * name and each group is auto-fitted onto a player bone: head parts become the helmet, body/wings/tail the chestplate
 * (arms, or a quadruped's front legs, on the arms), legs the leggings, feet/paws (or the lower legs) the boots. Drawn
 * with the creature's own texture. Both come from the resource manager, so a resource pack that replaces the creature
 * (Lycanite Redux) automatically changes the armour too. A slot with nothing to show falls back to the generated
 * placeholder armour layer.
 */
public class CreatureArmorRenderer {
    enum Bone { HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG }

    /** Where a group goes on a bone (bone space: blocks, y down) and how big it may be. **/
    record Target(Vector3f center, Vector3f size, float maxDepth) {}

    // Shell boxes ~30% bigger than the player's cubes (head 0.5, torso 0.5x0.75x0.25, limbs 0.25x0.75x0.25) so the
    // creature encloses the player. size.z is the minimum depth; maxDepth lets snouts, horns and wings stick out.
    static final Target HEAD = new Target(new Vector3f(0, -0.25F, 0), new Vector3f(0.68F, 0.66F, 0.66F), 1.1F);
    static final Target TORSO = new Target(new Vector3f(0, 0.375F, 0), new Vector3f(0.68F, 0.9F, 0.4F), 0.7F);
    static final Target RIGHT_ARM = new Target(new Vector3f(-0.0625F, 0.25F, 0), new Vector3f(0.36F, 0.86F, 0.36F), 0.55F);
    static final Target LEFT_ARM = new Target(new Vector3f(0.0625F, 0.25F, 0), new Vector3f(0.36F, 0.86F, 0.36F), 0.55F);
    static final Target LEG = new Target(new Vector3f(0, 0.36F, 0), new Vector3f(0.36F, 0.8F, 0.36F), 0.55F);
    static final Target TASSET = new Target(new Vector3f(0, 0.8F, 0), new Vector3f(0.68F, 0.5F, 0.4F), 0.7F);
    static final Target BOOT = new Target(new Vector3f(0, 0.6F, -0.03F), new Vector3f(0.38F, 0.36F, 0.4F), 0.6F);

    /** A fitted group of parts on one bone. **/
    static class Placement {
        final Bone bone;
        final List<ObjPart> parts;
        final Vector3f objCenter;
        final Vector3f scale;
        final boolean standUp;

        Placement(Bone bone, List<ObjPart> parts, Target target) {
            this.bone = bone;
            this.parts = parts;
            Vector3f min = new Vector3f(Float.MAX_VALUE), max = new Vector3f(-Float.MAX_VALUE);
            for (ObjPart part : parts) {
                if (part.mesh == null || part.mesh.vertices == null) {
                    continue;
                }
                for (Vertex vertex : part.mesh.vertices) {
                    min.min(new Vector3f(vertex.getPos().x(), vertex.getPos().y(), vertex.getPos().z()));
                    max.max(new Vector3f(vertex.getPos().x(), vertex.getPos().y(), vertex.getPos().z()));
                }
            }
            this.objCenter = new Vector3f(min).add(max).mul(0.5F);
            Vector3f size = new Vector3f(max).sub(min).max(new Vector3f(0.01F));
            // A long horizontal body (quadrupeds, dragons, worms) is stood upright to sit on the torso.
            this.standUp = bone == Bone.BODY && size.z > size.y * 1.4F;
            float w = size.x, h = this.standUp ? size.z : size.y, d = this.standUp ? size.y : size.z;
            // Fill the shell box side-to-side and top-to-bottom (so the creature covers the player), and give depth the
            // average of those scales, clamped so it still covers the player but may stick out up to maxDepth.
            float sx = target.size().x / w, sy = target.size().y / h;
            float sz = Math.max(target.size().z / d, Math.min((sx + sy) / 2, target.maxDepth() / d));
            this.scale = new Vector3f(sx, sy, sz);
            this.target = target;
        }

        final Target target;
    }

    /** A creature's model, texture and fitted placements per slot. Rebuilt after resource reloads. **/
    static class CreatureArmor {
        ObjModel model;
        ResourceLocation texture;
        final Map<EquipmentSlot, List<Placement>> slots = new EnumMap<>(EquipmentSlot.class);
    }

    private static final Map<String, CreatureArmor> CACHE = new HashMap<>();
    private static int cacheGeneration = -1;
    private static final Vector2f NO_OFFSET = new Vector2f();

    static CreatureArmor get(String creature) {
        if (cacheGeneration != ModelManager.reloadGeneration) {
            CACHE.clear();
            cacheGeneration = ModelManager.reloadGeneration;
        }
        return CACHE.computeIfAbsent(creature, CreatureArmorRenderer::build);
    }

    private static CreatureArmor build(String creature) {
        CreatureArmor armor = new CreatureArmor();
        var resources = Minecraft.getInstance().getResourceManager();
        ResourceLocation objLocation = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "modelparts/entity/" + creature + ".obj");
        armor.texture = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "textures/entity/" + creature + ".png");
        if (resources.getResource(objLocation).isEmpty() || resources.getResource(armor.texture).isEmpty()) {
            return armor;
        }
        try {
            armor.model = new ObjModel(objLocation, resources);
        } catch (Exception e) {
            return armor;
        }

        Map<Bone, List<ObjPart>> head = new EnumMap<>(Bone.class), chest = new EnumMap<>(Bone.class),
                legs = new EnumMap<>(Bone.class), feet = new EnumMap<>(Bone.class);
        List<ObjPart> bodyParts = new ArrayList<>();
        boolean quadruped = armor.model.objParts.stream().anyMatch(p -> p.getLowerName().contains("leg") && p.getLowerName().contains("front"));
        for (ObjPart part : armor.model.objParts) {
            String name = part.getLowerName();
            if (isEffect(name)) {
                continue;
            }
            boolean left = name.contains("left"), right = name.contains("right");
            boolean ear = name.startsWith("ear") || containsAny(name, "earleft", "earright", "leftear", "rightear");
            if (!containsAny(name, "leg", "foot", "feet", "paw") && (ear || containsAny(name, "head", "mouth", "jaw", "horn", "eye", "beak", "snout", "crown", "hair", "face", "mask", "antenna", "mandible", "hood"))) {
                add(head, Bone.HEAD, part);
            } else if (containsAny(name, "foot", "feet", "paw", "hoof", "toe")) {
                sided(feet, part, left, right, Bone.LEFT_LEG, Bone.RIGHT_LEG);
            } else if (containsAny(name, "leg", "thigh", "shin", "knee")) {
                if (quadruped && name.contains("front")) {
                    sided(chest, part, left, right, Bone.LEFT_ARM, Bone.RIGHT_ARM);
                } else {
                    sided(legs, part, left, right, Bone.LEFT_LEG, Bone.RIGHT_LEG);
                }
            } else if (containsAny(name, "arm", "hand", "claw", "fist", "pincer", "shoulder")) {
                if (left || right) {
                    sided(chest, part, left, right, Bone.LEFT_ARM, Bone.RIGHT_ARM);
                } else {
                    bodyParts.add(part);
                }
            } else {
                bodyParts.add(part); // body, torso, wings, tail, shell, neck and anything unnamed
            }
        }
        // A tail makes the body group long and thin; leave it off when the creature has other body parts. Legless
        // creatures (serpents, fish) wear it as the leggings instead, hanging from the waist.
        List<ObjPart> tails = new ArrayList<>();
        if (bodyParts.size() > 1 && bodyParts.stream().anyMatch(p -> !p.getLowerName().contains("tail"))) {
            bodyParts.stream().filter(p -> p.getLowerName().contains("tail")).forEach(tails::add);
            bodyParts.removeAll(tails);
        }
        if (!bodyParts.isEmpty()) {
            chest.put(Bone.BODY, bodyParts);
        }

        List<Placement> headPlacements = new ArrayList<>();
        if (head.containsKey(Bone.HEAD)) {
            headPlacements.add(new Placement(Bone.HEAD, head.get(Bone.HEAD), HEAD));
        } else if (!bodyParts.isEmpty() && legs.isEmpty() && !chest.containsKey(Bone.LEFT_ARM)) {
            headPlacements.add(new Placement(Bone.HEAD, bodyParts, HEAD)); // limbless creatures (slimes, wisps): the whole body as a hat
        }
        armor.slots.put(EquipmentSlot.HEAD, headPlacements);

        List<Placement> chestPlacements = new ArrayList<>();
        if (chest.containsKey(Bone.BODY)) chestPlacements.add(new Placement(Bone.BODY, chest.get(Bone.BODY), TORSO));
        if (chest.containsKey(Bone.RIGHT_ARM)) chestPlacements.add(new Placement(Bone.RIGHT_ARM, chest.get(Bone.RIGHT_ARM), RIGHT_ARM));
        if (chest.containsKey(Bone.LEFT_ARM)) chestPlacements.add(new Placement(Bone.LEFT_ARM, chest.get(Bone.LEFT_ARM), LEFT_ARM));
        armor.slots.put(EquipmentSlot.CHEST, chestPlacements);

        List<Placement> legPlacements = new ArrayList<>();
        for (Bone bone : new Bone[] {Bone.RIGHT_LEG, Bone.LEFT_LEG}) {
            if (legs.containsKey(bone)) legPlacements.add(new Placement(bone, legs.get(bone), LEG));
        }
        if (legPlacements.isEmpty() && !tails.isEmpty()) {
            legPlacements.add(new Placement(Bone.BODY, tails, TASSET));
        }
        armor.slots.put(EquipmentSlot.LEGS, legPlacements);

        List<Placement> feetPlacements = new ArrayList<>();
        for (Bone bone : new Bone[] {Bone.RIGHT_LEG, Bone.LEFT_LEG}) {
            List<ObjPart> source = feet.containsKey(bone) ? feet.get(bone) : legs.get(bone);
            if (source != null) feetPlacements.add(new Placement(bone, source, BOOT));
        }
        armor.slots.put(EquipmentSlot.FEET, feetPlacements);
        return armor;
    }

    /** Parts drawn by other render layers with other textures (glows, flames, saddles) or that aren't the creature. **/
    private static boolean isEffect(String name) {
        return containsAny(name, "effect", "glow", "aura", "overlay", "fire", "flame", "pulse", "saddle", "particle", "light", "shadowfire");
    }

    private static boolean containsAny(String name, String... words) {
        for (String word : words) {
            if (name.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static void add(Map<Bone, List<ObjPart>> map, Bone bone, ObjPart part) {
        map.computeIfAbsent(bone, b -> new ArrayList<>()).add(part);
    }

    /** Left/right parts go to their side; unsided ones (a single tail-leg, a central foot) to both sides. **/
    private static void sided(Map<Bone, List<ObjPart>> map, ObjPart part, boolean left, boolean right, Bone leftBone, Bone rightBone) {
        if (left || !right) add(map, leftBone, part);
        if (right || !left) add(map, rightBone, part);
    }

    /** True if this creature has something to show in this slot (otherwise the placeholder layer is used). **/
    static boolean hasPieces(String creature, EquipmentSlot slot) {
        CreatureArmor armor = get(creature);
        return armor.model != null && !armor.slots.getOrDefault(slot, List.of()).isEmpty();
    }

    /** The armour piece: renders the slot's fitted creature parts on the posed bones of the original armour model. **/
    static class PieceModel extends Model {
        HumanoidModel<?> original;
        CreatureArmor armor;
        EquipmentSlot slot;

        PieceModel() {
            super(RenderType::armorCutoutNoCull);
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color) {
            if (this.armor == null || this.armor.model == null) {
                return;
            }
            Vector4f tint = new Vector4f(((color >> 16) & 0xFF) / 255F, ((color >> 8) & 0xFF) / 255F, (color & 0xFF) / 255F, ((color >>> 24) & 0xFF) / 255F);
            for (Placement placement : this.armor.slots.getOrDefault(this.slot, List.of())) {
                poseStack.pushPose();
                bone(this.original, placement.bone).translateAndRotate(poseStack);
                poseStack.translate(placement.target.center().x, placement.target.center().y, placement.target.center().z);
                poseStack.scale(placement.scale.x, placement.scale.y, placement.scale.z);
                poseStack.mulPose(Axis.XP.rotationDegrees(180)); // OBJ y-up, facing +Z -> entity model space (as CreatureObjModel)
                if (placement.standUp) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(90)); // lay the creature's back against the chest
                }
                poseStack.translate(-placement.objCenter.x, -placement.objCenter.y, -placement.objCenter.z);
                for (ObjPart part : placement.parts) {
                    this.armor.model.renderPart(consumer, poseStack.last().normal(), poseStack.last().pose(), light, 0, part, tint, NO_OFFSET);
                }
                poseStack.popPose();
            }
        }

        private static ModelPart bone(HumanoidModel<?> model, Bone bone) {
            return switch (bone) {
                case HEAD -> model.head;
                case BODY -> model.body;
                case RIGHT_ARM -> model.rightArm;
                case LEFT_ARM -> model.leftArm;
                case RIGHT_LEG -> model.rightLeg;
                case LEFT_LEG -> model.leftLeg;
            };
        }
    }

    /** ClientSetup: one client extension per mob armour item. **/
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        MobArmor.TEXTURE_HOOK = (entry, slot) -> hasPieces(entry.creature(), slot) ? get(entry.creature()).texture : null;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof MobArmor.MobArmorItem armorItem)) {
                continue;
            }
            String creature = armorItem.entry.creature();
            PieceModel piece = new PieceModel();
            event.registerItem(new IClientItemExtensions() {
                @Override
                public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                    if (!hasPieces(creature, slot)) {
                        return original;
                    }
                    piece.original = original;
                    piece.armor = get(creature);
                    piece.slot = slot;
                    return piece;
                }

            }, armorItem);
        }
    }
}
