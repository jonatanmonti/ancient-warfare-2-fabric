package io.github.steaf23.ancientwarfare.gametest.mixin;

import io.github.steaf23.ancientwarfare.gametest.Clicks;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Notes which widget a click of the mouse gets to. */
@Mixin(AbstractWidget.class)
public class AbstractWidgetMixin {
	@Inject(method = "mouseClicked", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractWidget;playDownSound(Lnet/minecraft/client/sounds/SoundManager;)V"))
	private void ancientwarfare$clicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> info) {
		if (Clicks.hit(this)) {
			info.setReturnValue(true);
		}
	}
}
