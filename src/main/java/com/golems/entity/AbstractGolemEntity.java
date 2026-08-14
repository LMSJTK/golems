package com.golems.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.GolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Shared behaviour for every golem this mod adds.
 *
 * <p>Subclasses are expected to be small: they pick their attributes, add whatever
 * goals make them special, and name a repair item. Everything that makes a mob feel
 * like a golem — the walk, the heavy footsteps, the swing animation, healing when you
 * click it with its own material — lives here so a new golem stays a short file.
 */
public abstract class AbstractGolemEntity extends GolemEntity {
	/** Length of the arm-swing animation, in ticks. Matches the vanilla iron golem. */
	private static final int ATTACK_ANIMATION_TICKS = 10;
	/** Entity status byte vanilla golems use to start the swing animation on clients. */
	private static final byte ATTACK_STATUS = 4;

	private int attackTicksLeft;

	protected AbstractGolemEntity(EntityType<? extends AbstractGolemEntity> type, World world) {
		super(type, world);
	}

	/**
	 * Baseline golem stats, roughly an iron golem that hits a little softer. Subclasses
	 * call this and override the individual attributes they care about.
	 */
	public static DefaultAttributeContainer.Builder createGolemAttributes() {
		return MobEntity.createMobAttributes()
				.add(EntityAttributes.MAX_HEALTH, 60.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.25)
				.add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 7.0)
				.add(EntityAttributes.STEP_HEIGHT, 1.0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.add(7, new WanderAroundFarGoal(this, 0.6, 0.0F));
		this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
		this.goalSelector.add(9, new LookAroundGoal(this));

		// Every golem defends itself, even the ones that never pick a fight.
		this.targetSelector.add(1, new RevengeGoal(this));
	}

	/** The item that heals this golem when a player clicks it, e.g. an iron ingot for an iron golem. */
	public abstract Item getRepairItem();

	/** Health restored per repair item consumed. */
	public int getRepairAmount() {
		return 25;
	}

	public int getAttackTicksLeft() {
		return this.attackTicksLeft;
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.attackTicksLeft > 0) {
			this.attackTicksLeft--;
		}
	}

	/**
	 * Kicks off the swing animation. Called from {@link #tryAttack}; also exposed so
	 * golems that "act" on the world rather than fight (the wooden golem planting, for
	 * instance) can reuse the animation.
	 */
	public void startAttackAnimation() {
		this.attackTicksLeft = ATTACK_ANIMATION_TICKS;
		if (this.getWorld() instanceof ServerWorld serverWorld) {
			serverWorld.sendEntityStatus(this, ATTACK_STATUS);
		}
	}

	@Override
	public boolean tryAttack(ServerWorld world, Entity target) {
		this.startAttackAnimation();
		return super.tryAttack(world, target);
	}

	/**
	 * Runs on clients only. The attack sound is played here rather than server-side so
	 * each client hears it exactly once — a server-side {@code playSound} broadcasts to
	 * everyone in range, which on top of this status packet would double it up.
	 */
	@Override
	public void handleStatus(byte status) {
		if (status == ATTACK_STATUS) {
			this.attackTicksLeft = ATTACK_ANIMATION_TICKS;
			this.playSound(SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.0F, 1.0F);
		} else {
			super.handleStatus(status);
		}
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (stack.isOf(this.getRepairItem()) && this.getHealth() < this.getMaxHealth()) {
			this.heal(this.getRepairAmount());
			if (!player.getAbilities().creativeMode) {
				stack.decrement(1);
			}
			this.playSound(SoundEvents.ENTITY_IRON_GOLEM_REPAIR, 1.0F, 1.0F);
			return ActionResult.SUCCESS;
		}
		return super.interactMob(player, hand);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_IRON_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_IRON_GOLEM_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.ENTITY_IRON_GOLEM_STEP, 1.0F, 1.0F);
	}

	/**
	 * Convenience for the golems that produce items. Spawns the stack at chest height
	 * with a normal pickup delay.
	 */
	protected void dropProduce(ItemStack stack) {
		if (stack.isEmpty() || this.getWorld().isClient()) {
			return;
		}
		ItemEntity item = new ItemEntity(this.getWorld(), this.getX(), this.getY() + 0.5, this.getZ(), stack);
		item.setToDefaultPickupDelay();
		this.getWorld().spawnEntity(item);
	}
}
