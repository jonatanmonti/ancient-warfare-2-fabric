package io.github.steaf23.ancientwarfare.client.structure.editor;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.structure.block.decor.DecorBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Draws the creature that is tied to a stake. */
public class StakeRenderer implements BlockEntityRenderer<StakeBlockEntity, StakeRenderer.State> {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final float DISTANCE = 0.3f;
	private static final float HEIGHT = 0.6f;

	private final EntityRenderDispatcher entities;
	/** One of every kind is enough, they never move. */
	private final Map<Identifier, Optional<Entity>> creatures = new HashMap<>();
	private @Nullable Level level;

	public static class State extends BlockEntityRenderState {
		private @Nullable EntityRenderState creature;
		private Direction facing = Direction.NORTH;
	}

	public StakeRenderer(BlockEntityRendererProvider.Context context) {
		entities = context.entityRenderer();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StakeBlockEntity stake, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(stake, state, partialTick, camera, crumbling);
		state.facing = stake.getBlockState().getValue(DecorBlock.FACING);
		state.creature = stake.victim().entity().flatMap(id -> creature(id, stake.getLevel())).map(entity -> {
			float angle = state.facing.toYRot();
			entity.setYRot(angle);
			entity.yRotO = angle;
			if (entity instanceof LivingEntity living) {
				living.yBodyRot = angle;
				living.yBodyRotO = angle;
				living.yHeadRot = angle;
				living.yHeadRotO = angle;
			}
			EntityRenderState creature = extract(entity);
			if (creature == null) {
				return null;
			}
			creature.lightCoords = state.lightCoords;
			creature.displayFireAnimation = stake.victim().burns();
			creature.nameTag = null;
			creature.shadowPieces.clear();
			return creature;
		}).orElse(null);
	}

	/** Nothing for what can't be drawn. Creatures of other mods can be without a renderer, or need to be in the world. */
	private @Nullable EntityRenderState extract(Entity entity) {
		try {
			return entities.getRenderer(entity) == null ? null : entities.extractEntity(entity, 1);
		} catch (RuntimeException e) {
			Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
			LOGGER.warn("A stake can't show {}", id, e);
			creatures.put(id, Optional.empty());
			return null;
		}
	}

	private Optional<Entity> creature(Identifier id, @Nullable Level current) {
		if (current != level) {
			creatures.clear();
			level = current;
		}
		return current == null ? Optional.empty() : creatures.computeIfAbsent(id, _ -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(type -> create(type, current)));
	}

	private static @Nullable Entity create(EntityType<?> type, Level level) {
		Entity entity = type.create(level, EntitySpawnReason.LOAD);
		if (entity != null) {
			// It is never added to the world, that would give it one. Those that hold an item can't be drawn without.
			entity.setId(-1);
		}
		return entity;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.creature != null) {
			entities.submit(state.creature, camera, 0.5 + state.facing.getStepX() * DISTANCE, HEIGHT, 0.5 + state.facing.getStepZ() * DISTANCE, pose, collector);
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}
}
