package com.lycanitesmobs.core.entity.goals.targeting;

import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import com.lycanitesmobs.core.data.info.creature.CreatureGroup;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RevengeGoal extends FindAttackTargetGoal {
	
	// Properties:
	Class<? extends LivingEntity>[] helpClasses = null;
    private int revengeTime;
    private static final int RETARGET_HITS = 3;
    private static final int RETARGET_WINDOW_TICKS = 100;
    private static final int RETARGET_HOLD_TICKS = 20;
    private static final int CURRENT_TARGET_QUIET_TICKS = 100;
    private final Map<UUID, Long> recentDamageTicks = new HashMap<>();
    private LivingEntity retargetAttacker;
    private LivingEntity retargetCurrentTarget;
    private int retargetHits;
    private long retargetWindowStartTick;
    private long nextRetargetTick;
	
	// ==================================================
 	//                    Constructor
 	// ==================================================
    public RevengeGoal(BaseCreatureEntity setHost) {
        super(setHost);
    }
    
    
    // ==================================================
  	//                  Set Properties
  	// ==================================================
    public RevengeGoal setHelpCall(boolean setHelp) {
    	this.callForHelp = setHelp;
    	return this;
    }

    public RevengeGoal setHelpClasses(Class<? extends LivingEntity>... setHelpClasses) {
    	this.helpClasses = setHelpClasses;
    	this.callForHelp = true;
    	return this;
    }

    public RevengeGoal setSightCheck(boolean setSightCheck) {
    	this.checkSight = setSightCheck;
    	return this;
    }

    public RevengeGoal setOnlyNearby(boolean setNearby) {
    	this.nearbyOnly = setNearby;
    	return this;
    }

    public RevengeGoal setCantSeeTimeMax(int setCantSeeTimeMax) {
    	this.cantSeeTimeMax = setCantSeeTimeMax;
    	return this;
    }


	// ==================================================
	//                    Host Target
	// ==================================================
	@Override
	protected LivingEntity getTarget() {
		return super.getTarget();
	}

	@Override
	protected void setTarget(LivingEntity newTarget) {
		super.setTarget(newTarget);
	}
	
    
	// ==================================================
 	//                  Should Execute
 	// ==================================================
	@Override
    public boolean canUse() {
        LivingEntity revengeTarget = this.host.getLastHurtByMob();
        LivingEntity currentTarget = this.host.getTarget();
        if (this.canRetarget(currentTarget)) {
            LivingEntity challenger = this.getRetargetAttacker();
            if (challenger != null) {
                revengeTarget = challenger;
            } else if (revengeTarget != currentTarget) {
                return false;
            }
        } else {
            this.clearRetargetHits();
        }
        if (revengeTarget == null || !this.isEntityTargetable(revengeTarget, false))
    		return false;

		this.target = revengeTarget;
		if(this.host.getLastHurtByMobTimestamp() != this.revengeTime) {
			this.revengeTime = this.host.getLastHurtByMobTimestamp();
			this.callNearbyForHelp();
		}

    	// Group Check:
		boolean shouldRevenge = this.host.getCreatureInfo().getGroups().isEmpty();
		boolean shouldPackHunt = false;
		for(CreatureGroup group : this.host.getCreatureInfo().getGroups()) {
			if (group.shouldRevenge(this.target)) {
				shouldRevenge = true;
			}
			if (group.shouldPackHunt(this.target)) {
				shouldPackHunt = true;
			}
		}
		if(!shouldRevenge && (!shouldPackHunt || !this.host.isInPack())) {
			return false;
		}

		return true;
    }
	
    
	// ==================================================
 	//                 Start Executing
 	// ==================================================
	@Override
    public void start() {
        LivingEntity previousTarget = this.host.getTarget();
        boolean retargeting = this.target == this.retargetAttacker && this.retargetHits >= RETARGET_HITS;
        super.start();
        if (this.host.getTarget() != previousTarget || retargeting) {
            this.clearRetargetHits();
            if (previousTarget != null || retargeting) {
                this.nextRetargetTick = this.host.level().getGameTime() + RETARGET_HOLD_TICKS;
            }
        }
    }

    public void recordSuccessfulHit(LivingEntity attacker, boolean canProvokeRetarget) {
        LivingEntity currentTarget = this.host.getTarget();
        long gameTime = this.host.level().getGameTime();
        this.pruneRecentDamage(gameTime);
        this.recentDamageTicks.put(attacker.getUUID(), gameTime);
        if (attacker == currentTarget) {
            this.clearRetargetHits();
            return;
        }
        if (!this.canRetarget(currentTarget)) {
            this.clearRetargetHits();
            return;
        }
        if (currentTarget != this.retargetCurrentTarget || gameTime - this.retargetWindowStartTick > RETARGET_WINDOW_TICKS) {
            this.clearRetargetHits();
        }
        if (!canProvokeRetarget || !this.isRetargetAttackerEligible(attacker)) {
            return;
        }
        if (attacker != this.retargetAttacker) {
            this.retargetAttacker = attacker;
            this.retargetCurrentTarget = currentTarget;
            this.retargetHits = 0;
            this.retargetWindowStartTick = gameTime;
        }
        this.retargetHits = Math.min(this.retargetHits + 1, RETARGET_HITS);
    }

    @Override
    public void tick() {
        LivingEntity challenger = this.getRetargetAttacker();
        if (challenger != null) {
            this.target = challenger;
            this.start();
            if (this.host.getTarget() == challenger) {
                this.revengeTime = this.host.getLastHurtByMobTimestamp();
                this.callNearbyForHelp();
            }
        }
    }

    @Override
    public void stop() {
        super.stop();
        this.clearRetargetHits();
    }

    private boolean canRetarget(LivingEntity currentTarget) {
        return this.host.isAlive() && this.host.isAggressive() && !this.host.isTamed() && !this.host.hasFixateTarget()
                && currentTarget != null && currentTarget.isAlive();
    }

    private boolean isRetargetAttackerEligible(LivingEntity attacker) {
        return attacker != this.host.getRider() && attacker != this.host.getVehicle()
                && attacker != this.host.getMasterTarget() && attacker != this.host.getParentTarget()
                && this.targetSelector.test(attacker) && this.host.shouldCreatureGroupRevenge(attacker);
    }

    private LivingEntity getRetargetAttacker() {
        long gameTime = this.host.level().getGameTime();
        this.pruneRecentDamage(gameTime);
        if (this.retargetAttacker == null) {
            return null;
        }
        if (!this.canRetarget(this.host.getTarget()) || this.host.getTarget() != this.retargetCurrentTarget
                || gameTime - this.retargetWindowStartTick > RETARGET_WINDOW_TICKS) {
            this.clearRetargetHits();
            return null;
        }
        if (this.retargetHits < RETARGET_HITS || gameTime < this.nextRetargetTick
                || this.recentDamageTicks.containsKey(this.host.getTarget().getUUID())) {
            return null;
        }
        if (!this.isRetargetAttackerEligible(this.retargetAttacker)) {
            this.clearRetargetHits();
            return null;
        }
        return this.retargetAttacker;
    }

    private void pruneRecentDamage(long gameTime) {
        this.recentDamageTicks.entrySet().removeIf(entry -> gameTime - entry.getValue() >= CURRENT_TARGET_QUIET_TICKS);
    }

    private void clearRetargetHits() {
        this.retargetAttacker = null;
        this.retargetCurrentTarget = null;
        this.retargetHits = 0;
    }
}