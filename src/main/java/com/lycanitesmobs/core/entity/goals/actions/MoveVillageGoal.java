package com.lycanitesmobs.core.entity.goals.actions;

import com.lycanitesmobs.core.entity.base.BaseCreatureEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;


public class MoveVillageGoal extends Goal {
	// Targets:
    private BaseCreatureEntity host;
    
    // Properties:
    private int frequency = 200;
    private boolean isNocturnal = true;
    private BlockPos blockPos;
	private Path path;
	
	// ==================================================
 	//                    Constructor
 	// ==================================================
    public MoveVillageGoal(BaseCreatureEntity setHost) {
        this.host = setHost;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }
    
    
    // ==================================================
  	//                  Set Properties
  	// ==================================================
    public MoveVillageGoal setFrequency(int frequency) {
    	this.frequency = frequency;
    	return this;
    }
    public MoveVillageGoal setNocturnal(boolean flag) {
    	this.isNocturnal = flag;
    	return this;
    }
	
    
	// ==================================================
 	//                  Should Execute
 	// ==================================================
	@Override
    public boolean canUse() {
        if (this.host.isVehicle()) {
            return false;
        } else if (this.isNocturnal && this.host.level().isDay()) {
            return false;
        } else if (this.host.getRandom().nextInt(this.frequency) != 0) {
            return false;
        } else {
            ServerLevel serverWorld = (ServerLevel)this.host.level();
            BlockPos blockPos = new BlockPos(this.host.blockPosition());
            if (!serverWorld.isCloseToVillage(blockPos, 6)) {
                return false;
            } else {
                Vec3 lvt_3_1_ = LandRandomPos.getPos(this.host, 15, 7, (p_220755_1_) -> {
                    return (-serverWorld.getBlockFloorHeight(p_220755_1_));
                });
                if (lvt_3_1_ == null) return false;
                this.blockPos = BlockPos.containing(lvt_3_1_.x, lvt_3_1_.y, lvt_3_1_.z);
                this.path = this.host.getNavigation().createPath(this.blockPos, 0);
                return this.path != null;
            }
        }
    }
	
    
	// ==================================================
 	//                Continue Executing
 	// ==================================================
    @Override
    public boolean canContinueToUse() {
        if (this.blockPos == null || this.host.getNavigation().isDone()) {
            return false;
        }
        double stopDistance = this.host.getBbWidth() + 4.0D;
        return this.host.distanceToSqr(Vec3.atCenterOf(this.blockPos)) > stopDistance * stopDistance;
    }

    // ==================================================
    //                       Start
    // ==================================================
    @Override
    public void start() {
        this.host.getNavigation().moveTo(this.path, 1.0D);
    }
}
