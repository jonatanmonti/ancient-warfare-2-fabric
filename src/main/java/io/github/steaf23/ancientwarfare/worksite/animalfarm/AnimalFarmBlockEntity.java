package io.github.steaf23.ancientwarfare.worksite.animalfarm;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.function.Predicate;

/**
 * Breeds, shears and milks the animals in its area, and slaughters the ones that are too many.
 */
public class AnimalFarmBlockEntity extends BoundedWorksiteBlockEntity {

	private static final int EXTRA_SIZE = 3;
	private static final int SCAN_TIME = 200;
	private static final int PICKUP_TIME = 128;
	private static final int FOOD_PER_PAIR = 2;
	private static final int DEFAULT_LIMIT = 6;
	private static final int MAX_LIMIT = 100;

	private enum Kind {
		PIGS(EntityTypes.PIG), COWS(EntityTypes.COW, EntityTypes.MOOSHROOM), SHEEP(EntityTypes.SHEEP), CHICKENS(EntityTypes.CHICKEN);

		private final List<EntityType<?>> types;

		Kind(EntityType<?>... types) {
			this.types = List.of(types);
		}

		String key() {
			return "max_" + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private record Pair(Animal first, Animal second) {
	}

	private final Section output = sections().get(0);
	private final Section food = sections().get(1);
	private final Section tools = sections().get(2);

	private final int[] limits = {DEFAULT_LIMIT, DEFAULT_LIMIT, DEFAULT_LIMIT, DEFAULT_LIMIT};
	private final Queue<Pair> toBreed = new ArrayDeque<>();
	private final Queue<Animal> toCull = new ArrayDeque<>();
	private final Queue<Sheep> toShear = new ArrayDeque<>();
	private int cowsToMilk = 0;
	private int scanDelay = 0;

	public AnimalFarmBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.ANIMAL_FARM, pos, state, Section.output(),
				new Section("food", Section.OUTPUT_SIZE, EXTRA_SIZE, AnimalFarmBlockEntity::isFood),
				new Section("tools", Section.OUTPUT_SIZE + EXTRA_SIZE, EXTRA_SIZE, stack -> stack.is(Items.BUCKET) || stack.is(Items.SHEARS)));
	}

	private static boolean isFood(ItemStack stack) {
		return stack.is(ItemTags.PIG_FOOD) || stack.is(ItemTags.COW_FOOD) || stack.is(ItemTags.SHEEP_FOOD) || stack.is(ItemTags.CHICKEN_FOOD);
	}

	private static boolean isAnimalDrop(ItemStack stack) {
		return stack.is(Items.LEATHER) || stack.is(Items.FEATHER) || stack.is(ItemTags.EGGS) || stack.is(ItemTags.WOOL) || stack.is(ItemTags.MEAT);
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.FARMING;
	}

	@Override
	public int getMaxWidth() {
		return hasUpgrade(StandardUpgrade.SIZE_LARGE) ? 16 : hasUpgrade(StandardUpgrade.SIZE_MEDIUM) ? 9 : 5;
	}

	@Override
	protected int getMinY() {
		return getBlockPos().getY();
	}

	@Override
	protected int getMaxY() {
		return getBlockPos().getY();
	}

	@Override
	protected void onBoundsChanged() {
		scanDelay = 0;
	}

	@Override
	protected void updateWorksite(ServerLevel level) {
		if (scanDelay-- <= 0) {
			scanDelay = SCAN_TIME;
			scan(level);
		}
		if (level.getGameTime() % PICKUP_TIME == 0) {
			pickUpItems(level, AnimalFarmBlockEntity::isAnimalDrop, output);
		}
	}

	private void scan(ServerLevel level) {
		toBreed.clear();
		toCull.clear();
		toShear.clear();
		cowsToMilk = 0;
		List<Animal> animals = level.getEntitiesOfClass(Animal.class, getBounds().asBox(), animal -> animal.isAlive() && !animal.isBaby());
		for (Kind kind : Kind.values()) {
			List<Animal> group = animals.stream().filter(animal -> kind.types.contains(animal.getType())).toList();
			List<Animal> single = new ArrayList<>(group.stream().filter(animal -> animal.getAge() == 0 && animal.canFallInLove()).toList());
			while (single.size() >= 2) {
				toBreed.add(new Pair(single.removeLast(), single.removeLast()));
			}
			group.stream().filter(animal -> !animal.isInLove()).limit(Math.max(0, group.size() - limits[kind.ordinal()])).forEach(toCull::add);
			if (kind == Kind.COWS) {
				cowsToMilk = group.size();
			}
			group.stream().filter(animal -> animal instanceof Sheep sheep && sheep.readyForShearing()).forEach(sheep -> toShear.add((Sheep) sheep));
		}
	}

