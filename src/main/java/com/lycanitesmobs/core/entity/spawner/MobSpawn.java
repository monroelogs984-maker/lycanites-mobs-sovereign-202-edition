package com.lycanitesmobs.core.entity.spawner;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.capabilities.level.ExtendedWorld;
import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import com.lycanitesmobs.core.data.info.creature.CreatureInfo;
import com.lycanitesmobs.core.manager.CreatureManager;
import com.lycanitesmobs.core.data.info.item.ItemDrop;
import com.lycanitesmobs.core.util.helpers.LMHelperClass;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

public class MobSpawn {

    /**
     * The Creature Info to base this Mob Spawn off of (using the Creature Spawn
     * for default values).
     *
     */
    protected CreatureInfo creatureInfo;

    /**
     * The entity class that this Mob Spawn should spawn if not using a MobInfo
     * (for non-Lycanites Mobs entities).
     *
     */
    protected EntityType<? extends LivingEntity> entityType;

    /**
     * If set to true, the Forge Can Spawn Event is fired but its result is
     * ignored, use this to prevent other mods from stopping the spawn via the
     * event.
     *
     */
    protected boolean ignoreForgeCanSpawnEvent = false;

    /**
     * If set to true, all mob instance spawn checks are ignored. This includes
     * all checks for none Lycanites Mobs, Group Limits and Light Levels.
     *
     */
    protected boolean ignoreMobInstanceConditions = false;

    /**
     * If set to true, this mob will ignore Dimension checks. This will not
     * prevent a World Spawn Condition Dimension check however.
     *
     */
    protected boolean ignoreDimension = false;

    /**
     * Whether this MobSpawn will ignore Biome checks. Can be ignore, check or
     * default (use SpawnInfo).
     *
     */
    protected String biomeCheck = "default";

    /**
     * If set to true, this mob will ignore Light Level checks.
     *
     */
    protected boolean ignoreLightLevel = false;

    /**
     * If set to true, this mob will ignore Group Limit checks.
     *
     */
    protected boolean ignoreGroupLimit = false;

    /**
     * The Spawn Weight to use, if not set the MobInfo's weight is used instead.
     *
     */
    protected int weight = -1;

    /**
     * The Spawn Chance to use, if not set the MobInfo's chance is used instead.
     *
     */
    protected double chance = -1;

    /**
     * Used for the block-based spawn triggers. How many blocks that must be
     * within the Spawn Block Search Range.
     *
     */
    protected int blockCost = -1;

    /**
     * Sets a custom name tag to a mob spawned with this Mob Spawn.
     *
     */
    protected String mobNameTag = "";

    /**
     * Whether the spawned mob will be persistent and wont naturally despawn.
     * Can be: default (SpawnInfo), true or false.
     *
     */
    protected String naturalDespawn = "default";

    /**
     * If set, the spawned mob will be set as temporary where it will forcefully
     * despawn after the specified time (in ticks). Useful for Mob Events.
     *
     */
    protected int temporary = -1;

    /**
     * A custom scale for the physical size of the spawned mob. Only works with
     * Lycanites Mobs.
     *
     */
    protected double mobSizeScale = -1;

    /**
     * If set, the spawned mob will have its subspecies changed to this value.
     * Only works with Lycanites Mobs.
     *
     */
    protected int subspecies = -1;

    /**
     * If set, the spawned mob will have its variant changed to this value. Only
     * works with Lycanites Mobs.
     *
     */
    protected int variant = -1;

    /**
     * If true, the spawned mob will fixate on the player that triggered the
     * spawn, always attacking that player.
     *
     */
    protected boolean fixate = false;

    /**
     * If set, the spawned mob will set the location it spawned at as a home
     * position and will stay within this distance (in blocks) of that position.
     *
     */
    protected double home = -1;

    /**
     * The level boost of the mob spawned, higher levels increase the stats by a
     * small amount. This is added to the starting mob level (normally just 1).
     *
     */
    protected int mobLevel = 0;

