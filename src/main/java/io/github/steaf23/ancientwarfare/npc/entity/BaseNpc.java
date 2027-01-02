package io.github.steaf23.ancientwarfare.npc.entity;

import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.menu.TownHallContainerMenu;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Ghast;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcMeleeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcGoal;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import java.util.List;
import io.github.steaf23.ancientwarfare.npc.bard.SongSettings;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcNavigation;
import io.github.steaf23.ancientwarfare.npc.faction.NpcSounds;
import io.github.steaf23.ancientwarfare.npc.trade.TradeMenu;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Items;
import io.github.steaf23.ancientwarfare.core.item.ItemConvertible;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenProvider;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

public abstract class BaseNpc extends PathfinderMob implements EntityScreenProvider, ItemConvertible, RangedAttackMob {


	private static final Identifier RIDDEN = AncientWarfare.id("ridden_by_npc");
	private static final double HORSE_SPEED = 1;
	/** Together with what a horse has already, as far as the npcs look for a way. */
	private static final double HORSE_RANGE = 48;
	private static final int HEAL_TIME = 200;

	private static final int TASK_TIME = 5;
	/** How far away an npc hits something, from the edge of one to the edge of the other. */
	private static final double MELEE_RANGE = 2.5;
	/** This far from its home, an npc attacks what is as far away as it can see. Further away it does that less, and closer to it more. */
	private static final double LEASH = 20;
	private static final double MIN_CHASE_RANGE = 3;

	private static final EntityDataAccessor<Integer> TASKS = SynchedEntityData.defineId(BaseNpc.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(BaseNpc.class, EntityDataSerializers.STRING);

	private final NpcHome home;
	private NpcOverrides overrides = NpcOverrides.NONE;

	private String name = "";

	private final SimpleContainer items;
	private SongSettings songs = SongSettings.DEFAULT;
	private @Nullable Player customer;


	public BaseNpc(EntityType<? extends PathfinderMob> entityType, Level world) {
		super(entityType, world);
		this.home = new NpcHome();
		items = new SimpleContainer(2);
	}

	public static AttributeSupplier.Builder createNpcAttributes() {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.MOVEMENT_SPEED, 0.325)
				.add(Attributes.FOLLOW_RANGE, 60.0)
				.add(Attributes.ATTACK_DAMAGE, 1.0)
				.add(Attributes.ATTACK_SPEED);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(TASKS, 0);
		entityData.define(SKIN, "");
	}

	// How it looks, and what it is doing

	public NpcSkin getSkin() {
		return NpcSkin.parse(entityData.get(SKIN));
	}

	public void setSkin(NpcSkin skin) {
		entityData.set(SKIN, skin.asString());
	}

	/** What it does now, the client knows that too. */
	public List<NpcTask> getTasks() {
		return NpcTask.fromMask(entityData.get(TASKS));
	}

	private void updateTasks() {
		int mask = 0;
		for (WrappedGoal goal : goalSelector.getAvailableGoals()) {
			if (goal.isRunning()) {
				mask |= switch (goal.getGoal()) {
					case NpcGoal<?> npcGoal -> npcGoal.getTaskMask();
					case NpcMeleeGoal _ -> NpcTask.ATTACK.mask();
					case WaterAvoidingRandomStrollGoal _ -> NpcTask.WANDER.mask();
					default -> 0;
				};
			}
		}
		if (getNavigation().isInProgress()) {
			mask |= NpcTask.MOVE.mask();
		}
		entityData.set(TASKS, mask);
	}

	// What a player in creative mode can change

	public NpcOverrides getOverrides() {
		return overrides;
	}

	public void setOverrides(NpcOverrides overrides) {
		this.overrides = overrides;
		updateBaseAttributes();
		if (overrides.health() > 0) {
			setHealth(getMaxHealth());
		}
	}

	/** Sets the attributes to what they are for this kind of npc, and then to what the player chose. */
	protected void updateBaseAttributes() {
		if (overrides.health() > 0) {
			getAttribute(Attributes.MAX_HEALTH).setBaseValue(overrides.health());
		}
		if (overrides.damage() >= 0) {
			getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(overrides.damage());
		}
		if (getHealth() > getMaxHealth()) {
			setHealth(getMaxHealth());
		}
	}

	@Override
	public int getArmorValue() {
		return overrides.armor() >= 0 ? overrides.armor() : super.getArmorValue();
	}

	/** One that may not move doesn't attack either, unless it can do that where it is. */
	@Override
	protected void updateControlFlags() {
		super.updateControlFlags();
		if (!overrides.canMove()) {
			goalSelector.setControlFlag(Goal.Flag.MOVE, false);
			targetSelector.setControlFlag(Goal.Flag.TARGET, false);
		}
	}

