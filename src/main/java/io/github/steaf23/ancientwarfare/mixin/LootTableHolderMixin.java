package io.github.steaf23.ancientwarfare.mixin;

import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes the tables that fill a chest several times when they are needed. */
@Mixin(ReloadableServerRegistries.Holder.class)
public abstract class LootTableHolderMixin {

	@Shadow
	public abstract LootTable getLootTable(ResourceKey<LootTable> key);

	@Inject(method = "getLootTable", at = @At("HEAD"), cancellable = true)
	private void ancientwarfare$rolled(ResourceKey<LootTable> key, CallbackInfoReturnable<LootTable> info) {
		RolledLoot rolled = RolledLoot.parse(key.identifier());
		if (rolled != null) {
			info.setReturnValue(rolled.create(getLootTable(ResourceKey.create(key.registryKey(), rolled.table()))));
		}
	}
}