    /**
     * If true, this mob is to be treated like a boss taking less damage from
     * other mobs, having a damage taken cap, etc. This does not show the boss
     * health bar. Default: false.
     *
     */
    protected boolean spawnAsBoss = false;

    /**
     * A list of item drops to add to a mob spawned by this MobSpawn.
     *
     */
    protected List<ItemDrop> mobDrops = new ArrayList<>();

    /**
     * For dungeon spawning, if 0 or above this is the minimum level of the
     * dungeon (how far down/up) for this mob to show up in. Default -1.
     *
     */
    protected int dungeonLevelMin = -1;

    /**
     * For dungeon spawning, if above the min, this is the maximum level of the
     * dungeon (how far down/up) for this mob to show up in. Default -1.
     *
     */
    protected int dungeonLevelMax = -1;

    /**
     * For dungeon spawning, if true, this mob spawn entry is only to be used
     * for boss sectors, if false it is only to be used for spawners.
     *
     */
    protected boolean dungeonBoss = false;

    protected String mobId;

    /**
     * Loads this Spawn Condition from the provided JSON data.
     *
     */
    public static MobSpawn createFromJSON(JsonObject json) {
        MobSpawn mobSpawn = null;
        if (json.has("mobId")) {
            String mobId = json.get("mobId").getAsString();

            CreatureInfo creatureInfo = CreatureManager.getInstance().getCreatureFromId(mobId);
            if (creatureInfo != null) {
                mobSpawn = new MobSpawn(creatureInfo);
            } else {

                mobSpawn = new MobSpawn(mobId);
            }
            mobSpawn.loadFromJSON(json);
        }
        return mobSpawn;
    }

    public MobSpawn(String mobId) {
        this.mobId = mobId;
    }

    public void resolveEntityType() {
        if (this.entityType != null) {
            return;
        }
        if (this.creatureInfo != null) {
            this.entityType = this.creatureInfo.getEntityType();
            if (this.mobId == null) {
                this.mobId = this.creatureInfo.getEntityId();
            }
            return;
        }
        if (this.mobId == null) {
            return;
        }

        CreatureInfo info = CreatureManager.getInstance().getCreatureFromId(this.mobId);
        if (info != null) {
            this.creatureInfo = info;
            this.entityType = info.getEntityType();
            return;
        }

        ResourceLocation requestedId = ResourceLocation.tryParse(this.mobId);
        if (requestedId == null) {
            return;
        }
        // getOptional, not get(): the entity type registry is a defaulted registry (unknown ids return pig).
        BuiltInRegistries.ENTITY_TYPE.getOptional(requestedId).ifPresent(resolved ->
                this.entityType = (EntityType<? extends LivingEntity>) (EntityType<?>) resolved);
    }

    /**
     * Constructors
     *
     */
    public MobSpawn(CreatureInfo creatureInfo) {
        this.creatureInfo = creatureInfo;
    }

    public MobSpawn(EntityType entityType) {
        this.entityType = entityType;
    }

    /** The mob id from the json (creature or other mod's entity). **/
    public String getMobId() {
        return this.mobId;
    }

    public CreatureInfo getCreatureInfo() {
        return this.creatureInfo;
    }

    public boolean hasCreatureInfo() {
        return this.creatureInfo != null;
    }

    public boolean hasResolvedEntitySource() {
        return this.entityType != null || this.mobId != null;
    }

    public EntityType<? extends LivingEntity> getEntityType() {
        return this.entityType;
    }

    public boolean ignoresForgeCanSpawnEvent() {
        return this.ignoreForgeCanSpawnEvent;
    }

    public boolean ignoresMobInstanceConditions() {
        return this.ignoreMobInstanceConditions;
    }

    public boolean ignoresLightLevel() {
        return this.ignoreLightLevel;
    }

    public boolean ignoresGroupLimit() {
        return this.ignoreGroupLimit;
    }

    public boolean spawnsAsBoss() {
        return this.spawnAsBoss;
    }

