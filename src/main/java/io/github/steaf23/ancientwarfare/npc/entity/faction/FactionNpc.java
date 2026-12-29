package io.github.steaf23.ancientwarfare.npc.entity.faction;

import net.minecraft.core.registries.Registries;
import io.github.steaf23.ancientwarfare.npc.entity.ai.CommanderGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.HealGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcBowGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcMeleeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import java.util.List;
import java.util.UUID;
import io.github.steaf23.ancientwarfare.npc.entity.ai.BlockGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.SiegeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.SingGoal;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.faction.FactionReputation;
import io.github.steaf23.ancientwarfare.npc.faction.FactionShop;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.util.FactionOwned;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentEmpty;
import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentFixed;
import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentTable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

public class FactionNpc extends BaseNpc implements FactionOwned {

	private static final EntityDataAccessor<String> NPC_DATA = SynchedEntityData.defineId(FactionNpc.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> SKIN_VARIANT = SynchedEntityData.defineId(FactionNpc.class, EntityDataSerializers.INT);

	private FactionNpcData npcData;
	private boolean spawnCompleted;
	private FactionShop shop = new FactionShop(List.of());

	public FactionNpc(EntityType<? extends PathfinderMob> entityType, Level world) {
		super(entityType, world);
		this.npcData = FactionNpcData.INVALID_DEFAULT;
		if (!world.isClientSide()) {
			addGoals();
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(NPC_DATA, "");
		// cap it at 1000 to not have negative skin variants
		entityData.define(SKIN_VARIANT, 0);
	}

	private void addGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(0, new OpenDoorGoal(this, true));
		goalSelector.addGoal(3, new BlockGoal(this));
		goalSelector.addGoal(2, new SiegeGoal(this, () -> npcData.npcType().getPath().equals("siege_engineer")));
		goalSelector.addGoal(4, new NpcBowGoal(this));
		goalSelector.addGoal(4, new NpcMeleeGoal(this));
		goalSelector.addGoal(5, new HealGoal(this, () -> npcData.npcType().getPath().equals("priest")));
		goalSelector.addGoal(6, new CommanderGoal(this, () -> npcData.npcType().getPath().startsWith("leader"),
				other -> other instanceof FactionNpc npc && npc.getFactionKey() == getFactionKey()));
		goalSelector.addGoal(7, new SingGoal(this, () -> npcData.npcType().getPath().equals("bard")));
		goalSelector.addGoal(101, new LookAtPlayerGoal(this, Player.class, 3.0f, 1.0f));
		goalSelector.addGoal(102, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(103, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (entity, _) -> isHostileTowards(entity)));
	}

	@Override
	public boolean isHostileTowards(Entity entity) {
		Faction faction = npcData.faction() == null ? null : AWResources.faction(npcData.faction().identifier());
		if (faction == null || isPeaceful()) {
			return false;
		}
		return switch (entity) {
			case Player player -> isHostileTowards(player.getUUID(), faction);
			case PlayerOwnedNpc npc -> npc.getRole() != NpcRole.TRADER && isHostileTowards(npc.getOwnerId() == null ? null : npc.getOwnerId().id(), faction);
			case FactionNpc npc -> npc.getFactionKey() != null && npc.getFactionKey() != getFactionKey() && faction.hostileTowards().contains(npc.getFactionKey().identifier());
			case Creeper _ -> false;
			default -> entity instanceof Enemy;
		};
	}

	private boolean isHostileTowards(@Nullable UUID player, Faction faction) {
		int reputation = player != null && level() instanceof ServerLevel level ? FactionReputation.getWithTeam(level.getServer(), player, faction) : faction.defaultReputation();
		return reputation < 0;
	}

	/** What the kind of npc has, not what all entities of this type have. */
	@Override
	protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		dropFromLootTable(level, source, killedByPlayer, ResourceKey.create(Registries.LOOT_TABLE, npcData.lootTable()));
	}

	/** Civilians and traders don't fight, except when they are attacked. */
	public boolean isPeaceful() {
		String type = npcData.npcType().getPath();
		return type.startsWith("civilian") || type.equals("trader") || type.equals("bard");
	}

	private boolean isTrader() {
		return npcData.npcType().getPath().equals("trader");
	}

	@Override
	public boolean canTradeWith(Player player) {
		return isTrader() && getTarget() != player;
	}

	@Override
	public List<TradeOffer> getOffers() {
		return shop.getOffers(level().getGameTime());
	}

	@Override
	public boolean trade(Player player, int index) {
		if (!shop.trade(player, index, level().getGameTime())) {
			return false;
		}
		changeReputation(player, FactionReputation.TRADE);
		return true;
	}

	/** Changes what the faction thinks of the player, or of the owner of an npc. */
	private void changeReputation(@Nullable Entity entity, Identifier action) {
		UUID player = switch (entity) {
			case Player p -> p.getUUID();
			case PlayerOwnedNpc npc when npc.getOwnerId() != null -> npc.getOwnerId().id();
			case null, default -> null;
		};
		if (player != null && getFactionKey() != null && level() instanceof ServerLevel level) {
			FactionReputation.get(level.getServer()).onAction(player, getFactionKey().identifier(), action);
		}
	}

