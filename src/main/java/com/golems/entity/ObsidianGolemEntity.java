package com.golems.entity;

import com.golems.config.GolemsConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.world.World;

/**
 * An iron golem with its loyalties inverted: it hunts villagers and the golems that
 * protect them, and leaves the undead alone.
 *
 * <p>Hostile mobs ignore it for free — zombies and skeletons only seek out players,
 * villagers and iron golems, and this is none of those. The alliance is therefore
 * mutual by default without any extra targeting code.
 *
 * <p>Every target category is a config toggle, so an "obsidian golems also hate you
 * personally" server is one edit away.
 */
public class ObsidianGolemEntity extends AbstractGolemEntity {

	public ObsidianGolemEntity(EntityType<? extends ObsidianGolemEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return createGolemAttributes()
				.add(EntityAttributes.MAX_HEALTH, 80.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 9.0)
				// Obsidian is heavy: it hits harder than iron but lumbers.
				.add(EntityAttributes.MOVEMENT_SPEED, 0.2)
				.add(EntityAttributes.ARMOR, 8.0);
	}

	@Override
	protected void initGoals() {
		super.initGoals();

		GolemsConfig config = GolemsConfig.get();
		int priority = 2;
		if (config.obsidianGolemAttacksVillagers) {
			this.targetSelector.add(priority++, new ActiveTargetGoal<>(this, VillagerEntity.class, true));
		}
		if (config.obsidianGolemAttacksIronGolems) {
			this.targetSelector.add(priority++, new ActiveTargetGoal<>(this, IronGolemEntity.class, true));
		}
		if (config.obsidianGolemAttacksTraders) {
			this.targetSelector.add(priority++, new ActiveTargetGoal<>(this, WanderingTraderEntity.class, true));
		}
		if (config.obsidianGolemAttacksPlayers) {
			this.targetSelector.add(priority++, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
		}
		if (config.obsidianGolemAttacksHostileMobs) {
			this.targetSelector.add(priority, new ActiveTargetGoal<>(this, HostileEntity.class, true));
		}
	}

	@Override
	public Item getRepairItem() {
		return Items.OBSIDIAN;
	}

	@Override
	public int getRepairAmount() {
		return 30;
	}
}
