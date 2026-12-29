package io.github.steaf23.ancientwarfare.npc.entity;

import java.util.List;
import io.github.steaf23.ancientwarfare.npc.bard.SongSettings;
import io.github.steaf23.ancientwarfare.npc.trade.TradeMenu;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.resources.Identifier;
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
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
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

	private final NpcHome home;
	private final NpcSkin skin; // FIXME: IMPLEMENT

	private String name = "";

	private final SimpleContainer items;
	private SongSettings songs = SongSettings.DEFAULT;
	private @Nullable Player customer;


	public BaseNpc(EntityType<? extends PathfinderMob> entityType, Level world) {
		super(entityType, world);
		this.home = new NpcHome();
		this.skin = new NpcSkin();
		items = new SimpleContainer(2);
		setCustomNameVisible(true);
	}

	public static AttributeSupplier.Builder createNpcAttributes() {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.MOVEMENT_SPEED, 0.325)
				.add(Attributes.FOLLOW_RANGE, 60.0)
				.add(Attributes.ATTACK_DAMAGE, 1.0);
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

	/** Shows the offers to the player, unless there is another customer already. */
	protected void openTrades(ServerPlayer player) {
		if (getCustomer() != null || !canTradeWith(player)) {
			return;
		}
		if (getOffers().isEmpty()) {
			player.sendOverlayMessage(Component.translatable("gui.ancientwarfare.trade.none"));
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
		return 3.0f;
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
		Projectile.spawnProjectileUsingShoot(arrow, serverLevel, ammunition, x, y + Math.sqrt(x * x + z * z) * 0.2, z, 1.6f, getArrowInaccuracy());
		playSound(SoundEvents.ARROW_SHOOT, 1.0f, 1.0f / (getRandom().nextFloat() * 0.4f + 0.8f));
	}

	@Override
	protected @NotNull PathNavigation createNavigation(Level level) {
		GroundPathNavigation navigation = new GroundPathNavigation(this, level);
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
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);

		setNpcName(values.getStringOr("name", ""));
		home.read(values);
		songs = values.read("songs", SongSettings.CODEC).orElse(SongSettings.DEFAULT);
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

		setCustomName(Component.empty().append(Component.literal("NPC").withStyle(ChatFormatting.BOLD, ChatFormatting.RED)).append(" " + name));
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