    /** S202: minimum max health of a dungeon boss by the lowest dungeon level it appears on. **/
    public static double getDungeonBossHealthFloor(int dungeonLevelMin) {
        if (dungeonLevelMin >= 5) {
            return 800;
        }
        if (dungeonLevelMin >= 3) {
            return 500;
        }
        return 300;
    }

    public boolean isDungeonBossEntry() {
        return this.dungeonBoss;
    }

    public boolean isAboveDungeonLevel(int levelMax) {
        return this.dungeonLevelMin >= 0 && this.dungeonLevelMin > levelMax;
    }

    public boolean isBelowDungeonLevel(int levelMin) {
        return this.dungeonLevelMax >= 0 && this.dungeonLevelMax < levelMin;
    }

    /**
     * Loads this Mob Spawn from the provided JSON data.
     *
     */
    public void loadFromJSON(JsonObject json) {
        if (json.has("ignoreForgeCanSpawnEvent")) {
            this.ignoreForgeCanSpawnEvent = json.get("ignoreForgeCanSpawnEvent").getAsBoolean();
        }

        if (json.has("ignoreDimension")) {
            this.ignoreDimension = json.get("ignoreDimension").getAsBoolean();
        }

        if (json.has("biomeCheck")) {
            this.biomeCheck = json.get("biomeCheck").getAsString();
        }

        if (json.has("ignoreLightLevel")) {
            this.ignoreLightLevel = json.get("ignoreLightLevel").getAsBoolean();
        }

        if (json.has("ignoreGroupLimit")) {
            this.ignoreGroupLimit = json.get("ignoreGroupLimit").getAsBoolean();
        }

        if (json.has("ignoreMobInstanceConditions")) {
            this.ignoreMobInstanceConditions = json.get("ignoreMobInstanceConditions").getAsBoolean();
        }

        if (json.has("weight")) {
            this.weight = json.get("weight").getAsInt();
        }

        if (json.has("chance")) {
            this.chance = json.get("chance").getAsDouble();
        }

        if (json.has("blockCost")) {
            this.blockCost = json.get("blockCost").getAsInt();
        }

        if (json.has("mobNameTag")) {
            this.mobNameTag = json.get("mobNameTag").getAsString();
        }

        if (json.has("naturalDespawn")) {
            this.naturalDespawn = json.get("naturalDespawn").getAsString();
        }

        if (json.has("temporary")) {
            this.temporary = json.get("temporary").getAsInt();
        }

        if (json.has("mobSizeScale")) {
            this.mobSizeScale = json.get("mobSizeScale").getAsDouble();
        }

        if (json.has("subspecies")) {
            this.subspecies = json.get("subspecies").getAsInt();
        }

        if (json.has("variant")) {
            this.variant = json.get("variant").getAsInt();
        }

        if (json.has("fixate")) {
            this.fixate = json.get("fixate").getAsBoolean();
        }

        if (json.has("home")) {
            this.home = json.get("home").getAsDouble();
        }

        if (json.has("mobLevel")) {
            this.mobLevel = json.get("mobLevel").getAsInt();
        }

        if (json.has("spawnAsBoss")) {
            this.spawnAsBoss = json.get("spawnAsBoss").getAsBoolean();
        }

        if (json.has("mobDrops")) {
            this.mobDrops.clear();
            JsonArray mobDropEntries = json.getAsJsonArray("mobDrops");
            for (JsonElement mobDropJson : mobDropEntries) {
                ItemDrop itemDrop = ItemDrop.createFromJSON(mobDropJson.getAsJsonObject());
                if (itemDrop != null) {
                    this.mobDrops.add(itemDrop);
                }
            }
        }

        if (json.has("dungeonLevelMin")) {
            this.dungeonLevelMin = json.get("dungeonLevelMin").getAsInt();
        }

        if (json.has("dungeonLevelMax")) {
            this.dungeonLevelMax = json.get("dungeonLevelMax").getAsInt();
        }

        if (json.has("dungeonBoss")) {
            this.dungeonBoss = json.get("dungeonBoss").getAsBoolean();
        }
    }

