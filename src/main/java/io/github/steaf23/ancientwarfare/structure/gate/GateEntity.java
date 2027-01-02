package io.github.steaf23.ancientwarfare.structure.gate;

import net.minecraft.server.level.ServerPlayer;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.NameAndId;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** A gate of any size between two corners. The blocks it closes are filled with {@link GateProxyBlock}. */
public class GateEntity extends Entity {
	private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<BlockPos> FIRST = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<BlockPos> SECOND = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.DIRECTION);
	private static final EntityDataAccessor<Integer> HEALTH = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
	/** 1 while it opens, -1 while it closes. */
	private static final EntityDataAccessor<Integer> MOVING = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
	/** Where it was when it last started or stopped. */
	private static final EntityDataAccessor<Float> EDGE = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.FLOAT);

	private static final int SOUND_INTERVAL = 15;
	private static final int PROXY_CHECK_INTERVAL = 40;

	private float edge;
	private float previousEdge;
	private int hurtTicks;
	private int invulnerableTicks;
	private int soundTicks = SOUND_INTERVAL;
	private boolean firstPowered;
	private boolean secondPowered;
	private @Nullable NameAndId owner;

	/** Only on the client. */
	private int previousHealth = 0;

	public GateEntity(EntityType<? extends GateEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static GateEntity create(Level level, GateType type, BlockPos first, BlockPos second, Direction facing, @Nullable NameAndId owner) {
		GateEntity gate = new GateEntity(AWEntities.GATE, level);
		gate.owner = owner;
		gate.entityData.set(TYPE, type.ordinal());
		gate.entityData.set(FIRST, first);
		gate.entityData.set(SECOND, second);
		gate.entityData.set(HEALTH, type.maxHealth());
		gate.setFacing(facing);
		gate.align();
		return gate;
	}

	/** The gate that closes this block, or whose bridge covers it. */
	public static @Nullable GateEntity at(Level level, BlockPos pos) {
		for (GateEntity gate : level.getEntitiesOfClass(GateEntity.class, new AABB(pos).inflate(32))) {
			if (gate.covers(pos)) {
				return gate;
			}
		}
		return null;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TYPE, 0);
		builder.define(FIRST, BlockPos.ZERO);
		builder.define(SECOND, BlockPos.ZERO);
		builder.define(FACING, Direction.NORTH);
		builder.define(HEALTH, 1);
		builder.define(MOVING, 0);
		builder.define(EDGE, 0f);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (!level().isClientSide()) {
			return;
		}
		if (accessor.equals(EDGE)) {
			edge = entityData.get(EDGE);
			previousEdge = edge;
		} else if (accessor.equals(HEALTH)) {
			if (getHealth() < previousHealth && tickCount > 0) {
				hurtTicks = 20;
			}
			previousHealth = getHealth();
		}
	}

	public GateType gateType() {
		return GateType.values()[Math.clamp(entityData.get(TYPE), 0, GateType.values().length - 1)];
	}

	public BlockPos first() {
		return entityData.get(FIRST);
	}

	public BlockPos second() {
		return entityData.get(SECOND);
	}

	public BlockPos min() {
		return BlockPos.min(first(), second());
	}

	public BlockPos max() {
		return BlockPos.max(first(), second());
	}

	public boolean isWideOnX() {
		return first().getX() != second().getX();
	}

	public int width() {
		BlockPos size = max().subtract(min());
		return Math.max(size.getX(), size.getZ()) + 1;
	}

	public int height() {
		return max().getY() - min().getY() + 1;
	}

	/** The side to which a drawbridge falls. */
	public Direction facing() {
		return entityData.get(FACING);
	}

	private void setFacing(Direction facing) {
		boolean alongGate = isWideOnX() ? facing.getAxis() == Direction.Axis.X : first().getZ() != second().getZ() && facing.getAxis() == Direction.Axis.Z;
		entityData.set(FACING, alongGate ? facing.getClockWise() : facing);
	}

	public int getHealth() {
		return entityData.get(HEALTH);
	}

	public float hurtAmount() {
		return hurtTicks / 20f;
	}

	public float edge(float partialTick) {
		return Mth.lerp(partialTick, previousEdge, edge);
	}

	public boolean isClosed() {
		return entityData.get(MOVING) == 0 && edge == 0;
	}

	public boolean isOpen() {
		return entityData.get(MOVING) == 0 && edge >= openEdge();
	}

	private float openEdge() {
		return gateType().distance(width(), height());
	}

	public @Nullable NameAndId owner() {
		return owner;
	}

	private void align() {
		BlockPos min = min();
		BlockPos max = max();
		setPos((min.getX() + max.getX() + 1) / 2.0, min.getY(), (min.getZ() + max.getZ() + 1) / 2.0);
	}

	/** Only the top of an open gate is in the way. */
	@Override
	protected AABB makeBoundingBox(Vec3 position) {
		if (entityData == null) {
			return super.makeBoundingBox(position);
		}
		AABB box = AABB.encapsulatingFullBlocks(first(), second());
		if (edge == 0 || (gateType() == GateType.DRAWBRIDGE && !isOpen())) {
			return box;
		}
		return gateType() == GateType.DRAWBRIDGE ? AABB.encapsulatingFullBlocks(min(), bridgeEnd()) : box.setMinY(box.maxY - 0.5);
	}

	/** The corner of the open bridge that is the farthest away. */
	private BlockPos bridgeEnd() {
		return max().below(height() - 1).relative(facing(), height() - 1);
	}

	private boolean covers(BlockPos pos) {
		return isBetween(pos, min(), max()) || (gateType() == GateType.DRAWBRIDGE && isBetween(pos, BlockPos.min(min(), bridgeEnd()), BlockPos.max(min(), bridgeEnd())));
	}

	private static boolean isBetween(BlockPos pos, BlockPos min, BlockPos max) {
		return pos.getX() >= min.getX() && pos.getX() <= max.getX()
				&& pos.getY() >= min.getY() && pos.getY() <= max.getY()
				&& pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
	}

	@Override
	public void tick() {
		super.tick();
		previousEdge = edge;
		if (hurtTicks > 0) {
			hurtTicks--;
		}
		if (invulnerableTicks > 0) {
			invulnerableTicks--;
		}
		move();
		if (level() instanceof ServerLevel level) {
			if (tickCount == 1) {
				align();
			}
			checkPower(level);
			if (tickCount % PROXY_CHECK_INTERVAL == 1) {
				updateProxies(level);
			}
		}
		setBoundingBox(makeBoundingBox(position()));
	}

	private void move() {
		int moving = entityData.get(MOVING);
		if (moving == 0) {
			return;
		}
		edge = Math.clamp(edge + moving * gateType().speed(), 0, openEdge());
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (soundTicks++ == SOUND_INTERVAL) {
			level.playSound(null, first(), gateType().moveSound(), SoundSource.BLOCKS, 2, 1);
			soundTicks = 0;
		}
		if (edge == 0 || edge == openEdge()) {
			soundTicks = SOUND_INTERVAL;
			setMoving(level, 0);
		}
	}

	private void setMoving(ServerLevel level, int moving) {
		entityData.set(MOVING, moving);
		entityData.set(EDGE, edge);
		updateProxies(level);
	}

	private void checkPower(ServerLevel level) {
		int y = min().getY();
		boolean first = level.hasNeighborSignal(first().atY(y));
		boolean second = level.hasNeighborSignal(second().atY(y));
		boolean activate = (first && !firstPowered) || (second && !secondPowered);
		firstPowered = first;
		secondPowered = second;
		if (activate) {
			activate(level);
		}
	}

	/** Opens or closes it, also when it's already moving. */
	public void activate(ServerLevel level) {
		boolean open = entityData.get(MOVING) == 0 ? edge == 0 : entityData.get(MOVING) < 0;
		if (!open || canOpen(level)) {
			setMoving(level, open ? 1 : -1);
		}
	}

	private boolean canOpen(Level level) {
		if (gateType() != GateType.DRAWBRIDGE) {
			return true;
		}
		for (BlockPos pos : BlockPos.betweenClosed(min(), bridgeEnd())) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && !state.is(AWBlocks.GATE_PROXY)) {
				return false;
			}
		}
		return true;
	}

	private void updateProxies(ServerLevel level) {
		boolean closed = isClosed();
		boolean wideOnX = isWideOnX();
		BlockPos min = min();
		BlockPos max = max();
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			boolean side = pos.getX() == (wideOnX ? min : pos).getX() && pos.getZ() == (wideOnX ? pos : min).getZ()
					|| pos.getX() == (wideOnX ? max : pos).getX() && pos.getZ() == (wideOnX ? pos : max).getZ();
			GateProxyBlock.Part part;
			if (closed) {
				part = wideOnX ? GateProxyBlock.Part.CLOSED_X : GateProxyBlock.Part.CLOSED_Z;
			} else if (side && width() > 2) {
				part = wideOnX ? GateProxyBlock.Part.FRAME_X : GateProxyBlock.Part.FRAME_Z;
			} else {
				part = GateProxyBlock.Part.OPEN;
			}
			placeProxy(level, pos, part);
		}
		if (gateType() == GateType.DRAWBRIDGE) {
			if (isOpen()) {
				forEachFloor(pos -> placeProxy(level, pos, GateProxyBlock.Part.FLOOR));
			} else {
				removeFloor(level);
			}
		}
	}

	private void forEachFloor(Consumer<BlockPos> action) {
		BlockPos.betweenClosed(min(), bridgeEnd()).forEach(action);
	}

	/** The part of the bridge that is not under the gate itself. */
	private void removeFloor(ServerLevel level) {
		forEachFloor(pos -> {
			if (!isBetween(pos, min(), max()) && level.getBlockState(pos).is(AWBlocks.GATE_PROXY)) {
				level.removeBlock(pos, false);
			}
		});
	}

	private static void placeProxy(ServerLevel level, BlockPos pos, GateProxyBlock.Part part) {
		BlockState current = level.getBlockState(pos);
		BlockState proxy = AWBlocks.GATE_PROXY.defaultBlockState().setValue(GateProxyBlock.PART, part);
		if (current == proxy) {
			return;
		}
		if (!current.isAir() && !current.is(AWBlocks.GATE_PROXY)) {
			level.destroyBlock(pos, true);
		}
		level.setBlock(pos, proxy, Block.UPDATE_ALL);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		boolean friend = Ownership.isFriend(owner, player);
		if (!player.isCreative() && owner != null && !friend) {
			if (!level().isClientSide()) {
				player.sendOverlayMessage(Component.translatable("message.ancientwarfare.gate.not_yours"));
			}
			return InteractionResult.FAIL;
		}
		if (level() instanceof ServerLevel level) {
			if (!player.isSecondaryUseActive()) {
				activate(level);
			} else if (canBeControlledBy(player) && player instanceof ServerPlayer serverPlayer) {
				GateControl.open(serverPlayer, this);
			}
		}
		return InteractionResult.SUCCESS;
	}

	boolean canBeControlledBy(Player player) {
		return player.isCreative() || Ownership.isFriend(owner, player);
	}

	/** By name, also of someone who is not in the game now. */
	void setOwner(ServerLevel level, String name) {
		if (name.isEmpty()) {
			owner = null;
			return;
		}
		ServerPlayer online = level.getServer().getPlayerList().getPlayerByName(name);
		owner = online == null ? level.getServer().services().nameToIdCache().get(name).orElseGet(() -> NameAndId.createOffline(name)) : online.nameAndId();
	}

	void repack(ServerLevel level) {
		spawnAtLocation(level, getPickResult());
		discard();
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(AWItems.GATES.get(gateType()));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (isRemoved() || damage < 0 || isInsensitiveTo(source)) {
			return false;
		}
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			damage *= 10;
		} else {
			if (invulnerableTicks > 0) {
				return false;
			}
			invulnerableTicks = 10;
		}
		playSound(gateType().hurtSound(), 1, 1);
		if (source.getDirectEntity() instanceof AbstractArrow) {
			return false;
		}
		if (source.getDirectEntity() instanceof LivingEntity attacker && !attacker.getMainHandItem().isEmpty()) {
			damage /= resistanceAgainst(attacker.getMainHandItem());
		}
		int health = Math.max(0, (int) (getHealth() - damage));
		entityData.set(HEALTH, health);
		if (health == 0) {
			playSound(gateType().breakSound(), 1, 1);
			discard();
		}
		return true;
	}

	/** An axe is needed for wood and a pickaxe for iron, even those don't do much. */
	private float resistanceAgainst(ItemStack weapon) {
		if (gateType().isWooden()) {
			return weapon.is(ItemTags.AXES) ? 2 : 4;
		}
		if (!weapon.is(ItemTags.PICKAXES)) {
			return 4;
		}
		return AWItems.getToolSpeed(weapon) >= 8 ? 2 : 3;
	}

	private static boolean isInsensitiveTo(DamageSource source) {
		return source.is(DamageTypes.FALLING_ANVIL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL)
				|| source.is(DamageTypes.FALLING_BLOCK) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.STARVE);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (reason.shouldDestroy() && !isRemoved() && level() instanceof ServerLevel level) {
			if (gateType() == GateType.DRAWBRIDGE) {
				removeFloor(level);
			}
			for (BlockPos pos : BlockPos.betweenClosed(min(), max())) {
				if (level.getBlockState(pos).is(AWBlocks.GATE_PROXY)) {
					level.removeBlock(pos, false);
				}
			}
		}
		super.remove(reason);
	}

	@Override
	public @Nullable PlayerTeam getTeam() {
		return owner == null ? super.getTeam() : level().getScoreboard().getPlayersTeam(owner.name());
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public void push(double x, double y, double z) {
	}

	@Override
	public void push(Entity entity) {
	}

	@Override
	public boolean canUsePortal(boolean allowPassengers) {
		return false;
	}

	@Override
	public SoundSource getSoundSource() {
		return SoundSource.BLOCKS;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(TYPE, input.read("gate_type", GateType.CODEC).orElse(GateType.VERTICAL_WOODEN).ordinal());
		entityData.set(FIRST, input.read("pos1", BlockPos.CODEC).orElse(blockPosition()));
		entityData.set(SECOND, input.read("pos2", BlockPos.CODEC).orElse(blockPosition()));
		setFacing(input.read("gate_facing", Direction.CODEC).filter(facing -> facing.getAxis().isHorizontal()).orElse(Direction.NORTH));
		entityData.set(HEALTH, input.getIntOr("health", gateType().maxHealth()));
		entityData.set(MOVING, input.getIntOr("moving", 0));
		edge = input.getFloatOr("edge", 0);
		previousEdge = edge;
		entityData.set(EDGE, edge);
		firstPowered = input.getBooleanOr("first_powered", false);
		secondPowered = input.getBooleanOr("second_powered", false);
		owner = input.read("owner", NameAndId.CODEC).orElse(null);
		align();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.store("gate_type", GateType.CODEC, gateType());
		output.store("pos1", BlockPos.CODEC, first());
		output.store("pos2", BlockPos.CODEC, second());
		output.store("gate_facing", Direction.CODEC, facing());
		output.putInt("health", getHealth());
		output.putInt("moving", entityData.get(MOVING));
		output.putFloat("edge", edge);
		output.putBoolean("first_powered", firstPowered);
		output.putBoolean("second_powered", secondPowered);
		output.storeNullable("owner", NameAndId.CODEC, owner);
	}
}
