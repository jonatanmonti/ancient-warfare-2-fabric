package io.github.steaf23.ancientwarfare.npc.entity.playerowned;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.EntityHelper;
import io.github.steaf23.ancientwarfare.core.work.HammerItem;
import io.github.steaf23.ancientwarfare.core.work.QuillItem;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommand;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.ai.CommandGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.CommanderGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.EatGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.FleeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.FollowGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.HealGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.HomeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.HungryGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcBowGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcMeleeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.OwnerTargetGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.PatrolGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.WorkGoal;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.upkeep.NpcUpkeep;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.upkeep.UpkeepValueProvider;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.github.steaf23.ancientwarfare.npc.order.UpkeepOrder;
import io.github.steaf23.ancientwarfare.core.backpack.BackpackContainer;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.npc.entity.ai.BlockGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.CourierGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.ResurrectGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.SiegeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.SingGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.TraderGoal;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import io.github.steaf23.ancientwarfare.npc.trade.Trade;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.stream.IntStream;

/**
 * An npc that works for a player.
 */
public class PlayerOwnedNpc extends BaseNpc implements TraceableEntity {

	public static final int ORDER_SLOT = 0;
	public static final int UPKEEP_ORDER_SLOT = 1;

	private static final int XP_PER_HIT = 1;
	private static final int XP_PER_KILL = 5;
	private static final int XP_PER_TRADE = 1;
	/** How much better an npc gets at something with every level. */
	private static final double BONUS_PER_LEVEL = 0.05;

