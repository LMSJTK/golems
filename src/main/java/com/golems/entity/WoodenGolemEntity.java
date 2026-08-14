package com.golems.entity;

import com.golems.config.GolemsConfig;
import com.golems.entity.ai.PlantSaplingsGoal;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

import java.util.ArrayList;
import java.util.List;

/**
 * A gardener. Carries saplings and flowers and plants them wherever they will take,
 * restocking from anything dropped nearby.
 */
public class WoodenGolemEntity extends AbstractGolemEntity {
	private static final int PICKUP_INTERVAL = 20;

	private final List<ItemStack> plantables = new ArrayList<>();
	private int pickupCooldown;

	public WoodenGolemEntity(EntityType<? extends WoodenGolemEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return createGolemAttributes()
				.add(EntityAttributes.MAX_HEALTH, 40.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 4.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.28);
	}

	@Override
	protected void initGoals() {
		super.initGoals();
		this.goalSelector.add(3, new PlantSaplingsGoal(this, 1.0));
	}

	@Override
	public Item getRepairItem() {
		return Items.OAK_PLANKS;
	}

	@Override
	public int getRepairAmount() {
		return 10;
	}

	// --- Carrying ------------------------------------------------------------------

	/** True for saplings and small flowers, the things this golem knows how to plant. */
	public static boolean isPlantable(ItemStack stack) {
		if (!(stack.getItem() instanceof BlockItem blockItem)) {
			return false;
		}
		BlockState state = blockItem.getBlock().getDefaultState();
		return state.isIn(BlockTags.SAPLINGS) || state.isIn(BlockTags.SMALL_FLOWERS);
	}

	public boolean hasPlantable() {
		return !this.plantables.isEmpty();
	}

	/**
	 * Returns the first carried stack that could legally be planted at {@code pos},
	 * or an empty stack if nothing the golem is holding fits there.
	 */
	public ItemStack findPlantableFor(WorldView world, BlockPos pos) {
		for (ItemStack stack : this.plantables) {
			if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
				continue;
			}
			if (blockItem.getBlock().getDefaultState().canPlaceAt(world, pos)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/** Plants one carried item at {@code pos}. Returns false if nothing fit there. */
	public boolean plantAt(BlockPos pos) {
		if (this.getWorld().isClient()) {
			return false;
		}
		ItemStack stack = this.findPlantableFor(this.getWorld(), pos);
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
			return false;
		}

		BlockState state = blockItem.getBlock().getDefaultState();
		if (!this.getWorld().setBlockState(pos, state, Block.NOTIFY_ALL)) {
			return false;
		}

		stack.decrement(1);
		this.plantables.removeIf(ItemStack::isEmpty);
		this.getWorld().playSound(null, pos, SoundEvents.BLOCK_GRASS_PLACE, this.getSoundCategory(), 1.0F, 1.0F);
		return true;
	}

	/**
	 * Adds as much of {@code stack} to the golem's satchel as will fit, merging into
	 * partial stacks first. Mutates {@code stack} and returns true if anything was taken.
	 */
	public boolean addPlantable(ItemStack stack) {
		if (!isPlantable(stack) || stack.isEmpty()) {
			return false;
		}

		boolean took = false;
		for (ItemStack held : this.plantables) {
			if (ItemStack.areItemsAndComponentsEqual(held, stack) && held.getCount() < held.getMaxCount()) {
				int room = Math.min(held.getMaxCount() - held.getCount(), stack.getCount());
				held.increment(room);
				stack.decrement(room);
				took = true;
				if (stack.isEmpty()) {
					return true;
				}
			}
		}

		if (this.plantables.size() < GolemsConfig.get().woodenGolemCapacity) {
			this.plantables.add(stack.split(stack.getCount()));
			return true;
		}
		return took;
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.getWorld().isClient() || !GolemsConfig.get().woodenGolemPicksUpItems) {
			return;
		}
		if (--this.pickupCooldown > 0) {
			return;
		}
		this.pickupCooldown = PICKUP_INTERVAL;

		Box range = this.getBoundingBox().expand(2.0, 1.0, 2.0);
		for (ItemEntity item : this.getWorld().getEntitiesByClass(ItemEntity.class, range, e -> !e.cannotPickup())) {
			ItemStack stack = item.getStack();
			if (this.addPlantable(stack)) {
				this.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.2F, 1.5F);
				if (stack.isEmpty()) {
					item.discard();
				}
			}
		}
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (isPlantable(stack)) {
			ItemStack offered = player.getAbilities().creativeMode ? stack.copy() : stack;
			if (this.addPlantable(offered)) {
				this.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.5F, 1.5F);
				return ActionResult.SUCCESS;
			}
			return ActionResult.CONSUME;
		}
		return super.interactMob(player, hand);
	}

	@Override
	public void onDeath(DamageSource damageSource) {
		if (!this.getWorld().isClient()) {
			this.plantables.forEach(this::dropProduce);
			this.plantables.clear();
		}
		super.onDeath(damageSource);
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.put("Plantables", ItemStack.CODEC.listOf(), this.plantables);
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		this.plantables.clear();
		this.plantables.addAll(view.read("Plantables", ItemStack.CODEC.listOf()).orElse(List.of()));
	}
}