    /**
     * Returns if this mob can spawn at the provided coordinate. This is a light
     * check and does not perform an environmental check.
     *
     * @param world                The world to spawn in.
     * @param blockCount           The number of spawn blocks found.
     * @param biome                The biome to check, if null, the biome check is
     *                             ignored.
     * @param forceIgnoreDimension If true, the dimension check is ignored.
     *
     */
    public boolean canSpawn(Level world, int blockCount, Biome biome, boolean forceIgnoreDimension) {
        String mobName = this.creatureInfo != null ? this.creatureInfo.getName()
                : (this.entityType != null ? this.entityType.toString() : "unknown");

        // Global Check:
        if (!CreatureManager.getInstance().getSpawnConfig().isAllowedGlobal(world)) {
            return false;
        }

        // CreatureInfo Enabled:
        if (this.creatureInfo != null) {
            // Enabled:
            if (!this.creatureInfo.isEnabled() || !this.creatureInfo.getCreatureSpawn().isEnabled()) {
                return false;
            }

            // Peaceful Difficulty:
            if (world.getDifficulty() == Difficulty.PEACEFUL && !this.creatureInfo.isPeaceful()) {
                return false;
            }
        }

        // Weight:
        if (this.getWeight() <= 0) {
            return false;
        }

        // Block Count:
		if (CreatureManager.getInstance().getSpawnConfig().enforceBlockCost()
				&& blockCount < this.getBlockCost()) {
            return false;
        }

        // CreatureInfo World:
        if (this.creatureInfo != null) {
            // Minimum World Day:
            if (this.creatureInfo.getCreatureSpawn().getWorldDayMin() > 0) {
                ExtendedWorld worldExt = ExtendedWorld.getForWorld(world);
                if (worldExt != null) {
                    int day = (int) Math
                            .floor(worldExt.getConfiguredDayBaseTime(world) / 24000D);
                    if (day < this.creatureInfo.getCreatureSpawn().getWorldDayMin()) {
                        return false;
                    }
                }
            }

            // Dimension:
            if (!forceIgnoreDimension && !this.ignoreDimension
                    && !this.creatureInfo.getCreatureSpawn().isAllowedDimension(world)) {
                return false;
            }

            // Biome:
            if (biome != null && this.shouldCheckBiome()) {
                if (!this.creatureInfo.getCreatureSpawn().isValidBiome(world, biome)) {
                    return false;
                }
            }
        }

        // Chance:
        if (this.getChance() < 1 && world.random.nextDouble() > this.getChance()) {
            return false;
        }

        return true;
    }

    /**
     * Gets the Spawn Block Cost to use, either the overridden MobSpawn Spawn
     * Block Cost or the default SpawnInfo Spawn Block Cost.
     *
     */
    public int getBlockCost() {
        if (this.blockCost > -1) {
            return this.blockCost;
        }
        return 0;
    }

    /**
     * Gets the Spawn Chance to use, either the overridden MobSpawn Spawn Chance
     * or the default SpawnInfo Spawn Chance.
     *
     */
    public double getChance() {
        if (this.chance > -1) {
            return this.chance;
        }
        return 1;
    }

    /**
     * Gets the Spawn Weight to use, either the overridden MobSpawn Spawn Weight
     * or the default SpawnInfo Spawn Weight.
     *
     */
    public int getWeight() {
        if (this.weight > -1) {
            return this.weight;
        }
        if (this.creatureInfo != null) {
            return this.creatureInfo.getCreatureSpawn().getSpawnWeight();
        }
        return 8;
    }

    /**
     * Gets if the spawned mob should be forced to not despawn, either the
     * overridden value or the default SpawnInfo value.
     *
     */
    public boolean getNaturalDespawn() {
        if ("true".equalsIgnoreCase(this.naturalDespawn)) {
            return true;
        }
        if ("false".equalsIgnoreCase(this.naturalDespawn)) {
            return false;
        }
        if (this.creatureInfo != null) {
            return this.creatureInfo.getCreatureSpawn().despawnsNaturally();
        }
        return true;
    }

