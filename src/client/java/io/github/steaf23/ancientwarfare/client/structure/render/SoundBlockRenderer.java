package io.github.steaf23.ancientwarfare.client.structure.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.WardedBlockEntityRenderer;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A sound block looks like the block it is disguised as, or else like a jukebox. */
public class SoundBlockRenderer implements BlockEntityRenderer<SoundBlockEntity, SoundBlockRenderer.State> {
	private final BlockEntityRendererProvider.Context context;

	public static class State extends BlockEntityRenderState {
		private final BlockModelRenderState model = new BlockModelRenderState();
	}

	public SoundBlockRenderer(BlockEntityRendererProvider.Context context) {
		this.context = context;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(SoundBlockEntity be, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumbling);
		context.blockModelResolver().update(state.model, be.disguise().isAir() ? Blocks.JUKEBOX.defaultBlockState() : be.disguise(), WardedBlockEntityRenderer.BLOCK_DISPLAY_CONTEXT);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		state.model.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
	}
}
