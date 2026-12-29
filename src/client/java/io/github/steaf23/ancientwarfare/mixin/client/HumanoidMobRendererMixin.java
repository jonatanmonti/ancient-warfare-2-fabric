package io.github.steaf23.ancientwarfare.mixin.client;

import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On most of the siege engines the crew stands. */
@Mixin(HumanoidMobRenderer.class)
public class HumanoidMobRendererMixin {
	@Inject(method = "extractHumanoidRenderState", at = @At("TAIL"))
	private static void ancientwarfare$standOnVehicle(LivingEntity entity, HumanoidRenderState state, float partialTick, ItemModelResolver resolver, CallbackInfo info) {
		if (entity.getVehicle() instanceof WarVehicle vehicle && !vehicle.vehicleType().riderSits) {
			state.isPassenger = false;
		}
	}
}
