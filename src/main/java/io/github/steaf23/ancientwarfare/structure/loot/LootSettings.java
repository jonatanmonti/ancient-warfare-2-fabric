package io.github.steaf23.ancientwarfare.structure.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** What comes out of a chest, urn, gravestone or coffin of a structure: loot, and maybe a trap. */
public record LootSettings(Optional<Identifier> lootTable, int rolls, Optional<EntityType<?>> entity, CompoundTag entityData,
						   List<MobEffectInstance> effects, String message) {
	public static final LootSettings EMPTY = new LootSettings(Optional.empty(), 1, Optional.empty(), new CompoundTag(), List.of(), "");

	public static final Codec<LootSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.optionalFieldOf("loot_table").forGetter(LootSettings::lootTable),
			Codec.INT.optionalFieldOf("rolls", 1).forGetter(LootSettings::rolls),
			EntityType.CODEC.optionalFieldOf("entity").forGetter(LootSettings::entity),
			CompoundTag.CODEC.optionalFieldOf("entity_data", new CompoundTag()).forGetter(LootSettings::entityData),
			MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(LootSettings::effects),
			Codec.STRING.optionalFieldOf("message", "").forGetter(LootSettings::message)
	).apply(i, LootSettings::new));

	public boolean isEmpty() {
		return equals(EMPTY);
	}

	public void release(ServerLevel level, BlockPos pos, @Nullable Player player) {
		lootTable.ifPresent(id -> dropLoot(level, pos, id));
		springTrap(level, pos, player);
	}

	private void dropLoot(ServerLevel level, BlockPos pos, Identifier id) {
		LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
				.create(LootContextParamSets.CHEST);
		for (int i = 0; i < Math.max(1, rolls); i++) {
			table.getRandomItems(params).forEach(stack -> Block.popResource(level, pos, stack));
		}
	}

	/** Everything but the loot. */
	public void springTrap(ServerLevel level, BlockPos pos, @Nullable Player player) {
		if (!effects.isEmpty()) {
			ItemStack potion = new ItemStack(Items.SPLASH_POTION);
			potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(), effects, Optional.empty()));
			level.addFreshEntity(new ThrownSplashPotion(level, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, potion));
		}
		entity.ifPresent(type -> spawn(level, pos, type));
		if (!message.isEmpty() && player != null) {
			player.sendSystemMessage(Component.literal(message));
		}
	}

	private void spawn(ServerLevel level, BlockPos pos, EntityType<?> type) {
		BlockPos target = pos;
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
			if (!near.equals(pos) && level.noCollision(type.getSpawnAABB(near.getX() + 0.5, near.getY(), near.getZ() + 0.5))) {
				target = near.immutable();
				break;
			}
		}
		if (entityData.isEmpty()) {
			type.spawn(level, target, EntitySpawnReason.TRIGGERED);
			return;
		}
		BlockPos spawnPos = target;
		var entity = EntityType.loadEntityRecursive(type, entityData, level, EntitySpawnReason.TRIGGERED, spawned -> {
			spawned.snapTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
			return spawned;
		});
		if (entity != null) {
			level.addFreshEntityWithPassengers(entity);
		}
	}
}
