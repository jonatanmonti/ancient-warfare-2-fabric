package io.github.steaf23.ancientwarfare.client.structure.gui.render.block.factionbanner;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.structure.protection.ProtectionFlagBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlockEntity;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The flag of a place, with the head of whoever claimed it on top. */
public class ProtectionFlagRenderer extends FactionBannerRenderer {
	private final PlayerSkinRenderCache skins;
	private final SkullModelBase head;

	private static class State extends FactionBannerRenderState {
		private @Nullable RenderType skin;
		private int rotation;
	}

	public ProtectionFlagRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
		skins = context.playerSkinRenderCache();
		head = SkullBlockRenderer.createModel(context.entityModelSet(), SkullBlock.Types.PLAYER);
	}

	@Override
	public FactionBannerRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FactionBannerBlockEntity flag, FactionBannerRenderState state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(flag, state, partialTicks, camera, breakProgress);
		State flagState = (State) state;
		NameAndId owner = flag instanceof ProtectionFlagBlockEntity protection ? protection.owner() : null;
		flagState.skin = owner == null ? null : skins.getOrDefault(ResolvableProfile.createUnresolved(owner.id())).renderType();
		BlockState block = flag.getBlockState();
		flagState.rotation = block.hasProperty(BannerBlock.ROTATION) ? block.getValue(BannerBlock.ROTATION) : 0;
	}

	@Override
	public void submit(FactionBannerRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		State flagState = (State) state;
		if (flagState.skin == null) {
			return;
		}
		pose.pushPose();
		pose.translate(0, 1.85f, 0);
		pose.mulPose(SkullBlockRenderer.TRANSFORMATIONS.freeTransformations(flagState.rotation));
		SkullBlockRenderer.submitSkull(0, pose, collector, state.lightCoords, head, flagState.skin, 0, null);
		pose.popPose();
	}
}
