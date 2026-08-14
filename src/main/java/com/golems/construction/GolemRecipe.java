package com.golems.construction;

import com.golems.entity.AbstractGolemEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;

import java.util.function.Predicate;

/**
 * "A golem body made of these blocks produces this golem."
 *
 * @param body predicate every non-head block of the pattern must satisfy
 * @param type the golem spawned when the pattern matches
 */
public record GolemRecipe(Predicate<BlockState> body, EntityType<? extends AbstractGolemEntity> type) {
}
