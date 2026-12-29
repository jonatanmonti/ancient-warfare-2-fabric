package io.github.steaf23.ancientwarfare.client.automation.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Locale;
import java.util.function.Consumer;

/** Draws the machines as items. */
public class MachineItemRenderer implements NoDataSpecialModelRenderer {

	private final String model;
	private final TorqueTier tier;

	public MachineItemRenderer(String model, TorqueTier tier) {
		this.model = model;
		this.tier = tier;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outlineColor) {
		PartCollector parts = new PartCollector();
		MachineModels.collectItem(model, tier, parts);
		parts.submit(poseStack, collector, light, overlay);
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		output.accept(new Vector3f(0, 0, 0));
		output.accept(new Vector3f(1, 1, 1));
	}

	public record Unbaked(String model, TorqueTier tier) implements NoDataSpecialModelRenderer.Unbaked {

		public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Codec.STRING.fieldOf("machine").forGetter(Unbaked::model),
				Codec.STRING.xmap(name -> TorqueTier.valueOf(name.toUpperCase(Locale.ROOT)), TorqueTier::id).fieldOf("tier").forGetter(Unbaked::tier)
		).apply(instance, Unbaked::new));

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}

		@Override
		public MachineItemRenderer bake(BakingContext context) {
			return new MachineItemRenderer(model, tier);
		}
	}
}
