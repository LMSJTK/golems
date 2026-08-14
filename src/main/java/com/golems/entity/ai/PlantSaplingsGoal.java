package com.golems.entity.ai;

import com.golems.config.GolemsConfig;
import com.golems.entity.WoodenGolemEntity;
import net.minecraft.entity.ai.goal.MoveToTargetPosGoal;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/**
 * Walks the wooden golem to a spot where something it is carrying can be planted,
 * then plants it.
 *
 * <p>Validity is delegated entirely to the plant itself — a sapling's own
 * {@code canPlaceAt} already knows it wants dirt underneath and air above, so there is
 * no separate soil check to keep in sync with vanilla.
 */
public class PlantSaplingsGoal extends MoveToTargetPosGoal {
	private final WoodenGolemEntity golem;
	private int plantCooldown;
	private boolean planted;

	public PlantSaplingsGoal(WoodenGolemEntity golem, double speed) {
		super(golem, speed, GolemsConfig.get().woodenGolemPlantRange, 4);
		this.golem = golem;
	}

	@Override
	public boolean canStart() {
		if (this.plantCooldown > 0) {
			this.plantCooldown--;
			return false;
		}
		return this.golem.hasPlantable() && super.canStart();
	}

	@Override
	public boolean shouldContinue() {
		return !this.planted && this.golem.hasPlantable() && super.shouldContinue();
	}

	@Override
	public void start() {
		this.planted = false;
		super.start();
	}

	@Override
	protected boolean isTargetPos(WorldView world, BlockPos pos) {
		// MoveToTargetPosGoal searches for a block to stand next to; we plant in the
		// space directly above it.
		BlockPos plantPos = pos.up();
		return world.getBlockState(plantPos).isReplaceable()
				&& !this.golem.findPlantableFor(world, plantPos).isEmpty();
	}

	@Override
	public double getDesiredDistanceToTarget() {
		// A golem is two and a half blocks wide at the shoulders; asking it to stand on
		// top of the sapling it wants to plant just makes it shuffle in place.
		return 2.0;
	}

	@Override
	public void tick() {
		BlockPos plantPos = this.targetPos.up();
		this.golem.getLookControl().lookAt(plantPos.getX() + 0.5, plantPos.getY(), plantPos.getZ() + 0.5);
		super.tick();

		if (this.hasReached() && this.golem.plantAt(plantPos)) {
			this.golem.startAttackAnimation();
			this.plantCooldown = GolemsConfig.get().woodenGolemPlantCooldown;
			this.planted = true;
		}
	}
}
