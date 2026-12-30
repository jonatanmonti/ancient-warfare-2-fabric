package io.github.steaf23.ancientwarfare.gametest.mixin;

import io.github.steaf23.ancientwarfare.gametest.Clicks;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {
	@Inject(method = "slotClicked", cancellable = true, at = @At("HEAD"))
	private void ancientwarfare$clicked(SlotWidget slot, int slotId, int button, ContainerInput input, CallbackInfo info) {
		if (slot != null && Clicks.hit(slot.slot())) {
			info.cancel();
		}
	}
}
