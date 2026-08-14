package com.golems.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.world.World;

/**
 * The heavyweight. Same instincts as an iron golem, considerably more of everything.
 */
public class DiamondGolemEntity extends AbstractGolemEntity {

	public DiamondGolemEntity(EntityType<? extends DiamondGolemEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return createGolemAttributes()
				.add(EntityAttributes.MAX_HEALTH, 120.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 14.0)
				.add(EntityAttributes.ARMOR, 12.0)
				.add(EntityAttributes.ARMOR_TOUGHNESS, 4.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.24);
	}

	@Override
	protected void initGoals() {
		super.initGoals();
		this.targetSelector.add(2, new ActiveTargetGoal<>(this, HostileEntity.class, true));
	}

	@Override
	public Item getRepairItem() {
		return Items.DIAMOND;
	}

	@Override
	public int getRepairAmount() {
		return 50;
	}
}
