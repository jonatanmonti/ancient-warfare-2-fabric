package io.github.steaf23.ancientwarfare.mixin;

import io.github.steaf23.ancientwarfare.core.manual.ManualItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

	@Inject(method = "onCraftedBy", at = @At("TAIL"))
	private void ancientwarfare$onCraftedBy(Player player, int amount, CallbackInfo info) {
		ManualItem.onCrafted((ItemStack) (Object) this, player);
	}
}
