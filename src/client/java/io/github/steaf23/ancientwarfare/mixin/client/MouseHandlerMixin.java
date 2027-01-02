package io.github.steaf23.ancientwarfare.mixin.client;

import io.github.steaf23.ancientwarfare.client.npc.NpcCommandKey;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turning the wheel while sneaking with a command baton changes the order instead of the item in the hand. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void ancientwarfare$changeBatonMode(long window, double scrollX, double scrollY, CallbackInfo info) {
		if (NpcCommandKey.onScroll(scrollY)) {
			info.cancel();
		}
	}
}
