package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.capabilities.entity.ExtendedPlayer;
import com.lycanitesmobs.core.data.info.element.ElementInfo;
import com.lycanitesmobs.core.data.info.item.ItemConfig;
import com.lycanitesmobs.core.data.info.projectile.ProjectileInfo;
import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import com.lycanitesmobs.core.entity.base.BaseProjectileEntity;
import com.lycanitesmobs.core.entity.base.TameableCreatureEntity;
import com.lycanitesmobs.core.data.info.creature.CreatureInfo;
import com.lycanitesmobs.core.item.consumable.entity.ChargeItem;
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
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.item.ItemStack;
import java.util.Map;
import java.util.Set;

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
    private static final ResourceLocation STORM_JUMP = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_stormcaller_jump");
    private static final ResourceLocation PET_HEALTH = ResourceLocation.fromNamespaceAndPath(LycanitesMobs.MODID, "pact_pet_health");
    private static final String PROJECTILE_POWER = "LycanitesPactPower";
    private static final String PROJECTILE_CLASS = "LycanitesPactClass";

    /** Empowered casts (an element charge in the offhand): damage, healing and durations x1.5, one extra projectile. **/
    public static final float EMPOWER_POWER = 1.5F;
    /** Element matchups for ability damage: strong = +25%, same element = -25% (resisted). **/
    public static final float ELEMENT_STRONG = 1.25F;
    public static final float ELEMENT_RESISTED = 0.75F;
    /** Pets sharing an element with their owner's class: +15% health and damage. Summons of the class's elements cost 25% less spirit/focus. **/
    public static final float PET_BONUS = 0.15F;
    public static final float SUMMON_COST_FACTOR = 0.75F;
    /** Taming creatures of the class's elements: reputation per treat x1.5. **/
    public static final float TAMING_BONUS = 1.5F;

    /**
     * Opposed element groups: each side deals +25% Pact ability damage to the other. Fire against water, light against
     * dark, earth against sky, and poison against the living elements.
     */
    private static final List<Set<String>[]> OPPOSED = List.of(
            pair(Set.of("fire", "lava"), Set.of("water", "frost")),
            pair(Set.of("order", "aether"), Set.of("chaos", "shadow", "nether", "void")),
            pair(Set.of("earth", "quake"), Set.of("air", "arcane")),
            pair(Set.of("poison"), Set.of("aether", "water", "earth")));

    @SuppressWarnings("unchecked")
    private static Set<String>[] pair(Set<String> a, Set<String> b) {
        return new Set[] {a, b};
    }

    /** True if a creature element is opposed to (weak against) any of the class's elements. **/
    public static boolean isOpposed(PactClass pactClass, String element) {
        for (Set<String>[] sides : OPPOSED) {
            for (int side = 0; side < 2; side++) {
                if (sides[1 - side].contains(element) && pactClass.elements().stream().anyMatch(sides[side]::contains)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Ability damage multiplier against a target from element matchups: 1.25 strong, 0.75 resisted, otherwise 1. **/
    public static float elementFactor(PactClass pactClass, LivingEntity target) {
        if (pactClass == null || !(target instanceof BaseCreatureEntity creature) || creature.getElements() == null) {
            return 1;
        }
        boolean strong = false;
        boolean resisted = false;
        for (ElementInfo element : creature.getElements()) {
            if (pactClass.hasElement(element.getName())) {
                resisted = true;
            } else if (isOpposed(pactClass, element.getName())) {
                strong = true;
            }
        }
        if (strong == resisted) {
            return 1;
        }
        return strong ? ELEMENT_STRONG : ELEMENT_RESISTED;
    }

    /** Spirit/focus cost multiplier for summoning or keeping a creature: cheaper when it shares an element with the class. **/
    public static float summonCostFactor(Player player, CreatureInfo creatureInfo) {
        if (player == null || creatureInfo == null) {
            return 1;
        }
        return sharesElement(player, creatureInfo.getElements()) ? SUMMON_COST_FACTOR : 1;
    }

    /** Elementals normally summon-only become tameable (with elemental treats) by a class sharing their element. **/
    public static boolean canPactTame(Player player, CreatureInfo creatureInfo) {
        return player != null && creatureInfo != null && creatureInfo.getCreatureType() != null
                && "elemental".equals(creatureInfo.getCreatureType().getName())
                && creatureInfo.getEntityClass() != null && com.lycanitesmobs.core.entity.base.TameableCreatureEntity.class.isAssignableFrom(creatureInfo.getEntityClass())
                && sharesElement(player, creatureInfo.getElements());
    }

    /** Extra trigger chance for imprinted parts that share an element with the player's class (see Imprints). **/
    public static final double IMPRINT_ELEMENT_BONUS = 0.15D;

    public static void register(IEventBus modEventBus) {
        PactData.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Pacts::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(Pacts::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Pacts::onDamagePost);
        NeoForge.EVENT_BUS.addListener(Pacts::onPlayerTick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> sync(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> sync(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> sync(event.getEntity()));
        PactTrials.register();
        PactArmor.register(modEventBus);
        com.lycanitesmobs.core.mobarmor.MobArmor.register(modEventBus);
    }

    /** Sends the player's Pact to their client (HUD cooldowns, Beastiary Pact page). Call after any change. **/
    public static void sync(Player player) {
        if (player == null) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new PactSyncPayload(PactData.get(serverPlayer).write()));
        }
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
    /**
     * Casts the ability in the slot (0-2, 3 = ultimate) if it's unlocked, off cooldown and spirit is available. A charge
     * of the class's element held in the offhand is spent to empower the cast. Bound boss sigils lower cooldowns or
     * spirit costs, or raise damage (PactSigils).
     */
    public static void cast(ServerPlayer player, int slot) {
        if (player.isSpectator() || !player.isAlive() || slot < 0 || slot > 3) {
            return;
        }
        PactData data = PactData.get(player);
        PactClass pactClass = data.getPactClass();
        if (pactClass == null) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.no_class").withStyle(ChatFormatting.GRAY));
            return;
        }
        PactAbility ability = pactClass.abilities().get(slot);
        if (!data.isUnlocked(ability)) {
            if (ability.isUltimate()) {
                actionBar(player, Component.translatable("pact.lycanitesmobs.message.trial_needed", Component.translatable(ability.nameKey())).withStyle(ChatFormatting.GRAY));
            } else {
                actionBar(player, Component.translatable("pact.lycanitesmobs.message.locked", Component.translatable(ability.nameKey()), ability.level()).withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        long now = player.level().getGameTime();
        long cooldownEnd = data.getCooldownEnd(slot);
        if (cooldownEnd > now) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.cooldown", Component.translatable(ability.nameKey()), (cooldownEnd - now + 19) / 20).withStyle(ChatFormatting.GRAY));
            return;
        }
        int spirit = Math.round(ability.spirit() * PactSigils.spiritFactor(data));
        ExtendedPlayer playerExt = ExtendedPlayer.getForPlayer(player);
        if (playerExt == null || (!player.isCreative() && !playerExt.useSpirit(spirit))) {
            actionBar(player, Component.translatable("pact.lycanitesmobs.message.spirit", Component.translatable(ability.nameKey()), spirit).withStyle(ChatFormatting.AQUA));
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        boolean staff = PactStaffItem.isHoldingOwn(player, pactClass); // the class staff empowers for free
        boolean empowered = staff || offhand.getItem() instanceof ChargeItem charge && sharesElement(pactClass, charge.getElements());
        if (empowered && !staff && !player.isCreative()) {
            offhand.shrink(1);
        }
        float power = (empowered ? EMPOWER_POWER : 1) * PactSigils.damageFactor(data);
        float duration = empowered ? EMPOWER_POWER : 1;
        data.setCooldownEnd(slot, now + Math.round(ability.cooldown() * PactSigils.cooldownFactor(data)));
        for (PactAction action : ability.actions()) {
            runAction(player, slot, action, power, duration, empowered);
        }
        player.level().playSound(null, player.blockPosition(), empowered ? SoundEvents.EVOKER_PREPARE_SUMMON : SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.7F, 1.2F);
        Component name = Component.translatable(ability.nameKey());
        actionBar(player, (empowered ? Component.translatable("pact.lycanitesmobs.message.empowered", name) : name.copy()).withColor(pactClass.color()));
        sync(player);
    }

    /** True if the class shares an element with any of these elements. **/
    public static boolean sharesElement(PactClass pactClass, List<ElementInfo> elements) {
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

    private static void runAction(ServerPlayer player, int slot, PactAction action, float power, float duration, boolean empowered) {
        Level level = player.level();
        PactClass pactClass = PactData.get(player).getPactClass();
        switch (action) {
            case PactAction.Projectile projectile -> fireProjectile(player, projectile, power, empowered ? 1 : 0);
            case PactAction.AreaEffect area -> {
                for (LivingEntity target : enemiesAround(player, player.position(), area.radius())) {
                    if (area.damage() > 0) {
                        target.hurt(player.damageSources().indirectMagic(player, player), area.damage() * power * elementFactor(pactClass, target));
                    }
                    if (area.knockUp() > 0) {
                        Vec3 away = target.position().subtract(player.position()).normalize().scale(0.6);
                        target.push(away.x, area.knockUp(), away.z);
                        target.hurtMarked = true;
                    }
                    applyEffects(target, area.effects(), duration);
                }
            }
            case PactAction.SelfEffect self -> applyEffects(player, self.effects(), duration);
            case PactAction.HealAllies heal -> {
                player.heal(heal.amount() * power);
                applyEffects(player, heal.effects(), duration);
                for (TameableCreatureEntity pet : petsAround(player, heal.radius())) {
                    pet.heal(heal.amount() * power);
                    applyEffects(pet, heal.effects(), duration);
                }
            }
            case PactAction.Ignite ignite -> {
                for (LivingEntity target : enemiesAround(player, player.position(), ignite.radius())) {
                    target.igniteForSeconds(ignite.seconds() * duration);
                }
            }
            case PactAction.PetEffect petEffect -> {
                for (TameableCreatureEntity pet : petsAround(player, petEffect.radius())) {
                    applyEffects(pet, petEffect.effects(), duration);
                }
            }
            case PactAction.Dash dash -> {
                Vec3 landing = dashTarget(player, dash.distance());
                player.teleportTo(landing.x, landing.y, landing.z);
                player.fallDistance = 0;
                if (dash.landingRadius() > 0) {
                    for (LivingEntity target : enemiesAround(player, landing, dash.landingRadius())) {
                        applyEffects(target, dash.landingEffects(), duration);
                        if (dash.landingFireSeconds() > 0) {
                            target.igniteForSeconds(dash.landingFireSeconds() * duration);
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
            case PactAction.Empower empower -> PactData.get(player).setEmpower(slot, level.getGameTime() + Math.round(empower.ticks() * duration));
        }
    }

    /** The player's tamed Lycanites creatures within radius. **/
    private static List<TameableCreatureEntity> petsAround(Player player, double radius) {
        return player.level().getEntitiesOfClass(TameableCreatureEntity.class, player.getBoundingBox().inflate(radius),
                pet -> pet.isAlive() && pet.isTamed() && pet.getPlayerOwner() == player);
    }

    private static void fireProjectile(ServerPlayer player, PactAction.Projectile action, float power, int extra) {
        ProjectileInfo info = ProjectileManager.getInstance().getProjectile(action.name());
        if (info == null) {
            com.lycanitesmobs.core.util.helpers.LMHelperClass.logWarningMessageOnce("[Pacts] Unknown projectile: " + action.name());
            return;
        }
        Level level = player.level();
        Vec3 firePos = new Vec3(player.getX(), player.getEyeY() - 0.2, player.getZ());
        int count = Math.max(1, action.count()) + extra;
        PactClass pactClass = PactData.get(player).getPactClass();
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
            // Read back in onIncomingDamage: empowered/sigil power and element matchups scale the hit.
            projectile.getPersistentData().putFloat(PROJECTILE_POWER, power);
            projectile.getPersistentData().putString(PROJECTILE_CLASS, pactClass == null ? "" : pactClass.id());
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
        applyEffects(target, effects, 1);
    }

    private static void applyEffects(LivingEntity target, List<PactAction.Effect> effects, float duration) {
        for (PactAction.Effect effect : effects) {
            var holder = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effect.id()));
            if (holder.isPresent()) {
                target.addEffect(new MobEffectInstance(holder.get(), Math.round(effect.ticks() * duration), effect.amplifier()));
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
            if (levelAfter == 3 && !data.hasUltimate()) {
                player.sendSystemMessage(Component.translatable("pact.lycanitesmobs.message.trial_ready",
                        Component.translatable(pactClass.abilities().get(3).nameKey())).withStyle(ChatFormatting.GOLD));
            }
        }
        sync(player);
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
            boolean fullSet = PactArmor.hasFullSet(player, pactClass);
            if (event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != player) {
                if (pactClass == PactClass.FROSTCALLER) {
                    attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, fullSet ? 1 : 0));
                    if (fullSet) {
                        attacker.setTicksFrozen(Math.min(attacker.getTicksRequiredToFreeze() + 60, attacker.getTicksFrozen() + 80));
                    }
                }
                if (fullSet && pactClass == PactClass.PYROMANCER) {
                    attacker.igniteForSeconds(4);
                }
                if (fullSet && pactClass == PactClass.VENOMANCER) {
                    attacker.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                }
            }
        }

        // Pact projectiles: empowered/sigil power and element matchups.
        Entity direct = event.getSource().getDirectEntity();
        if (direct != null && direct.getPersistentData().contains(PROJECTILE_POWER)) {
            PactClass casterClass = PactClass.byId(direct.getPersistentData().getString(PROJECTILE_CLASS));
            event.setAmount(event.getAmount() * direct.getPersistentData().getFloat(PROJECTILE_POWER) * elementFactor(casterClass, victim));
        }

        // Pets sharing an element with their owner's class hit harder.
        if (event.getSource().getEntity() instanceof TameableCreatureEntity pet && pet.isTamed() && pet.getPlayerOwner() instanceof Player owner
                && sharesElement(owner, pet.getElements())) {
            event.setAmount(event.getAmount() * (1 + PET_BONUS));
        }

        // Offensive passives:
        if (event.getSource().getEntity() instanceof Player player && player != victim) {
            PactClass pactClass = getClass(player);
            if (pactClass == PactClass.PALADIN && isUnholy(victim)) {
                event.setAmount(event.getAmount() * 1.25F);
            }
            if (pactClass == PactClass.ROGUE && event.getSource().getDirectEntity() == player && isBehind(player, victim)) {
                event.setAmount(event.getAmount() * (PactArmor.hasFullSet(player, pactClass) ? 1.7F : 1.4F));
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
        Entity source = event.getSource().getEntity();
        if (source == null || source.level().isClientSide || event.getSource().getDirectEntity() != source) {
            return;
        }
        ServerPlayer player;
        if (source instanceof ServerPlayer serverPlayer) {
            player = serverPlayer;
        } else if (source instanceof TameableCreatureEntity pet && pet.isTamed() && pet.getPlayerOwner() instanceof ServerPlayer owner) {
            player = owner; // pets share their owner's empowered hits
        } else {
            return;
        }
        PactData data = PactData.get(player);
        PactClass pactClass = data.getPactClass();
        if (pactClass == null) {
            return;
        }
        if (source == player && pactClass == PactClass.WARLOCK && event.getNewDamage() > 0) {
            player.heal(event.getNewDamage() * (PactArmor.hasFullSet(player, pactClass) ? 0.2F : 0.1F));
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
        boolean fullSet = PactArmor.hasFullSet(player, pactClass);
        setModifier(player.getAttribute(Attributes.ARMOR), WARDEN_ARMOR, pactClass == PactClass.WARDEN ? (fullSet ? 4 : 2) : 0, AttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), WARDEN_KNOCKBACK, pactClass == PactClass.WARDEN ? (fullSet ? 0.6 : 0.3) : 0, AttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), STORM_SPEED, pactClass == PactClass.STORMCALLER ? (fullSet ? 0.2 : 0.1) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setModifier(player.getAttribute(Attributes.JUMP_STRENGTH), STORM_JUMP, pactClass == PactClass.STORMCALLER && fullSet ? 0.2 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (pactClass == PactClass.VENOMANCER) {
            player.removeEffect(MobEffects.POISON);
            if (fullSet) {
                player.removeEffect(MobEffects.WITHER);
            }
        }
        if (fullSet && pactClass == PactClass.PALADIN && player.tickCount % 100 == 0) {
            player.heal(1);
        }

        // Pets sharing an element with the class: +15% health (checked every 5 seconds for pets nearby).
        if (player.tickCount % 100 == 0) {
            for (TameableCreatureEntity pet : petsAround(player, 48)) {
                boolean bonus = sharesElement(pactClass, pet.getElements());
                setModifier(pet.getAttribute(Attributes.MAX_HEALTH), PET_HEALTH, bonus ? PET_BONUS : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
                if (pet.getHealth() > pet.getMaxHealth()) {
                    pet.setHealth(pet.getMaxHealth());
                }
            }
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
