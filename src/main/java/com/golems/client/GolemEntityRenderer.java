package com.golems.client;

import com.golems.entity.AbstractGolemEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.IronGolemEntityModel;
import net.minecraft.client.render.entity.state.IronGolemEntityRenderState;
import net.minecraft.util.Identifier;

/**
 * Draws every golem in this mod with the vanilla iron golem model and a different
 * texture. Reusing the model means new golems need art, not geometry.
 */
public class GolemEntityRenderer<T extends AbstractGolemEntity>
		extends MobEntityRenderer<T, IronGolemEntityRenderState, IronGolemEntityModel> {

	private final Identifier texture;

	public GolemEntityRenderer(EntityRendererFactory.Context context, Identifier texture) {
		super(context, new IronGolemEntityModel(context.getPart(EntityModelLayers.IRON_GOLEM)), 0.7F);
		this.texture = texture;
	}

	@Override
	public IronGolemEntityRenderState createRenderState() {
		return new IronGolemEntityRenderState();
	}

	@Override
	public void updateRenderState(T entity, IronGolemEntityRenderState state, float tickDelta) {
		super.updateRenderState(entity, state, tickDelta);
		state.attackTicksLeft = entity.getAttackTicksLeft();
		// Vanilla uses this to make an iron golem hold out a flower for a villager.
		// None of these golems do that.
		state.lookingAtVillager = false;
	}

	@Override
	public Identifier getTexture(IronGolemEntityRenderState state) {
		return this.texture;
	}
}
