package com.golems.entity;

import com.golems.config.GolemsConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

/**
 * A walking beacon. Pulses Haste and Regeneration onto nearby players.
 */
public class LapisGolemEntity extends AbstractGolemEntity {
	/** Padding so the effect never lapses between pulses and flickers on the HUD. */
	private static final int EFFECT_OVERLAP_TICKS = 40;

	private int auraTimer;

	public LapisGolemEntity(EntityType<? extends LapisGolemEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return createGolemAttributes()
				.add(EntityAttributes.MAX_HEALTH, 45.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 4.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.26);
	}

	@Override
	public Item getRepairItem() {
		return Items.LAPIS_LAZULI;
	}

	@Override
	public int getRepairAmount() {
		return 15;
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (!(this.getWorld() instanceof ServerWorld serverWorld) || !this.isAlive()) {
			return;
		}
		if (--this.auraTimer > 0) {
			return;
		}

		GolemsConfig config = GolemsConfig.get();
		int interval = Math.max(1, config.lapisGolemAuraInterval);
		this.auraTimer = interval;

		Box range = this.getBoundingBox().expand(config.lapisGolemAuraRadius);
		List<PlayerEntity> nearby = serverWorld.getEntitiesByClass(
				PlayerEntity.class, range, EntityPredicates.EXCEPT_SPECTATOR);
		if (nearby.isEmpty()) {
			return;
		}

		int duration = interval + EFFECT_OVERLAP_TICKS;
		for (PlayerEntity player : nearby) {
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, duration, 0, true, false, true));
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, duration, 0, true, false, true));
		}

		serverWorld.spawnParticles(ParticleTypes.ENCHANT,
				this.getX(), this.getBodyY(1.0), this.getZ(),
				12, 0.6, 0.6, 0.6, 0.05);
	}
}