	private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(PlayerOwnedNpc.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FOLLOWING = SynchedEntityData.defineId(PlayerOwnedNpc.class, EntityDataSerializers.BOOLEAN);

	private final NpcUpkeep upkeep = new NpcUpkeep(new UpkeepValueProvider.FoodProvider());
	private final NpcLevels levels = new NpcLevels();
	private @Nullable NpcCommand command;
	private @Nullable NameAndId owner;
	private @Nullable UUID followedPlayer;
	private @Nullable BlockPos upkeepPos;
	private @Nullable BlockPos townHallPos;
	private boolean waitsForRain;

	public PlayerOwnedNpc(EntityType<? extends PathfinderMob> entityType, Level world) {
		super(entityType, world);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			setGuaranteedDrop(slot);
		}
		updateGoals();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ROLE, NpcRole.WORKER.ordinal());
		entityData.define(FOLLOWING, false);
	}

	// Role and levels

	public NpcRole getRole() {
		return NpcRole.values()[entityData.get(ROLE)];
	}

	public void setRole(NpcRole role) {
		entityData.set(ROLE, role.ordinal());
		updateGoals();
		updateAttributes();
	}

	/** What the npc does with the item in its main hand, or an empty string when it can't do anything with it. */
	public String getSubtype() {
		return switch (getRole()) {
			case WORKER -> switch (getWorkType()) {
				case CRAFTING -> "craftsman";
				case FARMING -> "farmer";
				case FORESTRY -> "lumberjack";
				case MINING -> "miner";
				case RESEARCH -> "researcher";
				case null -> "";
			};
			case COMBAT -> {
				ItemStack stack = getMainHandItem();
				if (stack.is(ItemTags.AXES)) {
					yield "medic";
				} else if (stack.getItem() instanceof HammerItem) {
					yield "engineer";
				} else if (isHoldingBow()) {
					yield "archer";
				} else if (stack.getItem() instanceof CommandBaton) {
					yield "commander";
				}
				yield stack.has(DataComponents.WEAPON) ? "soldier" : "";
			}
			default -> "";
		};
	}

	/** The name of the subtype, or of the role when it has none. */
	public String getJobName() {
		String subtype = getSubtype();
		return subtype.isEmpty() ? getRole().getSerializedName() : subtype;
	}

	/** What kind of site this npc can work at. */
	public @Nullable Workable.WorkType getWorkType() {
		ItemStack stack = getMainHandItem();
		if (getRole() != NpcRole.WORKER) {
			return null;
		} else if (stack.is(ItemTags.HOES)) {
			return Workable.WorkType.FARMING;
		} else if (stack.is(ItemTags.AXES)) {
			return Workable.WorkType.FORESTRY;
		} else if (stack.is(ItemTags.PICKAXES)) {
			return Workable.WorkType.MINING;
		} else if (stack.getItem() instanceof HammerItem) {
			return Workable.WorkType.CRAFTING;
		} else if (stack.getItem() instanceof QuillItem) {
			return Workable.WorkType.RESEARCH;
		}
		return null;
	}

	/** How much energy this npc gives to a site, compared to a new one with bare hands. */
	public double getWorkEffectiveness() {
		return 1 + getLevel() * BONUS_PER_LEVEL + AWItems.getToolSpeed(getMainHandItem()) * 0.05;
	}

	public int getLevel() {
		return levels.getLevel(getJobName());
	}

	public int getBaseLevel() {
		return levels.getBaseLevel();
	}

	public void addExperience(int amount) {
		if (levels.add(getJobName(), amount)) {
			updateAttributes();
		}
	}

	private void updateAttributes() {
		getAttribute(Attributes.MAX_HEALTH).setBaseValue((getRole() == NpcRole.COMBAT ? 30 : 20) + getBaseLevel());
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1 + getLevel() * BONUS_PER_LEVEL);
	}

	@Override
	public void onEquipItem(EquipmentSlot slot, ItemStack oldStack, ItemStack stack) {
		super.onEquipItem(slot, oldStack, stack);
		if (slot == EquipmentSlot.MAINHAND) {
			updateAttributes();
		}
	}

	// Behaviour

	private void addTargetGoals() {
		targetSelector.addGoal(1, new OwnerTargetGoal(this));
		targetSelector.addGoal(2, new HurtByTargetGoal(this));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (entity, _) -> isHostileTowards(entity)));
	}

	private void updateGoals() {
		if (level().isClientSide()) {
			return;
		}
		goalSelector.removeAllGoals(_ -> true);
		targetSelector.removeAllGoals(_ -> true);
		boolean fights = getRole() == NpcRole.COMBAT;
		setCanPickUpLoot(fights);

		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(0, new OpenDoorGoal(this, true));
		goalSelector.addGoal(1, new CommandGoal(this));
		if (fights) {
			goalSelector.addGoal(2, new EatGoal(this));
			goalSelector.addGoal(3, new HungryGoal(this));
			goalSelector.addGoal(3, new BlockGoal(this));
			goalSelector.addGoal(4, new NpcBowGoal(this));
			goalSelector.addGoal(4, new NpcMeleeGoal(this));
			goalSelector.addGoal(5, new FollowGoal(this));
			goalSelector.addGoal(8, new HealGoal(this, () -> getSubtype().equals("medic")));
			goalSelector.addGoal(9, new PatrolGoal(this));
			goalSelector.addGoal(10, new HomeGoal(this, 50, 20));

			goalSelector.addGoal(0, new CommanderGoal(this, () -> getSubtype().equals("commander"), this::isFriendOf));
			addTargetGoals();
		} else if (getRole() == NpcRole.SIEGE_ENGINEER) {
			goalSelector.addGoal(2, new EatGoal(this));
			goalSelector.addGoal(3, new HungryGoal(this));
			goalSelector.addGoal(4, new SiegeGoal(this, () -> true));
			goalSelector.addGoal(5, new FollowGoal(this));
			goalSelector.addGoal(6, new FleeGoal(this));
			goalSelector.addGoal(8, new HomeGoal(this, 50, 20));
			addTargetGoals();
		} else {
			goalSelector.addGoal(2, new FollowGoal(this));
			goalSelector.addGoal(3, new FleeGoal(this));
			goalSelector.addGoal(4, new EatGoal(this));
			goalSelector.addGoal(5, new HungryGoal(this));
			if (getRole() == NpcRole.WORKER) {
				goalSelector.addGoal(6, new WorkGoal(this));
			} else if (getRole() == NpcRole.COURIER) {
				goalSelector.addGoal(6, new CourierGoal(this));
			} else if (getRole() == NpcRole.TRADER) {
				goalSelector.addGoal(6, new TraderGoal(this));
			} else if (getRole() == NpcRole.PRIEST) {
				goalSelector.addGoal(6, new ResurrectGoal(this));
			} else if (getRole() == NpcRole.BARD) {
				goalSelector.addGoal(6, new SingGoal(this, () -> true));
			}
			goalSelector.addGoal(8, new HomeGoal(this, 50, 30));
		}
		goalSelector.addGoal(101, new LookAtPlayerGoal(this, Player.class, 3.0f, 1.0f));
		goalSelector.addGoal(102, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(103, new RandomLookAroundGoal(this));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!level().isClientSide() && !isSleeping()) {
			upkeep.tick();
		}
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	public boolean shouldSleep() {
		if (getRole().fights()) {
			return false;
		}
		boolean nightShift = getOrderStack().has(AWComponents.WORK_ORDER) && getOrderStack().get(AWComponents.WORK_ORDER).nightShift();
		return nightShift ? level().isBrightOutside() : level().isDarkOutside();
	}

	/** At night, and from when it gets wet until it stops raining. */
	public boolean shouldBeAtHome() {
		if (getTarget() != null || !getHome().exists()) {
			return false;
		}
		if (getRole().fights() || !level().isRaining()) {
			waitsForRain = false;
		} else if (level().isRainingAt(blockPosition())) {
			waitsForRain = true;
		}
		return waitsForRain || shouldSleep();
	}

	// Commands

	public void handlePlayerCommand(NpcCommand command) {
		switch (command.type()) {
			case ATTACK -> {
				if (command.findTarget((ServerLevel) level()) instanceof LivingEntity target && canAttack(target)) {
					setTarget(target);
				}
			}
			case SET_HOME -> getHome().set(command.pos().orElseThrow().above());
			case CLEAR_HOME -> getHome().clear();
			case SET_UPKEEP -> upkeepPos = command.pos().orElseThrow();
			case CLEAR_UPKEEP -> upkeepPos = null;
			case CLEAR_COMMAND -> this.command = null;
			case MOVE, ATTACK_AREA, GUARD -> {
				if (command.target().filter(getUUID()::equals).isEmpty()) {
					this.command = command;
				}
			}
		}
	}

	public @Nullable NpcCommand getCurrentCommand() {
		return command;
	}

	public void setPlayerCommand(@Nullable NpcCommand command) {
		this.command = command;
	}

	public void followPlayer(ServerPlayer player, boolean follow) {
		followedPlayer = follow ? player.getUUID() : null;
		entityData.set(FOLLOWING, follow);
	}

	public boolean isFollowingPlayer() {
		return entityData.get(FOLLOWING);
	}

	public @Nullable Player getFollowedPlayer() {
		return followedPlayer == null ? null : level().getPlayerByUUID(followedPlayer);
	}

	// Upkeep and orders

	public NpcUpkeep upkeep() {
		return upkeep;
	}

	public ItemStack getOrderStack() {
		return getItems().getItem(ORDER_SLOT);
	}

	private UpkeepOrder getUpkeepOrder() {
		return getItems().getItem(UPKEEP_ORDER_SLOT).getOrDefault(AWComponents.UPKEEP_ORDER, UpkeepOrder.EMPTY);
	}

	public int getUpkeepAmount() {
		return getUpkeepOrder().amount();
	}

	/** Where it eats: the place on its upkeep order, the one that was set with a baton, or else its town hall. */
	public @Nullable BlockPos getUpkeepPos() {
		UpkeepOrder order = getUpkeepOrder();
		if (order.pos().isPresent()) {
			return order.pos().get().dimension().equals(level().dimension()) ? order.pos().get().pos() : null;
		}
		return upkeepPos != null ? upkeepPos : townHallPos;
	}

	public void eatFrom(BlockPos pos) {
		Container container = HopperBlockEntity.getContainerAt(level(), pos);
		if (container == null) {
			return;
		}
		Direction side = getUpkeepOrder().side();
		int[] slots = container instanceof WorldlyContainer worldly ? worldly.getSlotsForFace(side) : IntStream.range(0, container.getContainerSize()).toArray();
		upkeep.refillFromContainer(container, slots, Math.max(1, getUpkeepAmount()));
	}

	public @Nullable BlockPos getTownHallPos() {
		return townHallPos;
	}

	/** Called every now and then by the town halls that are close enough. The npc belongs to the closest one. */
	public void onTownHallNearby(BlockPos pos) {
		boolean exists = townHallPos != null && (!level().isLoaded(townHallPos) || level().getBlockEntity(townHallPos) instanceof TownHallBlockEntity);
		if (!exists || townHallPos.distSqr(blockPosition()) > pos.distSqr(blockPosition())) {
			townHallPos = pos;
		}
	}

	// Trading

	/** The contents of the backpack in its hand, or null when it has none. */
	public @Nullable BackpackContainer getBackpack() {
		return BackpackContainer.of(getMainHandItem());
	}

	@Override
	public boolean canTradeWith(Player player) {
		return getRole() == NpcRole.TRADER && !upkeep.isHungry() && !isSleeping();
	}

	@Override
	public List<TradeOffer> getOffers() {
		BackpackContainer backpack = getBackpack();
		return getOrderStack().getOrDefault(AWComponents.TRADE_ORDER, TradeOrder.EMPTY).trades().stream()
				.filter(Trade::isValid)
				.map(trade -> new TradeOffer(trade, backpack != null && trade.isInStock(SidedContainer.of(backpack))))
				.toList();
	}

	@Override
	public boolean trade(Player player, int index) {
		BackpackContainer backpack = getBackpack();
		if (backpack == null || !getOffers().get(index).trade().perform(player, SidedContainer.of(backpack))) {
			return false;
		}
		addExperience(XP_PER_TRADE);
		return true;
	}

	// Owner

	public @Nullable NameAndId getOwnerId() {
		return owner;
	}

	public void setOwner(Player player) {
		owner = player.nameAndId();
	}

	@Override
	public @Nullable LivingEntity getOwner() {
		return owner == null ? null : level().getPlayerByUUID(owner.id());
	}

	/** The npc is on the team of its owner. */
	@Override
	public @Nullable PlayerTeam getTeam() {
		return owner == null ? super.getTeam() : level().getScoreboard().getPlayersTeam(owner.name());
	}

	/** Whether the entity is the owner, belongs to the owner, or is on the same team. */
	public boolean isOwnedBy(UUID player) {
		return owner != null && owner.id().equals(player);
	}

	public boolean isFriendOf(Entity entity) {
		if (owner == null) {
			return false;
		}
		UUID other = entity instanceof PlayerOwnedNpc npc ? (npc.owner == null ? null : npc.owner.id()) : entity.getUUID();
		return owner.id().equals(other) || isAlliedTo(entity);
	}

	/** An npc without an owner listens to everyone. */
	public boolean canBeCommandedBy(Player player) {
		return owner == null || isFriendOf(player);
	}

	@Override
	public boolean isHostileTowards(Entity entity) {
		return switch (entity) {
			case Player _ -> owner != null && !isFriendOf(entity);
			case PlayerOwnedNpc npc -> npc.getRole() != NpcRole.TRADER && owner != null && npc.owner != null && !isFriendOf(npc);
			case FactionNpc npc -> npc.isHostileTowards(this);
			// Fighting these does more harm than leaving them alone.
			case Creeper _ -> false;
			default -> entity instanceof Enemy;
		};
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !isFriendOf(target) && super.canAttack(target);
	}

	// Fighting

	@Override
	protected float getArrowInaccuracy() {
		return (float) (3.0 - 3.0 * Math.sqrt((double) getBaseLevel() / NpcLevels.MAX_LEVEL));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.getEntity() != null && isFriendOf(source.getEntity())) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			addExperience(XP_PER_HIT);
		}
		return hit;
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		addExperience(XP_PER_KILL);
		return super.killedEntity(level, entity, source);
	}

	@Override
	public boolean wantsToPickUp(ServerLevel level, ItemStack stack) {
		EquipmentSlot slot = getEquipmentSlotForItem(stack);
		return (slot.isArmor() || stack.has(DataComponents.WEAPON)) && getItemBySlot(slot).isEmpty() && super.wantsToPickUp(level, stack);
	}

	@Override
	public void die(DamageSource source) {
		Component message = source.getLocalizedDeathMessage(this);
		boolean wasDead = dead;
		super.die(source);
		if (!wasDead && dead && townHallPos != null && level().isLoaded(townHallPos) && level().getBlockEntity(townHallPos) instanceof TownHallBlockEntity townHall) {
			// It dropped everything it had already.
			CompoundTag data = saveForItem();
			for (String key : new String[]{"equipment", "order", "upkeep_order", "drop_chances", "Health", "DeathTime", "HurtTime"}) {
				data.remove(key);
			}
			townHall.addDeath(new TownHallBlockEntity.Death(message, data));
		}
	}

	/** Puts a dead npc back in the world, weak and without anything. It works for the owner of the priest from now on. */
	public static boolean resurrect(ServerLevel level, CompoundTag data, PlayerOwnedNpc priest) {
		PlayerOwnedNpc npc = AWEntities.PLAYER_NPC.create(level, EntitySpawnReason.TRIGGERED);
		if (npc == null) {
			return false;
		}
		TypedEntityData.of(npc.getType(), data).loadInto(npc);
		npc.owner = priest.owner;
		npc.townHallPos = priest.townHallPos;
		npc.setHealth(npc.getMaxHealth() / 2);
		npc.snapTo(priest.getX(), priest.getY(), priest.getZ(), priest.getYRot(), 0);
		return level.addFreshEntity(npc);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		for (ItemStack stack : getItems().removeAllItems()) {
			spawnAtLocation(level, stack);
		}
	}

	// Saving

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		upkeep.read(values);
		levels.read(values);
		owner = values.read("owner", NameAndId.CODEC).orElse(null);
		followedPlayer = values.read("followed_player", UUIDUtil.CODEC).orElse(null);
		entityData.set(FOLLOWING, followedPlayer != null);
		upkeepPos = values.read("upkeep_pos", BlockPos.CODEC).orElse(null);
		townHallPos = values.read("town_hall", BlockPos.CODEC).orElse(null);
		command = values.read("command", NpcCommand.CODEC).orElse(null);
		getItems().setItem(ORDER_SLOT, values.read("order", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		getItems().setItem(UPKEEP_ORDER_SLOT, values.read("upkeep_order", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		setRole(values.read("role", NpcRole.CODEC).orElse(NpcRole.WORKER));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		upkeep.write(values);
		levels.write(values);
		values.store("role", NpcRole.CODEC, getRole());
		values.storeNullable("owner", NameAndId.CODEC, owner);
		values.storeNullable("followed_player", UUIDUtil.CODEC, followedPlayer);
		values.storeNullable("upkeep_pos", BlockPos.CODEC, upkeepPos);
		values.storeNullable("town_hall", BlockPos.CODEC, townHallPos);
		values.storeNullable("command", NpcCommand.CODEC, command);
		storeStack(values, "order", getItems().getItem(ORDER_SLOT));
		storeStack(values, "upkeep_order", getItems().getItem(UPKEEP_ORDER_SLOT));
	}

	private static void storeStack(ValueOutput values, String name, ItemStack stack) {
		if (!stack.isEmpty()) {
			values.store(name, ItemStack.CODEC, stack);
		}
	}

	private CompoundTag saveForItem() {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level().registryAccess());
		addAdditionalSaveData(output);
		// These only make sense where it was picked up.
		for (String key : new String[]{"followed_player", "upkeep_pos", "town_hall", "command", "home", "leash"}) {
			output.discard(key);
		}
		return output.buildResult();
	}

	@Override
	public ItemStack item() {
		ItemStack stack = new ItemStack(AWItems.NPC_SPAWNER);
		stack.applyComponents(DataComponentMap.builder().set(DataComponents.ENTITY_DATA, TypedEntityData.of(getType(), saveForItem())).build());
		return stack;
	}

	// Interaction

	@Override
	protected @NotNull InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!EntityHelper.getItemFromEitherHand(player, AWItems.COMMAND_BATONS).isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		if (!canBeCommandedBy(player)) {
			if (canTradeWith(player)) {
				openTrades(serverPlayer);
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		}
		if (player.isShiftKeyDown()) {
			followPlayer(serverPlayer, !isFollowingPlayer());
			return InteractionResult.SUCCESS_SERVER;
		}

		ItemStack handStack = player.getItemInHand(hand);
		int food = upkeep.getValue(handStack);
		if (food > 0 && upkeep.getTicksRemaining() < getUpkeepAmount()) {
			handStack.consume(1, player);
			upkeep.add(food);
			return InteractionResult.SUCCESS_SERVER;
		}
		EquipmentSlot preferredSlot = getEquipmentSlotForItem(handStack);
		if (preferredSlot.isArmor() && equip(player, preferredSlot, handStack, hand)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		return super.mobInteract(player, hand);
	}

	// Copied from ArmorStandEntity!
	private boolean equip(Player player, EquipmentSlot slot, ItemStack stack, InteractionHand hand) {
		ItemStack itemStack = this.getItemBySlot(slot);
		if (player.hasInfiniteMaterials() && itemStack.isEmpty() && !stack.isEmpty()) {
			this.setItemSlot(slot, stack.copyWithCount(1));
			return true;
		}
		if (!stack.isEmpty() && stack.getCount() > 1) {
			if (!itemStack.isEmpty()) {
				return false;
			}
			this.setItemSlot(slot, stack.split(1));
			return true;
		}
		this.setItemSlot(slot, stack);
		player.setItemInHand(hand, itemStack);
		return true;
	}
}