	// Fighting

	/** Who this npc follows, and should not run away from. */
	public @Nullable Player getFollowedPlayer() {
		return null;
	}

	/** Only with a bow they can hit what flies high above them. */
	@Override
	public boolean canAttack(LivingEntity target) {
		return super.canAttack(target) && (isHoldingBow() || isPassenger() || !(target instanceof Ghast || target instanceof Phantom));
	}

	/** Whether it stays where it is, and only shoots what comes close enough. */
	public boolean standsGround() {
		return false;
	}

	/** Whether the target is close enough to go there, for how far away its home or its leader is. */
	public boolean canChase(LivingEntity target) {
		double away;
		Player leader = getFollowedPlayer();
		if (leader != null) {
			away = distanceTo(leader);
		} else if (home.exists()) {
			away = Math.sqrt(distanceToSqr(Vec3.atBottomCenterOf(home.getPosition()))) / LEASH;
		} else {
			return true;
		}
		return distanceTo(target) < Math.max(getAttributeValue(Attributes.FOLLOW_RANGE) / away, MIN_CHASE_RANGE);
	}

	/** They reach further than monsters do. */
	@Override
	public boolean isWithinMeleeAttackRange(LivingEntity target) {
		if (super.isWithinMeleeAttackRange(target)) {
			return true;
		}
		double range = (getBbWidth() + target.getBbWidth()) / 2 + MELEE_RANGE;
		return !getMainHandItem().has(DataComponents.ATTACK_RANGE) && distanceToSqr(target) <= range * range;
	}

	/** With somebody on it that knows the way, a horse goes faster and further. */
	@Override
	public boolean startRiding(Entity mount, boolean force, boolean sendEvent) {
		boolean riding = super.startRiding(mount, force, sendEvent);
		if (riding && mount instanceof AbstractHorse horse && !level().isClientSide()) {
			horse.setEating(false);
			horse.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(RIDDEN, HORSE_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
			horse.getAttribute(Attributes.FOLLOW_RANGE).addOrUpdateTransientModifier(new AttributeModifier(RIDDEN, HORSE_RANGE, AttributeModifier.Operation.ADD_VALUE));
		}
		return riding;
	}

	@Override
	public void removeVehicle() {
		if (getVehicle() instanceof AbstractHorse horse && !level().isClientSide()) {
			horse.getNavigation().stop();
			horse.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(RIDDEN);
			horse.getAttribute(Attributes.FOLLOW_RANGE).removeModifier(RIDDEN);
		}
		super.removeVehicle();
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() || !isAlive()) {
			return;
		}
		if (tickCount % HEAL_TIME == 0 && healsByItself()) {
			heal(1);
		}
		if (tickCount % TASK_TIME == 0) {
			updateTasks();
		}
	}

	protected boolean healsByItself() {
		return true;
	}