	private @Nullable Integer findFoodSlot(Animal animal) {
		int slot = findSlot(food, stack -> animal.isFood(stack) && stack.getCount() >= FOOD_PER_PAIR);
		return slot < 0 ? null : slot;
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		if (!toShear.isEmpty() && has(tools, stack -> stack.is(Items.SHEARS))) {
			return new Action(1, () -> shear(level, toShear.remove()));
		} else if (cowsToMilk > 0 && has(tools, stack -> stack.is(Items.BUCKET))) {
			return new Action(1, () -> milk(level));
		}
		toBreed.removeIf(pair -> findFoodSlot(pair.first) == null);
		if (!toBreed.isEmpty()) {
			return new Action(1, () -> breed(toBreed.remove()));
		} else if (!toCull.isEmpty()) {
			return new Action(1, () -> cull(level, toCull.remove()));
		}
		return null;
	}

	private boolean shear(ServerLevel level, Sheep sheep) {
		if (!sheep.isAlive() || !sheep.readyForShearing()) {
			return false;
		}
		sheep.shear(level, SoundSource.BLOCKS, createTool(level, Items.SHEARS));
		collectFreshDrops(level, sheep);
		return true;
	}

	private boolean milk(ServerLevel level) {
		List<ItemStack> milk = List.of(new ItemStack(Items.MILK_BUCKET));
		if (level.getRandom().nextInt(4) != 0 || !canHold(milk, output)) {
			return false;
		}
		removeItem(findSlot(tools, stack -> stack.is(Items.BUCKET)), 1);
		store(milk, output);
		return true;
	}

	private boolean breed(Pair pair) {
		Integer slot = findFoodSlot(pair.first);
		if (slot == null || !pair.first.isAlive() || !pair.second.isAlive() || !pair.first.canFallInLove() || !pair.second.canFallInLove()) {
			return false;
		}
		pair.first.setInLove(null);
		pair.second.setInLove(null);
		removeItem(slot, FOOD_PER_PAIR);
		return true;
	}

	private boolean cull(ServerLevel level, Animal animal) {
		if (!animal.isAlive() || animal.isInLove() || animal.isBaby()) {
			return false;
		}
		animal.hurtServer(level, level.damageSources().generic(), Float.MAX_VALUE);
		collectFreshDrops(level, animal);
		return true;
	}

	/** Takes what an animal just dropped, before anyone else can. */
	private void collectFreshDrops(ServerLevel level, Animal animal) {
		Predicate<ItemEntity> isFresh = item -> item.isAlive() && item.getAge() == 0;
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, animal.getBoundingBox().inflate(1), isFresh)) {
			ItemStack stack = item.getItem().copy();
			if (getFortune() > 0) {
				stack.grow(level.getRandom().nextInt(getFortune() + 1));
			}
			item.discard();
			store(List.of(stack), output);
		}
	}

	@Override
	public List<Setting> getSettings() {
		List<Setting> settings = new ArrayList<>();
		for (Kind kind : Kind.values()) {
			settings.add(new Setting(kind.key(), limits[kind.ordinal()], false));
		}
		return settings;
	}

	@Override
	public void changeSetting(int index, int change) {
		if (index >= 0 && index < limits.length) {
			limits[index] = Math.clamp(limits[index] + change, 0, MAX_LIMIT);
			scanDelay = 0;
			sync();
		}
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		for (Kind kind : Kind.values()) {
			limits[kind.ordinal()] = input.getIntOr(kind.key(), DEFAULT_LIMIT);
		}
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		for (Kind kind : Kind.values()) {
			output.putInt(kind.key(), limits[kind.ordinal()]);
		}
	}
}