	@Override
	public void die(DamageSource source) {
		boolean wasDead = dead;
		super.die(source);
		if (!wasDead && dead) {
			changeReputation(source.getEntity(), FactionReputation.KILL);
		}
	}

	/** Only players in creative mode can change these npcs. They have to sneak to change a trader. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (entityData.get(NPC_DATA).endsWith("/trader") && !(player.isCreative() && player.isShiftKeyDown())) {
			if (player instanceof ServerPlayer serverPlayer) {
				openTrades(serverPlayer);
			}
			return InteractionResult.SUCCESS;
		}
		return player.isCreative() ? super.mobInteract(player, hand) : InteractionResult.PASS;
	}

	public void setSkinVariant(int variantId) {
		entityData.set(SKIN_VARIANT, variantId);
	}

	public int skinVariant() {
		return entityData.get(SKIN_VARIANT);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		values.putBoolean("spawn_completed", spawnCompleted);
		values.store("npc_data", Identifier.CODEC, npcData.id());
		values.putInt("skin_variant", skinVariant());
		if (isTrader()) {
			values.store("shop", FactionShop.CODEC, shop);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);

		spawnCompleted = values.getBooleanOr("spawn_completed", false);
		// The data is missing when summoned by command, and unknown when the datapack that added the npc was removed.
		npcData = values.read("npc_data", Identifier.CODEC)
				.map(AWResources::npc)
				.orElse(FactionNpcData.INVALID_DEFAULT);
		entityData.set(NPC_DATA, npcData == FactionNpcData.INVALID_DEFAULT ? "" : npcData.id().toString());
		setSkinVariant(values.getIntOr("skin_variant", 0));
		shop = values.read("shop", FactionShop.CODEC).orElseGet(() -> new FactionShop(List.of()));

		if (!spawnCompleted) {
			spawnCompleted = true;
			setupNpcFromData();
		}
	}

	public static ItemStack itemFromNpcData(HolderLookup.Provider registries, FactionNpcData data) {
		TagValueOutput input = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		input.store("npc_data", Identifier.CODEC, data.id());

		Identifier npcId = data.id();
		ItemStack stack = new ItemStack(AWItems.FACTION_NPC_SPAWNER);
		stack.applyComponents(DataComponentMap.builder()
				.set(DataComponents.ENTITY_DATA,
						TypedEntityData.of(AWEntities.FACTION_NPC, input.buildResult()))
				.set(DataComponents.ITEM_NAME,
						Component.translatable(data.getDescription()))
				.build());
		return stack;
	}

	@Override
	public ItemStack item() {
		return itemFromNpcData(level().registryAccess(), npcData);
	}

	public void setupNpcFromData() {
		npcData.defaultAttributes().forEach((id, value) -> BuiltInRegistries.ATTRIBUTE.get(id).map(this::getAttribute).ifPresent(attribute -> attribute.setBaseValue(value)));
		setHealth(getMaxHealth());
		equipNpc();
		setSkinVariant(level().getRandom().nextInt(1000));
		if (isTrader()) {
			shop = new FactionShop(AWResources.randomTradeList(npcData.faction().identifier(), getRandom()));
		}

		npcData.mount().ifPresent(this::addMount);
	}

	public void addMount(TypedEntityData<EntityType<?>> mount) {
		if (isPassenger()) {
			return;
		}

		if (!(level() instanceof ServerLevel level)) {
			return;
		}

		Entity entity = mount.type().create(level, EntitySpawnReason.JOCKEY);
		if (entity != null) {
			entity.snapTo(getX(), getY(), getZ(), getYRot(), 0.0f);
			mount.loadInto(entity);
			if (entity instanceof Mob mob) {
				mob.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), EntitySpawnReason.JOCKEY, null);
			}
			this.startRiding(entity);
			level.addFreshEntity(entity);
		}
	}

	public void equipNpc() {
		switch (npcData.equipment()) {
			case NpcEquipmentTable table -> equip(table.equipment());
			case NpcEquipmentFixed fixed -> {
				if (fixed.mainHandItemId() != null) {
					setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BuiltInRegistries.ITEM.getValue(fixed.mainHandItemId())));
				}
				if (fixed.offHandItemId() != null) {
					setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(BuiltInRegistries.ITEM.getValue(fixed.offHandItemId())));
				}
			}
			case NpcEquipmentEmpty _ -> {
				// NOOP
			}
		}
	}

	public static String getNpcDescriptionIdFromData(CompoundTag tag) {
		FactionNpcData npcData = AWResources.npc(Identifier.parse(tag.getString("npc_data").orElse("")));
		if (npcData == null) {
			return AWEntities.FACTION_NPC.getDescriptionId();
		}

		return "npc.ancientwarfare." + npcData.faction().identifier().getPath() + "." + npcData.npcType().getPath();
	}

	public @Nullable Identifier getFullNpcId() {
		return Identifier.parse(entityData.get(NPC_DATA));
	}

	@Override
	public @Nullable ResourceKey<Faction> getFactionKey() {
		return npcData.faction();
	}
}
