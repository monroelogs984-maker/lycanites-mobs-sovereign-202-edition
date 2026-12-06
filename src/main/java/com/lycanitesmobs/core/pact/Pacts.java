package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.capabilities.entity.ExtendedPlayer;
import com.lycanitesmobs.core.data.info.element.ElementInfo;
import com.lycanitesmobs.core.data.info.item.ItemConfig;
import com.lycanitesmobs.core.data.info.projectile.ProjectileInfo;
import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import com.lycanitesmobs.core.entity.base.BaseProjectileEntity;
import com.lycanitesmobs.core.entity.base.TameableCreatureEntity;
import com.lycanitesmobs.core.manager.DeferredLevelActionManager;
import com.lycanitesmobs.core.manager.ProjectileManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * S202 Pacts: element classes. Join with a Pact Tome on a Summoning Pedestal (PactTomeItem), level up by killing
 * Lycanites creatures that share an element with the class, cast with the three Pact keys (PactCastPayload).
 * Abilities spend Lycanites spirit, so spirit held by summoned pets limits casting.
 */
public class Pacts {
    private static final ResourceLocation WARDEN_ARMOR = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_warden_armor");
    private static final ResourceLocation WARDEN_KNOCKBACK = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_warden_knockback");
    private static final ResourceLocation STORM_SPEED = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_stormcaller_speed");

    /** Extra trigger chance for imprinted parts that share an element with the player's class (see Imprints). **/
    public static final double IMPRINT_ELEMENT_BONUS = 0.15D;

    public static void register(IEventBus modEventBus) {
        PactData.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Pacts::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(Pacts::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Pacts::onDamagePost);
        NeoForge.EVENT_BUS.addListener(Pacts::onPlayerTick);
    }

    public static int level2Experience() {
        return ItemConfig.getPactLevel2Experience();
    }

    public static int level3Experience() {
        return Math.max(ItemConfig.getPactLevel3Experience(), level2Experience() + 1);
    }

    public static PactClass getClass(Player player) {
        return PactData.get(player).getPactClass();
    }

    /** True if the player's class shares an element with any of these elements. **/
    public static boolean sharesElement(Player player, List<ElementInfo> elements) {
        PactClass pactClass = getClass(player);
        if (pactClass == null || elements == null) {
            return false;
        }
        for (ElementInfo element : elements) {
            if (pactClass.hasElement(element.getName())) {
                return true;
            }
        }
        return false;
    }

    private static void actionBar(Player player, Component message) {
        player.displayClientMessage(message, true);
    }


