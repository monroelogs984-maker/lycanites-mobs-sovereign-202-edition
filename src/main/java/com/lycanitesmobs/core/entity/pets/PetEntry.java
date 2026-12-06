package com.lycanitesmobs.core.entity.pets;


import com.lycanitesmobs.core.capabilities.entity.ExtendedPlayer;
import com.lycanitesmobs.core.data.info.Variant;
import com.lycanitesmobs.core.data.info.creature.CreatureInfo;
import com.lycanitesmobs.core.data.info.creature.Subspecies;
import com.lycanitesmobs.core.entity.base.AgeableCreatureEntity;
import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import com.lycanitesmobs.core.entity.base.TameableCreatureEntity;
import com.lycanitesmobs.core.entity.util.CreatureStats;
import com.lycanitesmobs.core.manager.CreatureManager;
import com.lycanitesmobs.core.manager.DeferredLevelActionManager;
import com.lycanitesmobs.core.manager.PetManager;
import com.lycanitesmobs.core.util.helpers.LMHelperClass;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class PetEntry {
    private static final int SAFE_HOST_TELEPORT_RADIUS = 3;
    private static final int[] SAFE_HOST_TELEPORT_Y_OFFSETS = {0, 1, -1, 2, -2, 3};

    /**
     * The Pet Manager that this entry is added to, this can also be null.
     **/
    protected PetManager petManager;
    /**
     * The ID given to this entry by the PetManager.
     **/
    protected UUID petEntryID;
    /**
     * The type of entry this is. This should really always be set if this entry is to be added to a manager. This should only be set when the entry is instantiated and then kept the same.
     **/
    String type;
    /**
     * This is set to false if this entry has been removed. Used by PetManagers to auto-remove finished temporary entries.
     **/
    protected boolean active = true;

    /**
     * A timer used to count down to 0 for respawning.
     **/
    protected int respawnTime = 0;
    /**
     * The amount of time until respawn.
     **/
    protected int respawnTimeMax;
    /**
     * True if the entity has died and must wait to respawn.
     **/
    protected boolean isRespawning = false;
    /**
     * Counts how many times this entry has summoned its entity.
     **/
    protected int spawnCount = 0;
    /**
     * If true, this entry and it's entity will be marked as temporary where once the entity is gone, it will not respawn. The minion type sets this to true.
     **/
    protected boolean temporary = false;
    /**
     * For temporary entities, this will set how the long the entity will last before it despawns.
     **/
    protected int temporaryDuration = 5 * 20;
    /**
     * True if this entry should keep its entity spawned/respawned. False if the entity should be removed and not spawned. This can be turned on and off (such as for familiars).
     **/
    protected boolean spawningActive = true;

    /**
     * The entity that this entry belongs to.
     **/
    protected LivingEntity host;
    /**
     * The summon set to use when spawning, etc.
     **/
    protected SummonSet summonSet;
    /**
     * The current entity instance that this entry is using.
     **/
    protected Entity entity;
    /**
     * The current entity NBT data.
     **/
    protected CompoundTag entityNBT;
    /**
     * Entity update tick, this counts up each tick as the entity is spawned and active and is paused when the entity is inactive.
     **/
    protected int entityTick = 0;
    /**
     * Entity Health
     **/
    protected float entityHealth = 1;
    /**
     * Entity Max Health
     **/
    protected float entityMaxHealth = 1;
    /**
     * Entity Level
     **/
    protected int entityLevel = 1;
    /**
     * Entity Experience
     **/
    protected int entityExperience = 0;
    /**
     * Entity Max Experience
     **/
    protected int entityMaxExperience = CreatureStats.BASE_LEVELUP_EXPERIENCE;
    /** S202: Bond experience (see PetBond), kept through death and respawn. **/
    protected int bondExperience = 0;
    /** Ticks this pet has been out since its last time-based bond point. **/
    protected int bondTicks = 0;

    /**
     * The name to use for the entity. Leave empty/null "" for no name.
     **/
    protected String entityName = "";
    /**
     * The Subspecies to use for the entity.
     **/
    protected int subspeciesIndex = 0;
    /**
     * The Variant to use for the entity.
     **/
    protected int variantIndex = 0;
    /**
     * The size scale to use for the entity.
     **/
    protected double entitySize = 1.0D;
    /**
     * Coloring for this entity such as collar coloring.
     **/
    protected String color = "000000";

    /**
     * If true, a teleport has been requested to teleport the entity (if active) to the host entity.
     **/
    protected boolean teleportEntity = false;

    /**
     * If true, a release is pending where the player must confirm the release. This will not release the entity, instead the player must confirm that. Only used client side.
     **/
    protected boolean releaseEntity = false;

    // ==================================================
    //                 Create from Entity
    // ==================================================

    /**
     * Returns a new PetEntry based off the provided entity for the provided player.
     **/
    public static PetEntry createFromEntity(Player player, BaseCreatureEntity entity, String petType) {
        CreatureInfo creatureInfo = entity.getCreatureInfo();
        PetEntry petEntry = new PetEntry(UUID.randomUUID(), petType, player, creatureInfo.getName());
        if (entity.hasCustomName()) {
            petEntry.setEntityName(entity.getCustomName().getString());
        }
        petEntry.setEntitySubspecies(entity.getSubspeciesIndex());
        petEntry.setEntityVariant(entity.getVariantIndex());
        petEntry.setEntitySize(entity.getSizeScale());
        petEntry.setColor("000000");
        return petEntry;
    }


    // ==================================================
    //                     Constructor
    // ==================================================
    public PetEntry(UUID petEntryID, String type, LivingEntity host, String summonType) {
        this.petEntryID = petEntryID;
        this.type = type;
        this.host = host;

        ExtendedPlayer playerExt = null;
        if (host instanceof Player)
            playerExt = ExtendedPlayer.getForPlayer((Player) host);
        this.summonSet = new SummonSet(playerExt);
        this.summonSet.setSummonableOnly(false);
        this.summonSet.setSummonType(summonType);

        this.respawnTimeMax = CreatureManager.getInstance().getConfig().petRespawnTime();
        if ("minion".equalsIgnoreCase(this.type))
            this.temporary = true;
    }

    public PetEntry setEntityName(String name) {
        this.entityName = name;
        return this;
    }

    public PetEntry setEntitySubspecies(int index) {
        this.subspeciesIndex = index;
        return this;
    }

    public PetEntry setEntityVariant(int index) {
        this.variantIndex = index;
        return this;
    }

    public PetEntry setEntitySize(double size) {
        this.entitySize = size;
        return this;
    }

    public PetEntry setColor(String color) {
        this.color = color;
        return this;
    }

    public PetEntry setOwner(LivingEntity owner) {
        this.host = owner;
        if (host != null && host instanceof Player) {
            ExtendedPlayer playerExt = ExtendedPlayer.getForPlayer((Player) host);
            this.summonSet.setPlayerExt(playerExt);
        }
        return this;
    }

    public UUID getPetEntryID() {
        return this.petEntryID;
    }

    public PetManager getPetManager() {
        return this.petManager;
    }

    public LivingEntity getOwner() {
        return this.host;
    }

    public boolean isEntryActive() {
        return this.active;
    }

    public boolean isSpawningActive() {
        return this.spawningActive;
    }

    public int getRespawnTime() {
        return this.respawnTime;
    }

    public int getRespawnTimeMax() {
        return this.respawnTimeMax;
    }

    public boolean isRespawning() {
        return this.isRespawning;
    }

    public int getSubspeciesIndex() {
        return this.subspeciesIndex;
    }

    public int getVariantIndex() {
        return this.variantIndex;
    }

    public String getEntityName() {
        return this.entityName;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public void clearEntityReference() {
        this.entity = null;
    }

    public SummonSet getSummonSet() {
        return this.summonSet;
    }

    public boolean isTeleportRequested() {
        return this.teleportEntity;
    }

    public void requestTeleport() {
        this.teleportEntity = true;
    }

    public boolean isReleasePending() {
        return this.releaseEntity;
    }

    public void setReleasePending(boolean releaseEntity) {
        this.releaseEntity = releaseEntity;
    }

    public void applyClientSync(Entity entity, String entityName, int respawnTime, int respawnTimeMax, int bondExperience, boolean isRespawning) {
        this.entity = entity;
        this.entityName = entityName;
        this.respawnTime = respawnTime;
        this.respawnTimeMax = respawnTimeMax;
        this.bondExperience = bondExperience;
        this.isRespawning = isRespawning;
    }

    /**
     * Used to set whether this PetEntry spawns mobs, this will also take a Spirit cost if Spirit is used (server side). use a direct spawningActive = true/false to avoid the Spirit cost.
     **/
    public PetEntry setSpawningActive(boolean spawningActive) {
        if (this.spawningActive == spawningActive) {
            return this;
        }
        if (!this.host.getCommandSenderWorld().isClientSide) {
            if (!CreatureManager.getInstance().getConfig().isSoulboundAllowed(this.host.getCommandSenderWorld())) {
                spawningActive = false;
            }
            if (!spawningActive) {
                this.despawnEntity();
            } else if (this.usesSpirit() && this.getSummonSet().getPlayerExt() != null) {
                if (!this.getSummonSet().getPlayerExt().consumeSpirit(this.getSpiritCost())) {
                    this.spawningActive = false;
                    return this;
                }
                this.getSummonSet().getPlayerExt().addSpiritReserved(this.getSpiritCost());
            }
        }
        this.spawningActive = spawningActive;
        return this;
    }

    // ========== Bond (S202) ==========
    public int getBond() {
        return PetBond.getBond(this.bondExperience);
    }

    public int getBondExperience() {
        return this.bondExperience;
    }

    /** Adds bond experience (server side), raising the pet's Bond and telling the owner when it reaches a new one. **/
    public void addBondExperience(int amount) {
        if (!PetBond.ENABLED || amount <= 0 || this.getBond() >= PetBond.MAX_BOND) {
            return;
        }
        int oldBond = this.getBond();
        this.bondExperience = Math.min(this.bondExperience + amount, PetBond.BOND_3);
        int newBond = this.getBond();
        if (newBond > oldBond) {
            if (this.entity instanceof BaseCreatureEntity creature) {
                creature.setBond(newBond);
            }
            if (this.host instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.pet.bond", this.getDisplayName(), newBond).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
        }
        if (this.host instanceof Player player && ExtendedPlayer.getForPlayer(player) != null) {
            ExtendedPlayer.getForPlayer(player).sendPetEntryToPlayer(this);
        }
    }

    public void setLevel(int level) {
        if (this.entity != null && this.entity instanceof BaseCreatureEntity)
            ((BaseCreatureEntity) this.entity).setLevel(level);
        this.entityLevel = level;
    }

    public int getLevel() {
        if (this.entity != null && this.entity instanceof BaseCreatureEntity)
            this.entityLevel = ((BaseCreatureEntity) this.entity).getMobLevel();
        return this.entityLevel;
    }

    public int getExperience() {
        if (this.entity != null && this.entity instanceof BaseCreatureEntity)
            this.entityExperience = ((BaseCreatureEntity) this.entity).getExperience();
        return this.entityExperience;
    }

    public void setExperience(int experience) {
        if (this.entity != null && this.entity instanceof BaseCreatureEntity)
            ((BaseCreatureEntity) this.entity).setExperience(experience);
        this.entityExperience = experience;
    }

    public int getMaxExperience() {
        return CreatureStats.BASE_LEVELUP_EXPERIENCE + Math.round(CreatureStats.BASE_LEVELUP_EXPERIENCE * this.getLevel() * 0.25F);
    }

    public CreatureInfo getCreatureInfo() {
        if (this.summonSet == null || "".equals(this.summonSet.getSummonType()))
            return null;
        return CreatureManager.getInstance().getCreature(this.summonSet.getSummonType());
    }

    public float getHealth() {
        if (this.entity != null && this.entity instanceof LivingEntity)
            this.entityHealth = ((LivingEntity) this.entity).getHealth();
        return this.entityHealth;
    }

    public float getMaxHealth() {
        if (this.entity != null && this.entity instanceof LivingEntity)
            this.entityMaxHealth = ((LivingEntity) this.entity).getMaxHealth();
        return this.entityMaxHealth;
    }


    // ==================================================
    //                     Copy Entry
    // ==================================================

    /**
     * Makes this entry copy all information from another entry, useful for updating entries. Does not copy over the owner, ID or entry name and will only copy the SummonSet's summon type.
     **/
    public void copy(PetEntry copyEntry) {
        this.setEntityName(copyEntry.entityName);
        this.setEntitySubspecies(copyEntry.subspeciesIndex);
        this.setEntityVariant(copyEntry.variantIndex);
        this.setEntitySize(copyEntry.entitySize);
        this.setColor(copyEntry.color);
        if (copyEntry.summonSet != null)
            this.summonSet.setSummonType(copyEntry.summonSet.getSummonType());
    }


    // ==================================================
    //                       Name
    // ==================================================
    public Component getDisplayName() {
        if (this.summonSet == null || this.summonSet.getCreatureInfo() == null) {
            return Component.literal("");
        }
        Component displayName = this.summonSet.getCreatureInfo().getTitle();
        if (this.entityName != null && !"".equals(this.entityName)) {
            displayName = Component.literal(this.entityName + " (")
                    .append(displayName)
                    .append(")");
        }
        return displayName;
    }

    public String getDisplayNameString() {
        return this.getDisplayName().getString();
    }


    // ==================================================
    //                       On Add
    // ==================================================

    /**
     * Called when this entry is first added. A Pet Manager is passed if added to one, otherwise null.
     **/
    public void onAdd(PetManager petManager) {
        this.petManager = petManager;
    }


    // ==================================================
    //                       Remove
    // ==================================================

    /**
     * Called when this entry is finished and should be removed. Note: The PetManager will auto remove any inactive entries it might have.
     **/
    public void remove() {
        this.setSpawningActive(false);
        this.active = false;
    }


    // ==================================================
    //                       Update
    // ==================================================

    /**
     * Called by the PetManager, runs any logic for this entry. This is normally called from an entity update.
     **/
    public void onUpdate(Level world) {
        if (world.isClientSide) {
            if (this.isRespawning && this.respawnTime > 0) {
                this.respawnTime--;
            }
            return;
        }

        if (!this.active) {
            return;
        }
        if (!this.isActive()) {
            this.remove();
            return;
        }
        if (!CreatureManager.getInstance().getConfig().isSoulboundAllowed(this.host.getCommandSenderWorld())) {
            this.setSpawningActive(false);
        }

        if (this.spawningActive) {
            this.handleDeadOrStaleEntity();
            this.handleRespawn();
            this.updateActiveEntity();

            // Bond from time spent out together:
            if (this.usesSpirit() && this.entity != null && this.entity.isAlive() && ++this.bondTicks >= PetBond.TIME_INTERVAL) {
                this.bondTicks = 0;
                this.addBondExperience(1);
            }
        }
        else {
            this.removeLiveEntityWithoutDeactivating();

            if (this.respawnTime > 0)
                this.respawnTime--;
        }

        this.teleportEntity = false;
    }


    // ==================================================
    //                 On Behaviour Update
    // ==================================================

    /**
     * Called when this entry's entity behaviour has been changed by the client.
     **/
    public void onBehaviourUpdate() {
        if (this.entity instanceof TameableCreatureEntity tameableCreatureEntity) {
            this.summonSet.applyBehaviour(tameableCreatureEntity);
        }
    }


    // ==================================================
    //                    Active Check
    // ==================================================

    /**
     * Called every update, if this returns false this entry will call onRemove().
     **/
    public boolean isActive() {
        return this.entity != null || !this.temporary || this.spawnCount <= 0;
    }


    // ==================================================
    //                    Spawn Entity
    // ==================================================

    /**
     * Spawns and sets this entry's entity if it isn't active already.
     **/
    public void spawnEntity() {
        if (!(this.host != null && this.host.getCommandSenderWorld() instanceof ServerLevel serverLevel)) {
            return;
        }

        DeferredLevelActionManager.enqueue(serverLevel, this.host.blockPosition(), "pet_spawn:" + this.petEntryID, level -> {
            if (this.entity != null || this.host == null || this.host.getCommandSenderWorld() != level || !this.active || !this.spawningActive) {
                return;
            }
            this.spawnEntityNow();
            this.isRespawning = false;
        });
    }

    private void spawnEntityNow() {
        if (this.entity != null || this.host == null) {
            return;
        }
        try {
            this.entity = this.summonSet.getCreatureType().create(this.host.getCommandSenderWorld());
        }
        catch (Exception e) {
            LMHelperClass.logWarning("Pets", "[Pet Entry] Unable to find an entity class for pet entry. "
                    + " Type: " + this.summonSet.getSummonType() + " Class: " + this.summonSet.getCreatureType() + " UUID: " + this.petEntryID);
        }

        if (this.entity == null) {
            return;
        }

        this.loadEntityNBT();
        this.entity.moveTo(this.host.position().x(), this.host.position().y(), this.host.position().z(), this.host.yRotO, 0.0F);

        if (this.entity instanceof BaseCreatureEntity entityCreature) {
            entityCreature.applyLevel(this.entityLevel);
            entityCreature.setExperience(this.entityExperience);
            if (this.usesSpirit()) {
                entityCreature.setBond(this.getBond());
            }
            this.applyCreatureSpawnState(entityCreature);
            this.moveEntityToValidHostOffset(entityCreature);

            if (this.entity instanceof TameableCreatureEntity entityTameable && this.host instanceof Player) {
                entityTameable.setPlayerOwner((Player) this.host);
                this.summonSet.applyBehaviour(entityTameable);
            }
        }

        this.spawnCount++;

        if (this.entity instanceof LivingEntity entityLiving && this.isRespawning) {
            entityLiving.setHealth(entityLiving.getMaxHealth() / 2);
        }

        this.onSpawnEntity(this.entity);
        DeferredLevelActionManager.spawnEntityNow(this.host.getCommandSenderWorld(), this.entity, () -> {
            if (this.summonSet.getPlayerExt() != null) {
                this.summonSet.getPlayerExt().sendPetEntryToPlayer(this);
            }
        });
    }

    /**
     * Called when the entity for this entry is spawned just before it is added to the world.
     **/
    public void onSpawnEntity(Entity entity) {
        // This can be used on extensions of this class for NBT data, etc.
    }


    // ==================================================
    //                    Despawn Entity
    // ==================================================

    /**
     * Despawns this entry's entity if it isn't already. This entry will still be active even if the entity is despawned so that it may be spawned again in the future.
     **/
    public void despawnEntity() {
        if (this.entity == null)
            return;
        this.onDespawnEntity(this.entity);
        this.saveEntityNBT();
        this.entity.remove(Entity.RemovalReason.DISCARDED);
        this.entity = null;
    }

    /**
     * Called when the entity for this entry is despawned.
     **/
    public void onDespawnEntity(Entity entity) {
        // This can be used on extensions of this class for NBT data, etc.
    }


    // ==================================================
    //                    Assign Entity
    // ==================================================

    /**
     * Connects this PetEntry to the provided entity. If there is already an entity attached then the attached entity will be despawned.
     **/
    public void assignEntity(Entity entity) {
        if (this.entity != null) {
            this.despawnEntity();
        }
        this.setSpawningActive(true);
        this.entity = entity;

        if (this.entity instanceof BaseCreatureEntity entityCreature) {
            this.applyCreatureSpawnState(entityCreature);

            if (entityCreature instanceof TameableCreatureEntity entityTameable) {
                this.summonSet.updateBehaviour(entityTameable);
            }
        }

        this.spawnCount++;
        this.saveEntityNBT();
        this.onSpawnEntity(this.entity);
    }

    private void applyCreatureSpawnState(BaseCreatureEntity entityCreature) {
        entityCreature.setMinion(true);
        entityCreature.setPetEntry(this);

        if (entityCreature instanceof TameableCreatureEntity entityTameable) {
            this.summonSet.applyBehaviour(entityTameable);
        }

        if (this.temporary) {
            entityCreature.setTemporary(this.temporaryDuration);
        }

        if (this.entityName != null && !"".equals(this.entityName)) {
            entityCreature.setCustomName(Component.literal(this.entityName));
        }
        entityCreature.setSizeScale(this.entitySize);
        entityCreature.setSubspecies(this.subspeciesIndex);
        entityCreature.applyVariant(this.variantIndex);
    }

    private boolean moveEntityToValidHostOffset(BaseCreatureEntity entityCreature) {
        float randomAngle = 45F + (45F * this.host.getRandom().nextFloat());
        if (this.host.getRandom().nextBoolean()) {
            randomAngle = -randomAngle;
        }

        if (this.tryMoveEntityToHostOffset(entityCreature, randomAngle)) {
            return true;
        }
        return this.tryMoveEntityToHostOffset(entityCreature, -randomAngle);
    }

    private boolean tryMoveEntityToHostOffset(BaseCreatureEntity entityCreature, float angle) {
        BlockPos spawnPos = entityCreature.getFacingPosition(this.host, -1, angle);
        if (!this.entity.getCommandSenderWorld().getBlockState(spawnPos).isValidSpawn(this.entity.getCommandSenderWorld(), spawnPos, this.entity.getType())) {
            return false;
        }
        return this.tryMoveEntityToPosition(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
    }

    private void handleDeadOrStaleEntity() {
        if (this.entity == null || this.entity.isAlive()) {
            return;
        }

        boolean killed = this.entity instanceof Mob mob && mob.getHealth() <= 0;
        this.saveEntityNBT();
        this.entity = null;
        if (killed) {
            this.isRespawning = true;
            this.respawnTime = this.respawnTimeMax;
            if (this.getSummonSet().getPlayerExt() != null) {
                this.getSummonSet().getPlayerExt().sendPetEntryToPlayer(this);
            }
        }
    }

    private void handleRespawn() {
        if (this.entity != null) {
            return;
        }

        if (!this.isRespawning)
            this.respawnTime = 0;
        if (this.respawnTime > this.respawnTimeMax)
            this.respawnTime = this.respawnTimeMax;
        if (this.respawnTime-- <= 0) {
            this.spawnEntity();
        }
    }

    private void updateActiveEntity() {
        if (this.entity == null) {
            return;
        }

        this.entityTick++;

        try {
            if (this.teleportEntity) {
                this.teleportEntityToHost();
            }
        } catch (Exception e) {
            LMHelperClass.logDebug("Pet", "Unable to teleport a pet.");
        }

        if (this.entity instanceof LivingEntity entityLiving) {
            if (this.entityTick % 60 == 0 && entityLiving.getHealth() < entityLiving.getMaxHealth()) {
                entityLiving.setHealth(Math.min(entityLiving.getHealth() + 1, entityLiving.getMaxHealth()));
            }
            this.entityHealth = entityLiving.getHealth();
            this.entityMaxHealth = entityLiving.getMaxHealth();
        }

        if (this.entity.hasCustomName()) {
            this.entityName = this.entity.getCustomName().getString();
        }
    }

    private void teleportEntityToHost() {
        if (this.entity.getCommandSenderWorld() != this.host.getCommandSenderWorld()) {
            ServerLevel hostLevel = this.host.getServer().getLevel(this.host.getCommandSenderWorld().dimension());
            Entity moved = this.entity.changeDimension(new DimensionTransition(hostLevel, this.host.position(), Vec3.ZERO, this.host.getYRot(), 0.0F, DimensionTransition.DO_NOTHING));
            if (moved != null) {
                this.entity = moved;
                if (this.entity instanceof BaseCreatureEntity baseCreatureEntity) {
                    baseCreatureEntity.setMinion(true);
                    baseCreatureEntity.setPetEntry(this);
                }
            }
        }
        this.moveEntityToSafeHostPosition();
    }

    private boolean moveEntityToSafeHostPosition() {
        if (this.entity == null || this.host == null) {
            return false;
        }
        if (this.entity instanceof BaseCreatureEntity entityCreature && this.moveEntityToValidHostOffset(entityCreature)) {
            return true;
        }

        BlockPos hostPos = this.host.blockPosition();
        int hostY = Mth.floor(this.host.getBoundingBox().minY);
        for (int radius = 1; radius <= SAFE_HOST_TELEPORT_RADIUS; radius++) {
            for (int yOffset : SAFE_HOST_TELEPORT_Y_OFFSETS) {
                for (int xOffset = -radius; xOffset <= radius; xOffset++) {
                    for (int zOffset = -radius; zOffset <= radius; zOffset++) {
                        if (Math.max(Math.abs(xOffset), Math.abs(zOffset)) != radius) {
                            continue;
                        }
                        if (this.tryMoveEntityToPosition(hostPos.getX() + xOffset + 0.5D, hostY + yOffset, hostPos.getZ() + zOffset + 0.5D)) {
                            return true;
                        }
                    }
                }
            }
        }
        return this.tryMoveEntityToPosition(this.host.position().x(), this.host.position().y(), this.host.position().z());
    }

    private boolean tryMoveEntityToPosition(double x, double y, double z) {
        if (!this.entity.getCommandSenderWorld().noCollision(this.entity, this.entity.getBoundingBox().move(x - this.entity.getX(), y - this.entity.getY(), z - this.entity.getZ()))) {
            return false;
        }
        this.entity.moveTo(x, y, z, this.host.yRotO, 0.0F);
        this.entity.setDeltaMovement(0, 0, 0);
        return true;
    }

    private void removeLiveEntityWithoutDeactivating() {
        if (this.entity != null) {
            this.saveEntityNBT();
            this.entity.remove(Entity.RemovalReason.DISCARDED);
            this.entity = null;
        }
    }


    // ==================================================
    //                    Get Type
    // ==================================================

    /**
     * Returns the type of this entry. This should always be accurate else PetManagers could have inactive entries stuck in their lists!
     **/
    public String getType() {
        return this.type;
    }


    // ==================================================
    //                    Spirit Cost
    // ==================================================

    /**
     * Returns true if this PetEntry uses spirit to summon.
     **/
    public boolean usesSpirit() {
        return "pet".equals(this.getType()) || "mount".equals(this.getType());
    }

    /**
     * Returns the spirit cost of this entity.
     **/
    public int getSpiritCost() {
        if (this.summonSet.getPlayerExt() == null)
            return 0;
        int cost = this.summonSet.getPlayerExt().getSpiritCharge() * this.getCreatureInfo().getSummonCost();
        // S202 Pacts: creatures sharing an element with the owner's class cost 25% less spirit.
        return Math.round(cost * com.lycanitesmobs.core.pact.Pacts.summonCostFactor(this.summonSet.getPlayerExt().getPlayer(), this.getCreatureInfo()));
    }


    // ==================================================
    //                        NBT
    // ==================================================
    // ========== Read ===========

    /**
     * Reads pet entry from NBTTag. Should be called by PetManagers or other classes that store PetEntries and NBT Data for them.
     **/
    public void readFromNBT(CompoundTag nbtTagCompound) {
        if (nbtTagCompound.hasUUID("UUID"))
            this.petEntryID = nbtTagCompound.getUUID("UUID");
        if (nbtTagCompound.contains("Type"))
            this.type = nbtTagCompound.getString("Type");

        if (nbtTagCompound.contains("Active"))
            this.active = nbtTagCompound.getBoolean("Active");
        if (nbtTagCompound.contains("RespawnTime"))
            this.respawnTime = nbtTagCompound.getInt("RespawnTime");
        if (nbtTagCompound.contains("Respawning"))
            this.isRespawning = nbtTagCompound.getBoolean("Respawning");
        if (nbtTagCompound.contains("SpawningActive"))
            this.spawningActive = nbtTagCompound.getBoolean("SpawningActive");
        if (nbtTagCompound.contains("BondExperience"))
            this.bondExperience = nbtTagCompound.getInt("BondExperience");

        this.summonSet.read(nbtTagCompound);

        if (nbtTagCompound.contains("EntityName"))
            this.setEntityName(nbtTagCompound.getString("EntityName"));
        if (!"familiar".equals(this.getType())) {
            this.readCreatureAppearance(nbtTagCompound);
        }
        if (nbtTagCompound.contains("EntityNBT"))
            this.entityNBT = nbtTagCompound.getCompound("EntityNBT");
        this.loadEntityNBT();
    }

    // ========== Write ==========

    /**
     * Writes pet entry to NBTTag.
     **/
    public void writeToNBT(CompoundTag nbtTagCompound) {
        nbtTagCompound.putUUID("UUID", this.petEntryID);
        nbtTagCompound.putString("Type", this.getType());

        nbtTagCompound.putBoolean("Active", this.active);
        nbtTagCompound.putInt("RespawnTime", this.respawnTime);
        nbtTagCompound.putBoolean("Respawning", this.isRespawning);
        nbtTagCompound.putBoolean("SpawningActive", this.spawningActive);
        nbtTagCompound.putInt("BondExperience", this.bondExperience);
        this.summonSet.write(nbtTagCompound);

        if (this.usesSpirit()) {
            nbtTagCompound.putString("EntityName", this.entityName);
            nbtTagCompound.putInt("Subspecies", this.subspeciesIndex);
            nbtTagCompound.putInt("Variant", this.variantIndex);
            nbtTagCompound.putDouble("EntitySize", this.entitySize);
            nbtTagCompound.putString("Color", this.color);
        }
        this.saveEntityNBT();
        nbtTagCompound.put("EntityNBT", this.entityNBT);
    }

    // ========== Save Entity NBT ==========

    /**
     * If this PetEntry currently has an active entity, this will save that entity's NBT data to this PetEntry's record of it.
     **/
    public void saveEntityNBT() {
        if (this.entityNBT == null) {
            this.entityNBT = new CompoundTag();
        }

        this.entityNBT.putInt("MobLevel", this.getLevel());
        this.entityNBT.putInt("Experience", this.getExperience());

        if (this.entity instanceof BaseCreatureEntity baseCreatureEntity) {
            baseCreatureEntity.getCreatureInventory().save(this.entityNBT);

            if (this.entity instanceof AgeableCreatureEntity ageableCreatureEntity) {
                this.entityNBT.putInt("Age", ageableCreatureEntity.getGrowingAge());
            }

            if (this.entity.hasCustomName()) {
                this.entityName = this.entity.getCustomName().getString();
            }

            try {
                this.entity.saveWithoutId(this.entityNBT);
            } catch (Throwable t) {
                LMHelperClass.logError("Failed to save data for a Pet Entry.");
                if (t instanceof ReportedException) {
                    LMHelperClass.logError(((ReportedException) t).getCause().toString());
                }
            }
        }
    }

    // ========== Load Entity NBT ==========

    /**
     * If this PetEntry is spawning a new entity, this will load any saved entity NBT data onto it.
     **/
    public void loadEntityNBT() {
        if (this.entityNBT == null)
            return;

        if (this.entityNBT.contains("MobLevel")) {
            this.setLevel(this.entityNBT.getInt("MobLevel"));
        }
        if (this.entityNBT.contains("Experience")) {
            this.setExperience(this.entityNBT.getInt("Experience"));
        }

        if (this.entity instanceof BaseCreatureEntity baseCreatureEntity) {
            baseCreatureEntity.getCreatureInventory().load(this.entityNBT);
            if (this.entity instanceof AgeableCreatureEntity ageableCreatureEntity) {
                if (this.entityNBT.contains("Age"))
                    ageableCreatureEntity.setGrowingAge(this.entityNBT.getInt("Age"));
                else
                    ageableCreatureEntity.setGrowingAge(0);
            }
        }
    }

    private void readCreatureAppearance(CompoundTag nbtTagCompound) {
        if (nbtTagCompound.contains("SubspeciesID")) {
            this.setEntitySubspecies(Subspecies.getIndexFromOld(nbtTagCompound.getInt("SubspeciesID")));
            this.setEntityVariant(Variant.getIndexFromOld(nbtTagCompound.getInt("SubspeciesID")));
        }
        if (nbtTagCompound.contains("Subspecies"))
            this.setEntitySubspecies(nbtTagCompound.getInt("Subspecies"));
        if (nbtTagCompound.contains("Variant"))
            this.setEntityVariant(nbtTagCompound.getInt("Variant"));
        if (nbtTagCompound.contains("EntitySize"))
            this.setEntitySize(nbtTagCompound.getDouble("EntitySize"));
        if (nbtTagCompound.contains("Color"))
            this.setColor(nbtTagCompound.getString("Color"));
    }
}
