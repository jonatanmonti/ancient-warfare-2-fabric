package io.github.steaf23.ancientwarfare.npc.entity.faction;

import io.github.steaf23.ancientwarfare.npc.faction.FactionSync;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.util.FactionOwned;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.ai.BlockGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.CommanderGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.FactionHomeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.FenceGateGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.HealGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcBowGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.NpcMeleeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.PotionGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.SiegeGoal;
import io.github.steaf23.ancientwarfare.npc.entity.ai.SingGoal;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.npc.faction.FactionReputation;
import io.github.steaf23.ancientwarfare.npc.faction.FactionShop;
import io.github.steaf23.ancientwarfare.npc.faction.NpcSounds;
import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentEmpty;
import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentFixed;
import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentTable;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class FactionNpc extends BaseNpc implements FactionOwned {

	private static final EntityDataAccessor<String> NPC_DATA = SynchedEntityData.defineId(FactionNpc.class, EntityDataSerializers.STRING);
	/** These are for the client, that doesn't know the data of the npcs. */
	private static final EntityDataAccessor<String> SOUND_SET = SynchedEntityData.defineId(FactionNpc.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Float> THINNESS = SynchedEntityData.defineId(FactionNpc.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> SKIN_VARIANT = SynchedEntityData.defineId(FactionNpc.class, EntityDataSerializers.INT);

	private static final Codec<Map<UUID, Long>> REVENGE_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG);
	private static final Set<Identifier> POISON_IMMUNE = Set.of(AncientWarfare.id("lizardman"), AncientWarfare.id("coven"));
	private static final int HIT_REVENGE_TIME = 300;
	private static final int DEATH_REVENGE_TIME = 6000;
	private static final int REVENGE_CHECK_TIME = 60;
	private static final double REVENGE_RANGE = 50;
	private static final double GUARD_RANGE = 30;
	private static final float ATTACK_SOUND_CHANCE = 0.2f;
	private static final float SMITE_DAMAGE = 2.5f;

	/** The players that attacked it, or killed somebody of its faction close by, and until when it is angry with them. */
	private final Map<UUID, Long> revenge = new HashMap<>();
	private boolean waitsForRain;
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
		entityData.define(SOUND_SET, NpcSounds.NONE.toString());
		entityData.define(THINNESS, 1f);
		// cap it at 1000 to not have negative skin variants
		entityData.define(SKIN_VARIANT, 0);
	}

	private void addGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(0, new OpenDoorGoal(this, true));
		goalSelector.addGoal(0, new FenceGateGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.25) {
			@Override
			protected boolean shouldPanic() {
				return isCivilian() && (getLastHurtByMob() != null || super.shouldPanic());
			}

			@Override
			protected boolean findRandomPosition() {
				LivingEntity attacker = getLastHurtByMob();
				Vec3 away = attacker == null ? null : DefaultRandomPos.getPosAway(FactionNpc.this, 10, 4, attacker.position());
				if (away == null) {
					return super.findRandomPosition();
				}
				posX = away.x;
				posY = away.y;
				posZ = away.z;
				return true;
			}
		});
		goalSelector.addGoal(2, new RestrictSunGoal(this) {
			@Override
			public boolean canUse() {
				return npcData.additional().burnsInSun() && super.canUse();
			}
		});
		goalSelector.addGoal(3, new FleeSunGoal(this, 1.0) {
			@Override
			public boolean canUse() {
				return npcData.additional().burnsInSun() && super.canUse();
			}
		});
		goalSelector.addGoal(2, new SiegeGoal(this, () -> isType("siege_engineer")));
		goalSelector.addGoal(2, new FactionHomeGoal(this));
		goalSelector.addGoal(3, new BlockGoal(this));
		goalSelector.addGoal(4, new NpcBowGoal(this, () -> getAttributeValue(Attributes.FOLLOW_RANGE), 45));
		goalSelector.addGoal(5, new HealGoal(this, () -> isType("priest"), () -> npcData.additional().healPerTry()));
		goalSelector.addGoal(6, new PotionGoal(this, () -> isType("priest")));
		goalSelector.addGoal(7, new NpcMeleeGoal(this));
		goalSelector.addGoal(6, new CommanderGoal(this, () -> isType("leader") ? 1 : isType("elite_leader") ? 2 : 0,
				other -> other instanceof FactionNpc npc && npc.isInFactionOf(this) && !npc.isLeader()));
		goalSelector.addGoal(7, new SingGoal(this, () -> isType("bard")));
		goalSelector.addGoal(101, new LookAtPlayerGoal(this, Player.class, 3.0f, 1.0f));
		goalSelector.addGoal(102, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(103, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this) {
			@Override
			public boolean canUse() {
				return getLastHurtByMob() != null && canTarget(getLastHurtByMob()) && super.canUse();
			}

			@Override
			protected void alertOther(Mob other, LivingEntity attacker) {
				if (other instanceof FactionNpc npc && npc.isInFactionOf(FactionNpc.this) && npc.canTarget(attacker)) {
					super.alertOther(other, attacker);
				}
			}
		}.setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (entity, _) -> canTarget(entity)));
	}

	private boolean isType(String type) {
		return npcData.npcType().getPath().equals(type);
	}

	private boolean isLeader() {
		return isType("leader") || isType("elite_leader");
	}

	private boolean isCivilian() {
		return npcData.npcType().getPath().endsWith("civilian");
	}

	/** Whether it goes back to its place as soon as it has nobody to attack, and leaves those alone that are too far away from there. */
	public boolean guardsFromAfar() {
		return switch (npcData.npcType().getPath()) {
			case "archer", "elite_archer", "mounted_archer", "priest", "spell_caster", "spell_caster_1", "spell_caster_2", "spell_caster_3", "spell_caster_4" -> true;
			default -> false;
		};
	}

	private boolean isInFactionOf(FactionNpc other) {
		return getFactionKey() != null && getFactionKey() == other.getFactionKey();
	}

	private boolean canTarget(LivingEntity entity) {
		return isHostileTowards(entity) && (!guardsFromAfar() || !getHome().exists() || entity.position().closerThan(Vec3.atBottomCenterOf(getHome().getPosition()), GUARD_RANGE));
	}

	@Override
	public boolean isHostileTowards(Entity entity) {
		if (level().isClientSide()) {
			Identifier id = getFullNpcId();
			return id != null && !id.getPath().isEmpty() && entity instanceof Player && AWResources.npc(id) instanceof FactionNpcData known && !isPeaceful(known) && FactionSync.isHostileToMe(known.faction().identifier());
		}
		Faction faction = npcData.faction() == null ? null : AWResources.faction(npcData.faction().identifier());
		if (faction == null || isPeaceful()) {
			return false;
		}
		return switch (entity) {
			case Player player -> isHostileTowards(player.getUUID(), faction);
			case PlayerOwnedNpc npc -> npc.getRole() != NpcRole.TRADER && isHostileTowards(npc.getOwnerId() == null ? null : npc.getOwnerId().id(), faction);
			case FactionNpc npc -> npc.getFactionKey() != null && !npc.isInFactionOf(this) && faction.hostileTowards().contains(npc.getFactionKey().identifier());
			default -> faction.targets().contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
		};
	}

	private boolean isHostileTowards(@Nullable UUID player, Faction faction) {
		if (player != null && revenge.containsKey(player)) {
			return true;
		}
		int reputation = player != null && level() instanceof ServerLevel level ? FactionReputation.getWithTeam(level.getServer(), player, faction) : faction.defaultReputation();
		return reputation < 0;
	}

	/** What the kind of npc has, not what all entities of this type have. */
	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		if (AWConfig.factionNpcsDropAllEquipment) {
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				setDropChance(slot, 1);
			}
		}
		super.dropCustomDeathLoot(level, source, killedByPlayer);
	}

	/** What drops can get so much damage that it is broken, and since 26.4 those are not dropped. */
	@Override
	public @Nullable ItemEntity spawnAtLocation(ServerLevel level, ItemStack stack, Vec3 offset) {
		if (AWConfig.factionNpcsDropAllEquipment && stack.isBroken()) {
			stack.setDamageValue(stack.getMaxDamage() - 1);
		}
		return super.spawnAtLocation(level, stack, offset);
	}

	@Override
	protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		dropFromLootTable(level, source, killedByPlayer, ResourceKey.create(Registries.LOOT_TABLE, npcData.lootTable()));
	}

	/** Civilians, traders and bards never fight. */
	public boolean isPeaceful() {
		return isPeaceful(npcData);
	}

	private static boolean isPeaceful(FactionNpcData data) {
		String type = data.npcType().getPath();
		return type.endsWith("civilian") || type.equals("trader") || type.equals("bard");
	}

	/** At night, and from when it gets wet until it stops raining. Those that fight always stay outside. */
	public boolean shouldBeAtHome() {
		if (!isPeaceful() && !isType("priest") || getTarget() != null || !getHome().exists()) {
			return false;
		}
		if (!level().isRaining()) {
			waitsForRain = false;
		} else if (level().isRainingAt(blockPosition())) {
			waitsForRain = true;
		}
		return waitsForRain || level().isDarkOutside();
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public void aiStep() {
		// Before it looks for somebody to attack, who can't be far away from there.
		if (!level().isClientSide() && !getHome().exists() && npcData != FactionNpcData.INVALID_DEFAULT) {
			getHome().set(blockPosition());
		}
		super.aiStep();
		if (!(level() instanceof ServerLevel level) || !isAlive()) {
			return;
		}
		if (tickCount % REVENGE_CHECK_TIME == 0 && revenge.values().removeIf(time -> level.getGameTime() > time)) {
			setTarget(null);
			setLastHurtByMob(null);
		}
		if (npcData.additional().burnsInSun()) {
			burnInSun(level);
		}
	}

	/** The same as what undead monsters do. That can't be used, because it is for whole types of entities. */
	private void burnInSun(ServerLevel level) {
		float brightness = getLightLevelDependentMagicValue();
		if (!level.isBrightOutside() || brightness <= 0.5f || getRandom().nextFloat() * 30 >= (brightness - 0.4f) * 2 || isInWaterOrRain() || !level.canSeeSky(BlockPos.containing(getX(), getEyeY(), getZ()))) {
			return;
		}
		ItemStack helmet = getItemBySlot(EquipmentSlot.HEAD);
		if (helmet.isEmpty()) {
			igniteForSeconds(8);
		} else if (helmet.isDamageableItem()) {
			helmet.hurtAndBreak(getRandom().nextInt(2), this, EquipmentSlot.HEAD);
		}
	}

	private boolean isUndead() {
		return npcData.additional().undead();
	}

	@Override
	public boolean isInvertedHealAndHarm() {
		return isUndead() || super.isInvertedHealAndHarm();
	}

	@Override
	public boolean canBreatheUnderwater() {
		return isUndead() || super.canBreatheUnderwater();
	}

	@Override
	public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
		if (effect.is(MobEffects.POISON) && isImmuneToPoison() || effect.is(MobEffects.REGENERATION) && isUndead()) {
			return false;
		}
		return super.addEffect(effect, source);
	}

	private boolean isImmuneToPoison() {
		return isUndead() || isType("priest") || getFactionKey() != null && POISON_IMMUNE.contains(getFactionKey().identifier());
	}

	/** Nobody hurts those of the own faction. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		Entity attacker = source.getEntity();
		if (attacker instanceof FactionNpc npc && npc != this && npc.isInFactionOf(this)) {
			return false;
		}
		if (isUndead() && source.getDirectEntity() == attacker && source.getWeaponItem() != null) {
			damage += SMITE_DAMAGE * EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().getOrThrow(Enchantments.SMITE), source.getWeaponItem());
		}
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			takeRevenge(ownerOf(attacker), HIT_REVENGE_TIME);
		}
		return hurt;
	}

	private void takeRevenge(@Nullable UUID player, int time) {
		if (player != null) {
			revenge.merge(player, level().getGameTime() + time, Math::max);
		}
	}

	/** The player, or the owner of the npc. */
	private static @Nullable UUID ownerOf(@Nullable Entity entity) {
		return switch (entity) {
			case Player p -> p.getUUID();
			case PlayerOwnedNpc npc when npc.getOwnerId() != null -> npc.getOwnerId().id();
			case null, default -> null;
		};
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		SoundEvent sound = getSounds().attack();
		if (sound != null && getRandom().nextFloat() < ATTACK_SOUND_CHANCE) {
			playSound(sound, 1, 1.2f / (getRandom().nextFloat() * 0.2f + 0.9f));
		}
		return super.doHurtTarget(level, target);
	}

	@Override
	public NpcSounds getSounds() {
		return NpcSounds.get(Identifier.tryParse(entityData.get(SOUND_SET)));
	}

	/** Like a witch does. */
	public void throwPotion(LivingEntity target) {
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		double x = target.getX() + target.getDeltaMovement().x - getX();
		double y = target.getEyeY() - 1.1 - getY();
		double z = target.getZ() + target.getDeltaMovement().z - getZ();
		double distance = Math.sqrt(x * x + z * z);
		Holder<Potion> potion = Potions.HARMING;
		if (distance >= 8 && !target.hasEffect(MobEffects.SLOWNESS)) {
			potion = Potions.SLOWNESS;
		} else if (target.getHealth() >= 8 && !target.hasEffect(MobEffects.POISON)) {
			potion = Potions.POISON;
		} else if (distance <= 3 && !target.hasEffect(MobEffects.WEAKNESS) && getRandom().nextFloat() < 0.25f) {
			potion = Potions.WEAKNESS;
		}
		ItemStack stack = PotionContents.createItemStack(Items.SPLASH_POTION, potion);
		Projectile.spawnProjectileUsingShoot(new NpcSplashPotion(level, this, stack), level, stack, x, y + distance * 0.2, z, 0.75f, 8);
		playSound(SoundEvents.WITCH_THROW, 1, 0.8f + getRandom().nextFloat() * 0.4f);
	}

	/** The height is an attribute, that also changes how wide it is. */
	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return super.getDefaultDimensions(pose).scale(entityData.get(THINNESS), 1);
	}

	public float getThinness() {
		return entityData.get(THINNESS);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (THINNESS.equals(data)) {
			refreshDimensions();
		}
	}

	public FactionShop getShop() {
		return shop;
	}

	public void setShop(FactionShop shop) {
		this.shop = shop;
	}

	public boolean isTrader() {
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
		UUID player = ownerOf(entity);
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
			UUID killer = ownerOf(source.getEntity());
			if (killer != null) {
				level().getEntitiesOfClass(FactionNpc.class, getBoundingBox().inflate(REVENGE_RANGE), npc -> npc.isInFactionOf(this)).forEach(npc -> npc.takeRevenge(killer, DEATH_REVENGE_TIME));
			}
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
		values.putBoolean("has_size", true);
		if (!revenge.isEmpty()) {
			values.store("revenge", REVENGE_CODEC, revenge);
		}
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

		revenge.clear();
		revenge.putAll(values.read("revenge", REVENGE_CODEC).orElse(Map.of()));

		applyData();
		if (!spawnCompleted) {
			spawnCompleted = true;
			setupNpcFromData();
		} else if (!values.getBooleanOr("has_size", false)) {
			// Its world is from before 0.1.3, where many had the wrong health and speed.
			chooseSize();
			setHealth(getMaxHealth());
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

	/** What is the same for all npcs of its kind, and can change with the datapack. */
	private void applyData() {
		npcData.defaultAttributes().forEach((id, value) -> BuiltInRegistries.ATTRIBUTE.get(id).map(this::getAttribute).ifPresent(attribute -> attribute.setBaseValue(value)));
		xpReward = npcData.experienceDropped();
		getNavigation().setCanOpenDoors(npcData.canOpenDoors());
		getNavigation().setCanFloat(npcData.canSwim());
		entityData.set(SOUND_SET, npcData.additional().soundSet().toString());
		entityData.set(THINNESS, npcData.size().thinness());
		super.updateBaseAttributes();
	}

	@Override
	protected void updateBaseAttributes() {
		applyData();
	}

	private void chooseSize() {
		getAttribute(Attributes.SCALE).setBaseValue(npcData.size().randomScale(getRandom()));
	}

	public void setupNpcFromData() {
		chooseSize();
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
				mob.setPersistenceRequired();
				// Some of them are born young, and those can't be ridden.
				mob.setBaby(false);
			}
			if (entity instanceof AbstractHorse horse) {
				horse.setTamed(true);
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

	@Override
	protected Component getTypeName() {
		Identifier id = getFullNpcId();
		return id == null || id.getPath().isEmpty() ? super.getTypeName() : Component.translatable("npc.ancientwarfare." + id.getPath().replace('/', '.'));
	}

	public @Nullable Identifier getFullNpcId() {
		return Identifier.parse(entityData.get(NPC_DATA));
	}

	@Override
	public @Nullable ResourceKey<Faction> getFactionKey() {
		return npcData.faction();
	}
}
