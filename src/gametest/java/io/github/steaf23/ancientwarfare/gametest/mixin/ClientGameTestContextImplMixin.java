package io.github.steaf23.ancientwarfare.gametest.mixin;

import io.github.steaf23.ancientwarfare.gametest.Texts;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Looks at the texts of every screen that a test takes a picture of. */
@Mixin(targets = "net.fabricmc.fabric.impl.client.gametest.context.ClientGameTestContextImpl", remap = false)
public abstract class ClientGameTestContextImplMixin {

	@Inject(method = "takeScreenshot(Lnet/fabricmc/fabric/api/client/gametest/v1/screenshot/TestScreenshotOptions;)Ljava/nio/file/Path;", at = @At("HEAD"))
	private void awTest$texts(TestScreenshotOptions options, CallbackInfoReturnable<Path> info) {
		Texts.look((ClientGameTestContext) this, options);
	}
}
