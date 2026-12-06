package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.core.data.info.creature.CreatureInfo;
import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import com.lycanitesmobs.core.manager.CreatureManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pact Trials: at class level 3, using your own class's tome on a Summoning Pedestal starts a trial at the pedestal.
 * Three waves of creatures sharing the class's elements (4, 6, then 8 of them) spawn around it and hunt the player.
 * Clearing all three unlocks the class's ultimate (4th ability). The trial fails if the player dies, logs out, leaves
 * the arena (48 blocks) or runs out of time (5 minutes); its creatures are removed. Trials aren't saved: a server
 * restart simply ends them. Progress shows as a boss bar.
 */
public class PactTrials {
    public static final int[] WAVES = {4, 6, 8};
    public static final int TIME_LIMIT = 5 * 60 * 20;
    public static final double ARENA_RADIUS = 48;
    public static final String TRIAL_TAG = "LycanitesPactTrial";

    private static final Map<UUID, Trial> TRIALS = new HashMap<>();

    private static class Trial {
        final UUID playerId;
        final PactClass pactClass;
        final ServerLevel level;
        final BlockPos center;
        final long endTime;
        final ServerBossEvent bar;
        final List<UUID> alive = new ArrayList<>();
        int wave = 0;
        int waveSize = 0;

        Trial(ServerPlayer player, PactClass pactClass, BlockPos center) {
            this.playerId = player.getUUID();
            this.pactClass = pactClass;
            this.level = player.serverLevel();
            this.center = center;
            this.endTime = this.level.getGameTime() + TIME_LIMIT;
            this.bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
            this.bar.addPlayer(player);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PactTrials::onServerTick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            Trial trial = TRIALS.remove(event.getEntity().getUUID());
            if (trial != null) {
                end(trial, null, false);
            }
        });
    }

    public static boolean isInTrial(ServerPlayer player) {
        return TRIALS.containsKey(player.getUUID());
    }

    /** Starts a trial at the pedestal. Returns false (with a message) if the player can't take one now. **/
    public static boolean start(ServerPlayer player, PactClass pactClass, BlockPos pedestal) {
        PactData data = PactData.get(player);
        if (data.getLevel() < 3) {
            player.displayClientMessage(Component.translatable("pact.lycanitesmobs.trial.level", Component.translatable(pactClass.nameKey())).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (data.hasUltimate()) {
            player.displayClientMessage(Component.translatable("pact.lycanitesmobs.trial.done", Component.translatable(pactClass.abilities().get(3).nameKey())).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (isInTrial(player)) {
            player.displayClientMessage(Component.translatable("pact.lycanitesmobs.trial.running").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (creaturePool(pactClass).isEmpty()) {
            player.displayClientMessage(Component.translatable("pact.lycanitesmobs.trial.no_creatures").withStyle(ChatFormatting.RED), true);
            return false;
        }
        Trial trial = new Trial(player, pactClass, pedestal);
        TRIALS.put(player.getUUID(), trial);
        player.sendSystemMessage(Component.translatable("pact.lycanitesmobs.trial.start", Component.translatable(pactClass.nameKey()), WAVES.length).withColor(pactClass.color()));
        trial.level.playSound(null, pedestal, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 1.4F);
        nextWave(trial, player);
        return true;
    }

    /** Creatures for a class's trials: enabled, non-boss, land-living Lycanites creatures sharing an element with it. **/
    private static List<CreatureInfo> creaturePool(PactClass pactClass) {
        List<CreatureInfo> pool = new ArrayList<>();
        for (CreatureInfo info : CreatureManager.getInstance().getCreatures()) {
            if (!info.isEnabled() || info.isBoss() || info.getEntityClass() == null || !Pacts.sharesElement(pactClass, info.getElements())) {
                continue;
            }
            if (info.getCreatureType() != null && "aquatic".equals(info.getCreatureType().getName())) {
                continue;
            }
            pool.add(info);
        }
        return pool;
    }

    private static void nextWave(Trial trial, ServerPlayer player) {
        List<CreatureInfo> pool = creaturePool(trial.pactClass);
        int count = WAVES[trial.wave];
        trial.alive.clear();
        for (int i = 0; i < count; i++) {
            CreatureInfo info = pool.get(player.getRandom().nextInt(pool.size()));
            LivingEntity entity = spawn(trial, info, player);
            if (entity != null) {
                trial.alive.add(entity.getUUID());
            }
        }
        trial.waveSize = Math.max(1, trial.alive.size());
        trial.wave++;
        trial.bar.setName(Component.translatable("pact.lycanitesmobs.trial.bar", Component.translatable(trial.pactClass.nameKey()), trial.wave, WAVES.length));
        trial.bar.setProgress(1);
        player.displayClientMessage(Component.translatable("pact.lycanitesmobs.trial.wave", trial.wave, WAVES.length).withColor(trial.pactClass.color()), true);
    }

    /** Spawns one trial creature on free ground 6-14 blocks from the pedestal, hunting the player. **/
    private static LivingEntity spawn(Trial trial, CreatureInfo info, ServerPlayer player) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            double distance = 6 + player.getRandom().nextDouble() * 8;
            BlockPos base = trial.center.offset((int) Math.round(Math.cos(angle) * distance), 0, (int) Math.round(Math.sin(angle) * distance));
            BlockPos pos = findGround(trial.level, base);
            if (pos == null) {
                continue;
            }
            LivingEntity entity = info.createEntity(trial.level);
            if (entity == null) {
                return null;
            }
            entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getRandom().nextFloat() * 360, 0);
            if (entity instanceof BaseCreatureEntity creature && !creature.checkSpawnCollision(trial.level, pos)) {
                continue;
            }
            if (entity instanceof Mob mob) {
                EventHooks.finalizeMobSpawn(mob, trial.level, trial.level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
                mob.setTarget(player);
                mob.setPersistenceRequired();
            }
            entity.getPersistentData().putUUID(TRIAL_TAG, trial.playerId);
            trial.level.addFreshEntity(entity);
            return entity;
        }
        return null;
    }

    /** A spot within 6 blocks up/down of base with solid ground under two free blocks. **/
    private static BlockPos findGround(ServerLevel level, BlockPos base) {
        for (int dy = 0; dy <= 6; dy++) {
            for (int sign : new int[] {1, -1}) {
                BlockPos pos = base.above(dy * sign);
                if (level.getBlockState(pos.below()).isSolid() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                        && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (TRIALS.isEmpty() || event.getServer().getTickCount() % 10 != 0) {
            return;
        }
        Iterator<Trial> iterator = TRIALS.values().iterator();
        while (iterator.hasNext()) {
            Trial trial = iterator.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(trial.playerId);
            String failure = null;
            if (player == null || !player.isAlive()) {
                failure = "death";
            } else if (player.level() != trial.level || player.position().distanceTo(Vec3.atCenterOf(trial.center)) > ARENA_RADIUS) {
                failure = "left";
            } else if (trial.level.getGameTime() > trial.endTime) {
                failure = "time";
            }
            if (failure != null) {
                iterator.remove();
                end(trial, player, false);
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("pact.lycanitesmobs.trial.failed." + failure).withStyle(ChatFormatting.RED));
                }
                continue;
            }

            trial.alive.removeIf(id -> {
                Entity entity = trial.level.getEntity(id);
                return entity == null || !entity.isAlive();
            });
            trial.bar.setProgress((float) trial.alive.size() / trial.waveSize);
            if (!trial.alive.isEmpty()) {
                for (UUID id : trial.alive) {
                    if (trial.level.getEntity(id) instanceof Mob mob && mob.getTarget() == null) {
                        mob.setTarget(player); // keep them on the player
                    }
                }
                continue;
            }
            if (trial.wave < WAVES.length) {
                nextWave(trial, player);
                continue;
            }

            // Victory:
            iterator.remove();
            end(trial, player, true);
            PactData data = PactData.get(player);
            data.setUltimate(true);
            PactAbility ultimate = trial.pactClass.abilities().get(3);
            player.sendSystemMessage(Component.translatable("pact.lycanitesmobs.trial.victory", Component.translatable(trial.pactClass.nameKey()),
                    Component.translatable(ultimate.nameKey())).withColor(trial.pactClass.color()));
            trial.level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
            Pacts.sync(player);
        }
    }

    /** Clears the boss bar; on failure, removes the trial's remaining creatures. **/
    private static void end(Trial trial, ServerPlayer player, boolean victory) {
        trial.bar.removeAllPlayers();
        if (!victory) {
            for (UUID id : trial.alive) {
                Entity entity = trial.level.getEntity(id);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
    }
}
