package com.golems.entity;

import com.golems.config.GolemsConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/**
 * Drops golden nuggets on a timer, the way a chicken lays eggs.
 */
public class GoldenGolemEntity extends AbstractGolemEntity {
	private int nuggetTimer;

	public GoldenGolemEntity(EntityType<? extends GoldenGolemEntity> type, World world) {
		super(type, world);
		this.nuggetTimer = this.rollNuggetTimer();
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return createGolemAttributes()
				.add(EntityAttributes.MAX_HEALTH, 45.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 5.0)
				// Gold is soft, and soft armour is fast armour.
				.add(EntityAttributes.MOVEMENT_SPEED, 0.3);
	}

	private int rollNuggetTimer() {
		GolemsConfig config = GolemsConfig.get();
		int min = Math.max(1, config.goldenGolemMinNuggetDelay);
		int max = Math.max(min + 1, config.goldenGolemMaxNuggetDelay);
		return min + this.random.nextInt(max - min);
	}

	@Override
	public Item getRepairItem() {
		return Items.GOLD_INGOT;
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.getWorld().isClient() || !this.isAlive()) {
			return;
		}

		if (--this.nuggetTimer <= 0) {
			this.playSound(SoundEvents.BLOCK_CHAIN_PLACE, 1.0F, 1.2F);
			this.dropProduce(new ItemStack(Items.GOLD_NUGGET, Math.max(1, GolemsConfig.get().goldenGolemNuggetsPerDrop)));
			this.emitGameEvent(GameEvent.ENTITY_PLACE);
			this.nuggetTimer = this.rollNuggetTimer();
		}
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putInt("NuggetTimer", this.nuggetTimer);
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		this.nuggetTimer = view.getInt("NuggetTimer", this.rollNuggetTimer());
	}
}
