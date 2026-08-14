package com.golems.construction;

import com.golems.config.GolemsConfig;
import com.golems.entity.AbstractGolemEntity;
import com.golems.registry.ModEntities;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.event.GameEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds golems the vanilla way: stack the body blocks in a T and cap it with a
 * carved pumpkin.
 *
 * <pre>
 *     P          P = carved pumpkin or jack o'lantern
 *    BBB         B = the golem's material
 *     B
 * </pre>
 *
 * <p>The check is driven off {@link UseBlockCallback} rather than a mixin into
 * {@code CarvedPumpkinBlock}, which keeps this mod free of mixins entirely. The
 * callback fires <em>before</em> the pumpkin is placed, so candidate positions are
 * queued and inspected on the next server tick, once the block actually exists.
 *
 * <p>Known gap: pumpkins placed by a dispenser or pushed into position by a piston do
 * not raise this event and will not build a golem. Vanilla iron and snow golems still
 * can be built that way — only this mod's golems are affected.
 */
public final class GolemConstruction {
	private static final List<GolemRecipe> RECIPES = new ArrayList<>(List.of(
			// Logs rather than planks: a plank T-shape shows up by accident in ordinary
			// builds far too often to be a safe trigger.
			new GolemRecipe(state -> state.isIn(BlockTags.LOGS), ModEntities.WOODEN_GOLEM),
			new GolemRecipe(state -> state.isOf(Blocks.EMERALD_BLOCK), ModEntities.EMERALD_GOLEM),
			new GolemRecipe(state -> state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.CRYING_OBSIDIAN),
					ModEntities.OBSIDIAN_GOLEM),
			new GolemRecipe(state -> state.isOf(Blocks.GOLD_BLOCK), ModEntities.GOLDEN_GOLEM),
			new GolemRecipe(state -> state.isOf(Blocks.DIAMOND_BLOCK), ModEntities.DIAMOND_GOLEM),
			new GolemRecipe(state -> state.isOf(Blocks.LAPIS_BLOCK), ModEntities.LAPIS_GOLEM)
	));

	/** Positions to re-check next tick, queued while a pumpkin is being placed. */
	private static final List<Candidate> PENDING = new ArrayList<>();

	private record Candidate(ServerWorld world, BlockPos pos) {
	}

	private GolemConstruction() {
	}

	/** Adds a body-block pattern. Call during mod init to teach the mod a new golem. */
	public static void addRecipe(GolemRecipe recipe) {
		RECIPES.add(recipe);
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (!(world instanceof ServerWorld serverWorld) || !GolemsConfig.get().golemConstructionEnabled) {
				return ActionResult.PASS;
			}

			ItemStack stack = player.getStackInHand(hand);
			if (stack.isOf(Items.CARVED_PUMPKIN) || stack.isOf(Items.JACK_O_LANTERN)) {
				// The pumpkin lands either in the clicked block (if it was replaceable,
				// e.g. tall grass) or against the clicked face. Queue both and let the
				// next tick sort out which one actually became a pumpkin.
				PENDING.add(new Candidate(serverWorld, hit.getBlockPos()));
				PENDING.add(new Candidate(serverWorld, hit.getBlockPos().offset(hit.getSide())));
			}
			return ActionResult.PASS;
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (PENDING.isEmpty()) {
				return;
			}
			List<Candidate> candidates = List.copyOf(PENDING);
			PENDING.clear();
			for (Candidate candidate : candidates) {
				tryBuild(candidate.world(), candidate.pos());
			}
		});
	}

	private static boolean isHead(BlockState state) {
		return state.isOf(Blocks.CARVED_PUMPKIN) || state.isOf(Blocks.JACK_O_LANTERN);
	}

	/** Returns true if a golem was built with its head at {@code head}. */
	private static boolean tryBuild(ServerWorld world, BlockPos head) {
		if (!isHead(world.getBlockState(head))) {
			return false;
		}

		for (GolemRecipe recipe : RECIPES) {
			for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
				BlockPos[] body = bodyPositions(head, axis);
				if (matches(world, body, recipe)) {
					build(world, head, body, recipe);
					return true;
				}
			}
		}
		return false;
	}

	/** Torso, both arms and legs, in that order, for a golem facing along {@code axis}. */
	private static BlockPos[] bodyPositions(BlockPos head, Direction.Axis axis) {
		BlockPos torso = head.down();
		Direction arm = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
		return new BlockPos[]{torso, torso.offset(arm), torso.offset(arm.getOpposite()), head.down(2)};
	}

	private static boolean matches(ServerWorld world, BlockPos[] body, GolemRecipe recipe) {
		for (BlockPos pos : body) {
			if (!recipe.body().test(world.getBlockState(pos))) {
				return false;
			}
		}
		return true;
	}

	private static void build(ServerWorld world, BlockPos head, BlockPos[] body, GolemRecipe recipe) {
		AbstractGolemEntity golem = recipe.type().create(world, SpawnReason.MOB_SUMMONED);
		if (golem == null) {
			return;
		}

		// Clear the pattern before spawning so the golem does not appear inside blocks.
		BlockPos[] pattern = new BlockPos[body.length + 1];
		pattern[0] = head;
		System.arraycopy(body, 0, pattern, 1, body.length);

		for (BlockPos pos : pattern) {
			// 2001 is the vanilla block-break effect: particles and the breaking sound.
			world.syncWorldEvent(2001, pos, Block.getRawIdFromState(world.getBlockState(pos)));
			world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
		}

		BlockPos feet = body[3];
		golem.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY() + 0.05, feet.getZ() + 0.5, 0.0F, 0.0F);
		world.spawnEntity(golem);
		world.emitGameEvent(golem, GameEvent.ENTITY_PLACE, feet.toCenterPos());

		world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
				golem.getX(), golem.getBodyY(0.5), golem.getZ(),
				40, 0.5, 1.0, 0.5, 0.0);
	}
}
