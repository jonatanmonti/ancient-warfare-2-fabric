package io.github.steaf23.ancientwarfare.client.npc.render.entity;

import io.github.steaf23.ancientwarfare.client.npc.gui.SkinScreen;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.npc.entity.NpcSkin;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.LightCoordsUtil;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.client.core.registry.AWRenderer;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class NpcEntityRenderer<T extends BaseNpc> extends HumanoidMobRenderer<T, NpcRenderState, NpcEntityModel> {

	public static final Identifier FALLBACK = AncientWarfare.id("textures/entity/npc_default.png");

	private static final float ICON_SCALE = 1.6f / 60;
	private static final int ICON_DISTANCE = 20;
	private static final int TASK_RANGE = 64;

	private final NpcEntityModel wideModel;
	private final NpcEntityModel slimModel;

	public NpcEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new NpcEntityModel(context.bakeLayer(AWRenderer.NPC), false), 0.5f);
		wideModel = model;
		slimModel = new NpcEntityModel(context.bakeLayer(AWRenderer.NPC_SLIM), true);
		addLayer(new HumanoidArmorLayer<>(
				this,
				ArmorModelSet.bake(AWRenderer.NPC_EQUIPMENT, context.getModelSet(), p -> new NpcEntityModel(p, false)),
				ArmorModelSet.bake(AWRenderer.NPC_EQUIPMENT, context.getModelSet(), p -> new NpcEntityModel(p, false)),
				context.getEquipmentRenderer()
		));
	}

	@Override
	public void submit(NpcRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		model = state.slim ? slimModel : wideModel;
		super.submit(state, pose, collector, camera);
		if (!state.tasks.isEmpty()) {
			submitTasks(state, pose, collector, camera);
		}
	}

	/** Pictures next to each other above the head, which always face the player. */
	private static void submitTasks(NpcRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, state.boundingBoxHeight + 0.5f, 0);
		pose.rotate(camera.orientation);
		pose.scale(ICON_SCALE, -ICON_SCALE, ICON_SCALE);
		for (int i = 0; i < state.tasks.size(); i++) {
			float x = (i - (state.tasks.size() - 1) / 2f) * ICON_DISTANCE;
			collector.submitCustomGeometry(pose, RenderTypes.text(AncientWarfare.id("textures/entity/ai/" + state.tasks.get(i).getTexture() + ".png")), (last, buffer) -> {
				addCorner(buffer, last, x - 8, -24, 0, 0);
				addCorner(buffer, last, x - 8, -8, 0, 1);
				addCorner(buffer, last, x + 8, -8, 1, 1);
				addCorner(buffer, last, x + 8, -24, 1, 0);
			});
		}
		pose.popPose();
	}

	private static void addCorner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
		buffer.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v).setLight(LightCoordsUtil.FULL_BRIGHT);
	}

	private static List<NpcTask> getVisibleTasks(BaseNpc npc) {
		Minecraft client = Minecraft.getInstance();
		if (!AWConfig.renderNpcTasks || client.player == null || client.gui.screen() instanceof SkinScreen || !(npc instanceof PlayerOwnedNpc owned) || !owned.canBeCommandedBy(client.player)
				|| npc.distanceToSqr(client.player) > TASK_RANGE * TASK_RANGE || !client.player.hasLineOfSight(npc)) {
			return List.of();
		}
		return npc.getTasks();
	}

	private static boolean isHostile(BaseNpc npc) {
		return Minecraft.getInstance().player != null && npc.isHostileTowards(Minecraft.getInstance().player);
	}

	/** All names are shown when the config says so. */
	@Override
	protected boolean shouldShowName(T npc, double distance) {
		boolean always = isHostile(npc) ? AWConfig.renderHostileNames : AWConfig.renderFriendlyNames;
		return super.shouldShowName(npc, distance) || always && distance < TASK_RANGE * TASK_RANGE && npc != Minecraft.getInstance().getCameraEntity();
	}

	@Override
	protected Component getNameTag(T npc) {
		boolean isHostile = isHostile(npc);
		MutableComponent name = super.getNameTag(npc).copy();
		if (isHostile ? AWConfig.renderHostileHealth : AWConfig.renderFriendlyHealth) {
			name.append(" %.1f".formatted(npc.getHealth()));
		}
		return isHostile ? name.withStyle(ChatFormatting.RED) : name;
	}

	/** The height is in the scale of the entity already. */
	@Override
	protected void scale(NpcRenderState state, PoseStack pose) {
		super.scale(state, pose);
		pose.scale(state.thinness, 1, state.thinness);
	}

	@Override
	public @NotNull Identifier getTextureLocation(NpcRenderState state) {
		return state.modelTexture;
	}

	@Override
	public @NotNull NpcRenderState createRenderState() {
		return new NpcRenderState();
	}

	@Override
	public Vec3 getRenderOffset(NpcRenderState state) {
		if (state.isPassenger) {
			return new Vec3(0.0, -.70, 0.0);
		}
		return super.getRenderOffset(state);
	}

	@Override
	public void extractRenderState(T entity, NpcRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);

		if (entity instanceof FactionNpc factionNpc) {
			state.modelTexture = NpcModels.getSkinForFactionNpc(factionNpc);
			state.slim = NpcModels.isSlim(factionNpc);
			state.thinness = factionNpc.getThinness();
		} else if (entity instanceof PlayerOwnedNpc playerNpc) {
			state.modelTexture = NpcModels.getSkinForPlayerNpc(playerNpc);
		}
		NpcSkin skin = entity.getSkin();
		if (skin.type() != NpcSkin.Type.DEFAULT) {
			state.modelTexture = NpcModels.getChosenSkin(entity, skin);
			state.slim = skin.slim();
		}
		state.tasks = getVisibleTasks(entity);
	}
}