    /**
     * Returns true if this Mob Spawn should check biomes and false if it should
     * ignore them.
     *
     */
    public boolean shouldCheckBiome() {
        if ("ignore".equalsIgnoreCase(this.biomeCheck)) {
            return false;
        }
        if ("check".equalsIgnoreCase(this.biomeCheck)) {
            return true;
        }
        if (this.creatureInfo != null) {
            return !this.creatureInfo.getCreatureSpawn().ignoresBiome();
        }
        return false;
    }

    /**
     * Creates a new Entity instance for spawning. Returns null on failure.
     *
     */
    public LivingEntity createEntity(Level world) {
        try {
            if (this.creatureInfo != null) {
                return this.creatureInfo.createEntity(world);
            }
            if (this.entityType == null) {
                // The official only resolved non-Lycanites ids for dungeon spawns, so spawner JSON entries for other
                // mods' mobs never spawned; resolve lazily here (registries are frozen by the time anything spawns).
                this.resolveEntityType();
            }
            if (this.entityType == null) {
                return null;
            }
            Entity entity = this.entityType.create(world);
            if (entity instanceof LivingEntity) {
                return (LivingEntity) entity;
            } else if (entity != null) {
                entity.remove(Entity.RemovalReason.DISCARDED);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Called when a mob is spawned from this Mob Spawn.
     *
     */
    public void onSpawned(LivingEntity entityLiving, Player player) {
        if (!"".equals(this.mobNameTag)) {
            entityLiving.setCustomName(Component.literal(this.mobNameTag));
        }
        // S202 spawn budget: naturally spawned creatures always despawn, whatever the json says.
        boolean naturalSpawn = entityLiving instanceof BaseCreatureEntity creature && creature.isNaturalSpawn();
        if (!this.getNaturalDespawn() && !naturalSpawn && entityLiving instanceof Mob) {
            ((Mob) entityLiving).setPersistenceRequired();
        }

        if (entityLiving instanceof BaseCreatureEntity) {
            BaseCreatureEntity entityCreature = (BaseCreatureEntity) entityLiving;
            boolean firstSpawn = true;
            if (this.mobSizeScale > -1) {
                entityCreature.setSizeScale(this.mobSizeScale);
                firstSpawn = false;
            }
            if (this.subspecies > -1) {
                entityCreature.setSubspecies(this.subspecies);
                firstSpawn = false;
            }
            if (this.variant > -1) {
                entityCreature.applyVariant(this.variant);
                firstSpawn = false;
            }
            if (this.fixate && player != null) {
                entityCreature.setFixateTarget(player);
            }
            if (this.home >= 0) {
                entityCreature.restrictTo(entityCreature.blockPosition(), (int) this.home);
            }
            if (this.mobLevel > 1) {
                // S202: levels are scrapped; a json mobLevel (dungeon bosses) becomes the stat multipliers that level gave.
                entityCreature.getExtraMobBehaviour().applyLegacyLevel(this.mobLevel);
            }
            if (this.dungeonBoss) {
                // S202: dungeon bosses get a minimum health by tier (first floors / middle floors / top floor).
                entityCreature.getExtraMobBehaviour().applyHealthFloor(getDungeonBossHealthFloor(this.dungeonLevelMin));
            }
            if (this.temporary > -1) {
                entityCreature.setTemporary(this.temporary);
            }
            for (ItemDrop itemDrop : this.mobDrops) {
                entityCreature.addSavedItemDrop(itemDrop);
            }
            entityCreature.setSpawnedAsBoss(this.spawnAsBoss);

            entityCreature.applySpawnLifecycleState(firstSpawn);
        }
    }

    @Override
    public String toString() {
        if (this.creatureInfo != null) {
            return this.creatureInfo.getName();
        }
        if (this.entityType != null) {
            return this.entityType.toString();
        }
        return "Invalid Creature ID or Class";
    }
}