    // ==================================================
    //                      Casting
    // ==================================================
    /** Casts the ability in the slot (0-2) if the player has the class level, the cooldown is over and spirit is available. **/
    public static void cast(ServerPlayer player, int slot) {
        if (player.isSpectator() || !player.isAlive() || slot < 0 || slot > 2) {
            return;
        }
        PactData data = PactData.get(player);
        PactClass pactClass = data.getPactClass();
        if (pactClass == null) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.no_class").withStyle(ChatFormatting.GRAY));
            return;
        }
        PactAbility ability = pactClass.abilities().get(slot);
        if (data.getLevel() < ability.level()) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.locked", Component.translatable(ability.nameKey()), ability.level()).withStyle(ChatFormatting.GRAY));
            return;
        }
        long now = player.level().getGameTime();
        long cooldownEnd = data.getCooldownEnd(slot);
        if (cooldownEnd > now) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.cooldown", Component.translatable(ability.nameKey()), (cooldownEnd - now + 19) / 20).withStyle(ChatFormatting.GRAY));
            return;
        }
        ExtendedPlayer playerExt = ExtendedPlayer.getForPlayer(player);
        if (playerExt == null || (!player.isCreative() && !playerExt.useSpirit(ability.spirit()))) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.spirit", Component.translatable(ability.nameKey()), ability.spirit()).withStyle(ChatFormatting.AQUA));
            return;
        }
        data.setCooldownEnd(slot, now + ability.cooldown());
        for (PactAction action : ability.actions()) {
            runAction(player, slot, action);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.7F, 1.2F);
        actionBar(player, Component.translatable(ability.nameKey()).withColor(pactClass.color()));
    }

    private static void runAction(ServerPlayer player, int slot, PactAction action) {
        Level level = player.level();
        switch (action) {
            case PactAction.Projectile projectile -> fireProjectile(player, projectile);
            case PactAction.AreaEffect area -> {
                for (LivingEntity target : enemiesAround(player, player.position(), area.radius())) {
                    if (area.damage() > 0) {
                        target.hurt(player.damageSources().indirectMagic(player, player), area.damage());
                    }
                    if (area.knockUp() > 0) {
                        Vec3 away = target.position().subtract(player.position()).normalize().scale(0.6);
                        target.push(away.x, area.knockUp(), away.z);
                        target.hurtMarked = true;
                    }
                    applyEffects(target, area.effects());
                }
            }
            case PactAction.SelfEffect self -> applyEffects(player, self.effects());
            case PactAction.HealAllies heal -> {
                player.heal(heal.amount());
                applyEffects(player, heal.effects());
                for (TameableCreatureEntity pet : level.getEntitiesOfClass(TameableCreatureEntity.class, player.getBoundingBox().inflate(heal.radius()),
                        pet -> pet.isTamed() && pet.getPlayerOwner() == player)) {
                    pet.heal(heal.amount());
                    applyEffects(pet, heal.effects());
                }
            }
            case PactAction.Dash dash -> {
                Vec3 landing = dashTarget(player, dash.distance());
                player.teleportTo(landing.x, landing.y, landing.z);
                player.fallDistance = 0;
                if (dash.landingRadius() > 0) {
                    for (LivingEntity target : enemiesAround(player, landing, dash.landingRadius())) {
                        applyEffects(target, dash.landingEffects());
                        if (dash.landingFireSeconds() > 0) {
                            target.igniteForSeconds(dash.landingFireSeconds());
                        }
                    }
                }
            }
            case PactAction.Launch launch -> {
                Vec3 look = player.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0, look.z).normalize().scale(launch.forward());
                player.setDeltaMovement(flat.x, launch.up(), flat.z);
                player.hurtMarked = true;
                player.fallDistance = 0;
            }
            case PactAction.HealthCost cost -> player.setHealth(Math.max(1, player.getHealth() - cost.amount()));
            case PactAction.DropAggro drop -> {
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(drop.radius()), mob -> mob.getTarget() == player)) {
                    mob.setTarget(null);
                    mob.setLastHurtByMob(null);
                }
            }
            case PactAction.Empower empower -> PactData.get(player).setEmpower(slot, level.getGameTime() + empower.ticks());
        }
    }

    private static void fireProjectile(ServerPlayer player, PactAction.Projectile action) {
        ProjectileInfo info = ProjectileManager.getInstance().getProjectile(action.name());
        if (info == null) {
            com.lycanitesmobs.core.util.helpers.LMHelperClass.logWarningMessageOnce("[Pacts] Unknown projectile: " + action.name());
            return;
        }
        Level level = player.level();
        Vec3 firePos = new Vec3(player.getX(), player.getEyeY() - 0.2, player.getZ());
        int count = Math.max(1, action.count());
        for (int i = 0; i < count; i++) {
            float yaw = player.getYRot();
            float pitch = player.getXRot();
            if ("spread".equals(action.pattern()) && count > 1) {
                yaw += (float) ((player.getRandom().nextDouble() - 0.5) * 20);
                pitch += (float) ((player.getRandom().nextDouble() - 0.5) * 6);
            } else if ("ring".equals(action.pattern()) && count > 1) {
                yaw += 360F / count * i;
            }
            BaseProjectileEntity projectile = info.createProjectile(level, player);
            projectile.setPos(firePos.x, firePos.y, firePos.z);
            projectile.shootFromRotation(player, pitch, yaw, 0, (float) info.getVelocity(), 0);
            projectile.setOwner(player);
            projectile.setBonusDamage(action.bonusDamage());
            DeferredLevelActionManager.spawnEntity(level, player.blockPosition(), null, projectile);
        }
    }

    /** The furthest free spot along the look direction (flattened), checked in half-block steps. **/
    private static Vec3 dashTarget(ServerPlayer player, double distance) {
        Vec3 look = player.getLookAngle();
        Vec3 step = new Vec3(look.x, 0, look.z).normalize().scale(0.5);
        Vec3 position = player.position();
        for (double travelled = 0.5; travelled <= distance; travelled += 0.5) {
            Vec3 next = position.add(step);
            AABB box = player.getBoundingBox().move(next.subtract(player.position()));
            if (!player.level().noCollision(player, box)) {
                break;
            }
            position = next;
        }
        return position;
    }

    /** Hostile creatures around a point: monsters, untamed aggressive Lycanites creatures, and anything targeting the caster. **/
    private static List<LivingEntity> enemiesAround(ServerPlayer player, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return player.level().getEntitiesOfClass(LivingEntity.class, box, entity -> {
            if (entity == player || !entity.isAlive() || entity instanceof Player || entity instanceof ArmorStand) {
                return false;
            }
            if (entity.distanceToSqr(center) > radius * radius) {
                return false;
            }
            if (entity instanceof TameableCreatureEntity tameable && tameable.isTamed()) {
                return false;
            }
            if (entity instanceof BaseCreatureEntity creature && creature.isMinion() && creature.getOwner() == player) {
                return false;
            }
            if (entity instanceof Enemy) {
                return true;
            }
            if (entity instanceof BaseCreatureEntity creature && creature.isAggressive()) {
                return true;
            }
            return entity instanceof Mob mob && mob.getTarget() == player;
        });
    }

    private static void applyEffects(LivingEntity target, List<PactAction.Effect> effects) {
        for (PactAction.Effect effect : effects) {
            var holder = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effect.id()));
            if (holder.isPresent()) {
                target.addEffect(new MobEffectInstance(holder.get(), effect.ticks(), effect.amplifier()));
            }
        }
    }


    // ==================================================
    //                 Experience (kills)
    // ==================================================
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof BaseCreatureEntity creature) || creature.level().isClientSide) {
            return;
        }
        ServerPlayer player = null;
        Entity killer = event.getSource().getEntity();
        if (killer instanceof ServerPlayer serverPlayer) {
            player = serverPlayer;
        } else if (killer instanceof TameableCreatureEntity pet && pet.getPlayerOwner() instanceof ServerPlayer owner) {
            player = owner;
        }
        if (player == null || creature.isTamed() || creature.isMinion()) {
            return;
        }
        PactData data = PactData.get(player);
        PactClass pactClass = data.getPactClass();
        if (pactClass == null || !sharesElement(player, creature.getElements())) {
            return;
        }
        int levelBefore = data.getLevel();
        data.setExperience(data.getExperience() + (creature.isBoss() ? ItemConfig.getPactBossExperience() : 1));
        int levelAfter = data.getLevel();
        if (levelAfter > levelBefore) {
            PactAbility unlocked = pactClass.abilities().get(levelAfter - 1);
            player.sendSystemMessage(Component.translatable("pact.lycanitesmobs.message.level_up",
                    Component.translatable(pactClass.nameKey()), levelAfter, Component.translatable(unlocked.nameKey())).withColor(pactClass.color()));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
    }


    // ==================================================
    //                      Passives
    // ==================================================
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }

        // Defensive passives:
        if (victim instanceof Player player) {
            PactClass pactClass = getClass(player);
            if (pactClass == PactClass.STORMCALLER && event.getSource().is(DamageTypeTags.IS_FALL)) {
                event.setCanceled(true);
                return;
            }
            if (pactClass == PactClass.PYROMANCER && event.getSource().is(DamageTypeTags.IS_FIRE)) {
                event.setCanceled(true);
                return;
            }
            if (pactClass == PactClass.FROSTCALLER && event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != player) {
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
        }

        // Offensive passives:
        if (event.getSource().getEntity() instanceof Player player && player != victim) {
            PactClass pactClass = getClass(player);
            if (pactClass == PactClass.PALADIN && isUnholy(victim)) {
                event.setAmount(event.getAmount() * 1.25F);
            }
            if (pactClass == PactClass.ROGUE && event.getSource().getDirectEntity() == player && isBehind(player, victim)) {
                event.setAmount(event.getAmount() * 1.4F);
            }
        }
    }

    /** Undead (vanilla tag) or a Lycanites demon/undead creature. **/
    private static boolean isUnholy(LivingEntity target) {
        if (target.getType().is(EntityTypeTags.UNDEAD)) {
            return true;
        }
        if (target instanceof BaseCreatureEntity creature && creature.getCreatureInfo() != null && creature.getCreatureInfo().getCreatureType() != null) {
            String type = creature.getCreatureInfo().getCreatureType().getName();
            return "demon".equalsIgnoreCase(type) || "undead".equalsIgnoreCase(type);
        }
        return false;
    }

    /** True if the attacker stands behind the target (outside its front 180 degrees, with some margin). **/
    private static boolean isBehind(Player attacker, LivingEntity target) {
        Vec3 facing = Vec3.directionFromRotation(0, target.getYHeadRot());
        Vec3 toAttacker = attacker.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        return facing.dot(toAttacker) < -0.3;
    }

    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player) {
            return;
        }
        PactData data = PactData.get(player);
        PactClass pactClass = data.getPactClass();
        if (pactClass == null) {
            return;
        }
        if (pactClass == PactClass.WARLOCK && event.getNewDamage() > 0) {
            player.heal(event.getNewDamage() * 0.1F);
        }
        int empowerSlot = data.getEmpowerAbility();
        if (empowerSlot >= 0 && data.getEmpowerEnd() > player.level().getGameTime()) {
            for (PactAction action : pactClass.abilities().get(empowerSlot).actions()) {
                if (action instanceof PactAction.Empower empower) {
                    applyEffects(event.getEntity(), empower.effects());
                }
            }
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        PactClass pactClass = getClass(player);
        setModifier(player.getAttribute(Attributes.ARMOR), WARDEN_ARMOR, pactClass == PactClass.WARDEN ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), WARDEN_KNOCKBACK, pactClass == PactClass.WARDEN ? 0.3 : 0, AttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), STORM_SPEED, pactClass == PactClass.STORMCALLER ? 0.1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (pactClass == PactClass.VENOMANCER && player.hasEffect(MobEffects.POISON)) {
            player.removeEffect(MobEffects.POISON);
        }
    }

    private static void setModifier(AttributeInstance attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        if (attribute == null) {
            return;
        }
        if (amount == 0) {
            attribute.removeModifier(id);
        } else {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }
}
