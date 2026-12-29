package io.github.steaf23.ancientwarfare.client.structure.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.steaf23.ancientwarfare.structure.block.decor.CoffinBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Locale;
import java.util.function.Consumer;

/** Draws a coffin small enough to fit in a block. */
public class CoffinItemRenderer implements NoDataSpecialModelRenderer {
	private final CoffinBlock.Kind kind;

	public CoffinItemRenderer(CoffinBlock.Kind kind) {
		this.kind = kind;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outlineColor) {
		float scale = kind.isStone() ? 0.3f : 0.4f;
		pose.pushPose();
		pose.translate(0.5f, 0.3f, 0.5f);
		pose.scale(scale, scale, scale);
		// The middle of the coffin, seen from its main block.
		pose.translate(kind.isStone() ? 0 : -0.5f, 0, 1);
		CoffinModel.submit(kind, false, 0, pose, collector, light, overlay);
		pose.popPose();
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		output.accept(new Vector3f(0, 0, 0));
		output.accept(new Vector3f(1, 1, 1));
	}

	public record Unbaked(CoffinBlock.Kind kind) implements NoDataSpecialModelRenderer.Unbaked {
		public static final MapCodec<Unbaked> MAP_CODEC = Codec.STRING
				.xmap(name -> CoffinBlock.Kind.valueOf(name.toUpperCase(Locale.ROOT)), CoffinBlock.Kind::id)
				.fieldOf("kind").xmap(Unbaked::new, Unbaked::kind);

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}

		@Override
		public CoffinItemRenderer bake(BakingContext context) {
			return new CoffinItemRenderer(kind);
		}
	}
}
