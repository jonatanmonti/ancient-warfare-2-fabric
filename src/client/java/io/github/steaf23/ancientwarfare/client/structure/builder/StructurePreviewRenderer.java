package io.github.steaf23.ancientwarfare.client.structure.builder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import io.github.steaf23.ancientwarfare.client.core.render.RenderHelper;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePreview;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Shows the blocks of the structure that is about to be built, see through. */
public final class StructurePreviewRenderer {
	/** When there are more of them only the lower part is shown. */
	private static final int MAX_QUADS = 50_000;
	private static final int ALPHA = 0xb0;

	/** What the server was asked for last. */
	private static net.minecraft.resources.@Nullable Identifier requested;
	private static StructurePreview.@Nullable Blocks blocks;
	private static @Nullable Rotation bakedRotation;
	private static List<BakedBlock> baked = List.of();

	/** The quads that can be seen of a block, with their colors. */
	private record BakedBlock(int x, int y, int z, List<BakedQuad> quads, int[] colors) {
	}

	private StructurePreviewRenderer() {
	}

	public static void receive(StructurePreview.Blocks received) {
		blocks = received;
		bakedRotation = null;
	}

	public static void clear() {
		requested = null;
		blocks = null;
		bakedRotation = null;
		baked = List.of();
	}

	/** How many blocks are shown right now. */
	public static int size() {
		return baked.size();
	}

	public static void draw(LevelSubmitContext context, StructurePlan plan, BlockPos origin, Rotation rotation) {
		if (!plan.id().equals(requested)) {
			clear();
			requested = plan.id();
			ClientPlayNetworking.send(new StructurePreview.Request(plan.id()));
		}
		if (blocks == null || !blocks.id().equals(plan.id())) {
			return;
		}
		if (rotation != bakedRotation) {
			bakedRotation = rotation;
			baked = bake(blocks, plan.offset(), rotation);
		}
		if (baked.isEmpty()) {
			return;
		}
		List<BakedBlock> shown = baked;
		RenderHelper.customGeometry(context, RenderTypes.translucentMovingBlock(), (consumer, _, camera) -> {
			PoseStack poses = new PoseStack();
			poses.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
			QuadInstance instance = new QuadInstance();
			instance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);
			for (BakedBlock block : shown) {
				poses.pushPose();
				poses.translate(block.x(), block.y(), block.z());
				// A little smaller, so that it doesn't flicker inside of what is already there.
				poses.translate(0.002f, 0.002f, 0.002f);
				poses.scale(0.996f, 0.996f, 0.996f);
				for (int i = 0; i < block.quads().size(); i++) {
					instance.setColor(block.colors()[i]);
					consumer.putBakedQuad(poses.last(), block.quads().get(i), instance);
				}
				poses.popPose();
			}
		});
	}

	private static List<BakedBlock> bake(StructurePreview.Blocks blocks, Vec3i offset, Rotation rotation) {
		short[] cells = blocks.unpack();
		if (cells.length == 0) {
			return List.of();
		}
		Minecraft client = Minecraft.getInstance();
		Vec3i size = blocks.size();
		BlockState[] states = blocks.states().toArray(BlockState[]::new);
		BlockState[] rotated = new BlockState[states.length];
		for (int i = 0; i < states.length; i++) {
			rotated[i] = states[i].rotate(rotation);
		}
		List<BakedBlock> result = new ArrayList<>();
		List<BlockStateModelPart> parts = new ArrayList<>();
		RandomSource random = RandomSource.create();
		int count = 0;
		for (int y = 0; y < size.getY(); y++) {
			for (int z = 0; z < size.getZ(); z++) {
				for (int x = 0; x < size.getX(); x++) {
					int index = at(cells, size, x, y, z);
					if (index <= 0 || index >= states.length || states[index].getRenderShape() != RenderShape.MODEL) {
						continue;
					}
					BlockState state = rotated[index];
					parts.clear();
					random.setSeed(42);
					client.getModelManager().getBlockStateModelSet().get(state).collectParts(random, parts);
					List<BakedQuad> quads = new ArrayList<>();
					for (BlockStateModelPart part : parts) {
						quads.addAll(part.getQuads(null));
					}
					for (Direction local : Direction.values()) {
						int next = at(cells, size, x + local.getStepX(), y + local.getStepY(), z + local.getStepZ());
						BlockState neighbor = next <= 0 || next >= states.length ? Blocks.AIR.defaultBlockState() : rotated[next];
						Direction direction = local.getAxis().isVertical() ? local : rotation.rotate(local);
						if (Block.shouldRenderFace(state, neighbor, direction)) {
							for (BlockStateModelPart part : parts) {
								quads.addAll(part.getQuads(direction));
							}
						}
					}
					if (quads.isEmpty()) {
						continue;
					}
					int[] colors = quads.stream().mapToInt(quad -> color(client, state, quad)).toArray();
					int dx = x - offset.getX();
					int dz = z - offset.getZ();
					BlockPos place = new BlockPos(dx, y - offset.getY(), dz).rotate(rotation);
					result.add(new BakedBlock(place.getX(), place.getY(), place.getZ(), List.copyOf(quads), colors));
					count += quads.size();
					if (count > MAX_QUADS) {
						return result;
					}
				}
			}
		}
		return result;
	}

	private static int at(short[] cells, Vec3i size, int x, int y, int z) {
		if (x < 0 || y < 0 || z < 0 || x >= size.getX() || y >= size.getY() || z >= size.getZ()) {
			return 0;
		}
		return cells[(y * size.getZ() + z) * size.getX() + x] & 0xffff;
	}

	/** Sides are darker, like in the world. */
	private static int color(Minecraft client, BlockState state, BakedQuad quad) {
		int color = 0xffffff;
		int tint = quad.materialInfo().tintIndex();
		BlockTintSource source = tint < 0 ? null : client.getBlockColors().getTintSource(state, tint);
		if (source != null) {
			color = source.color(state);
		}
		float shade = switch (quad.direction()) {
			case DOWN -> 0.5f;
			case UP -> 1;
			case NORTH, SOUTH -> 0.8f;
			case WEST, EAST -> 0.6f;
		};
		int red = (int) ((color >> 16 & 0xff) * shade);
		int green = (int) ((color >> 8 & 0xff) * shade);
		int blue = (int) ((color & 0xff) * shade);
		return ALPHA << 24 | red << 16 | green << 8 | blue;
	}
}
