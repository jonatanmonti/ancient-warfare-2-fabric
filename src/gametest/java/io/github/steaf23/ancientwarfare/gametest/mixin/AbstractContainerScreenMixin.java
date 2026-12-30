package io.github.steaf23.ancientwarfare.gametest.mixin;

import io.github.steaf23.ancientwarfare.gametest.Clicks;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {
	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", cancellable = true, at = @At("HEAD"))
	private void ancientwarfare$clicked(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo info) {
		if (slot != null && Clicks.hit(slot)) {
			info.cancel();
		}
	}
}