	public NpcSounds getSounds() {
		return NpcSounds.get("human");
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return getSounds().hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return getSounds().death();
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	/** The beds are often against a wall, or below another one. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return super.isInvulnerableTo(level, source) || isSleeping() && source.is(DamageTypes.IN_WALL);
	}

	/** Whether this npc attacks the given entity, or flees from it, when it sees it. */
	public abstract boolean isHostileTowards(Entity entity);

	public boolean isHoldingBow() {
		return getMainHandItem().getItem() instanceof BowItem;
	}

	// Trading

	/** What this npc sells. */
	public List<TradeOffer> getOffers() {
		return List.of();
	}

	/** Trades once. Returns false when that is not possible. */
	public boolean trade(Player player, int index) {
		return false;
	}

	public boolean canTradeWith(Player player) {
		return false;
	}

	/** The player that looks at what this npc sells. */
	public @Nullable Player getCustomer() {
		if (customer != null && !(customer.containerMenu instanceof TradeMenu menu && menu.getTrader() == this)) {
			customer = null;
		}
		return customer;
	}

	protected @Nullable Component whyNoTrades() {
		return getOffers().isEmpty() ? Component.translatable("gui.ancientwarfare.trade.none") : null;
	}

	/** Shows the offers to the player, unless there is another customer already. */
	protected void openTrades(ServerPlayer player) {
		if (getCustomer() != null || !canTradeWith(player)) {
			return;
		}
		Component problem = whyNoTrades();
		// In creative mode there is a button to add some.
		if (problem != null && !(player.isCreative() && this instanceof FactionNpc)) {
			player.sendOverlayMessage(problem);
			return;
		}
		TradeMenu.open(player, this);
		customer = player;
	}

	/** The songs that this npc plays when it is a bard. */
	public SongSettings getSongs() {
		return songs;
	}

	public void setSongs(SongSettings songs) {
		this.songs = songs;
	}

	/** How far off the arrows of this npc are. */
	protected float getArrowInaccuracy() {
		return 1.0f;
	}

	@Override
	public void performRangedAttack(LivingEntity target, float power) {
		if (!(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		ItemStack ammunition = new ItemStack(Items.ARROW);
		AbstractArrow arrow = ProjectileUtil.getMobArrow(this, ammunition, power, getMainHandItem());
		double x = target.getX() - getX();
		double y = target.getY(1.0 / 3.0) - arrow.getY();
		double z = target.getZ() - getZ();
		// Faster the further away the target is, otherwise it falls to the ground before it gets there.
		double distance = distanceTo(target);
		float speed = (float) (0.00013 * distance * distance + 0.02 * distance + 1.25);
		arrow.setBaseDamage(power * 2 + getRandom().nextGaussian() * 0.25);
		Projectile.spawnProjectileUsingShoot(arrow, serverLevel, ammunition, x, y + Math.sqrt(x * x + z * z) * 0.2, z, speed, getArrowInaccuracy());
		playSound(SoundEvents.ARROW_SHOOT, 1.0f, 1.0f / (getRandom().nextFloat() * 0.4f + 0.8f));
	}

	@Override
	protected @NotNull PathNavigation createNavigation(Level level) {
		NpcNavigation navigation = new NpcNavigation(this, level);
		navigation.setCanOpenDoors(true);
		return navigation;
	}

	@Override
	protected @NotNull InteractionResult mobInteract(Player player, InteractionHand hand) {
		player.openMenu(this);

		return InteractionResult.SUCCESS;
	}

	@Override
	protected float getDamageAfterArmorAbsorb(DamageSource source, float amount) {
		return super.getDamageAfterArmorAbsorb(source, amount);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);

		values.putString("name", getNpcName());
		home.write(values);
		if (!songs.equals(SongSettings.DEFAULT)) {
			values.store("songs", SongSettings.CODEC, songs);
		}
		if (!getSkin().equals(NpcSkin.DEFAULT)) {
			values.store("skin", NpcSkin.CODEC, getSkin());
		}
		if (!overrides.equals(NpcOverrides.NONE)) {
			values.store("overrides", NpcOverrides.CODEC, overrides);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);

		setNpcName(values.getStringOr("name", ""));
		home.read(values);
		songs = values.read("songs", SongSettings.CODEC).orElse(SongSettings.DEFAULT);
		setSkin(values.read("skin", NpcSkin.CODEC).orElse(NpcSkin.DEFAULT));
		overrides = values.read("overrides", NpcOverrides.CODEC).orElse(NpcOverrides.NONE);
	}

	public NpcHome getHome() {
		return home;
	}

	//FIXME: Refactor this to not use raw parsing but instead the data appliers from the container.
	@Override
	public @NonNull EntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		ScreenData compound = new ScreenData();
		ByteBuf buf = Unpooled.buffer();
		ByteBufCodecs.STRING_UTF8.encode(buf, getNpcName());
		compound.put("name", buf.array());
		ByteBuf songsBuf = Unpooled.buffer();
		SongSettings.STREAM_CODEC.encode(songsBuf, songs);
		compound.put("songs", songsBuf.array());
		compound.put("overrides", TownHallContainerMenu.encode(NpcOverrides.STREAM_CODEC, overrides));
		compound.put("stands_ground", TownHallContainerMenu.encode(ByteBufCodecs.BOOL, standsGround()));
		compound.put("can_recall", TownHallContainerMenu.encode(ByteBufCodecs.BOOL, NpcContainerMenu.canRecall(player)));
		return new EntityScreenData(this, compound);
	}

	@Override
	public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
		return new NpcContainerMenu(syncId, playerInventory, this);
	}

	public SimpleContainer getItems() {
		return items;
	}

	public void setNpcName(String name) {
		this.name = name;

		setCustomName(name.isEmpty() ? null : Component.literal(name));
	}

	public String getNpcName() {
		return this.name;
	}


	public void recall(@NotNull ServerPlayer toPlayer) {
		ItemStack item = item();
		if (!toPlayer.addItem(item)) {
			toPlayer.drop(item, true, Prediction.PREDICTED);
		}
		toPlayer.closeContainer();

		discard();
	}

	@Override
	public @Nullable ItemStack getPickResult() {
		return item();
	}
}
