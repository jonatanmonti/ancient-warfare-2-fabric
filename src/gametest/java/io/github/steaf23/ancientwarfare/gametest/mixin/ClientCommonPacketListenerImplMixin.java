package io.github.steaf23.ancientwarfare.gametest.mixin;

import io.github.steaf23.ancientwarfare.gametest.Clicks;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public class ClientCommonPacketListenerImplMixin {
	@Inject(method = "send", at = @At("HEAD"))
	private void ancientwarfare$sent(Packet<?> packet, CallbackInfo info) {
		Clicks.sent(packet);
	}
}
