package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.structure.block.CoinStackBlock;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Small things of single items, all of them with the real keys in survival mode. */
class DetailTest {
	private static final int TESTS = 7;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private int count;

	DetailTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (!SmokeTest.shouldRun("details")) {
			return;
		}
		step("coins", this::testCoins);
		step("coins with a full inventory", this::testFullInventory);
		step("breaking coins", this::testBreakCoins);
		step("food bundle", this::testFood);
		step("name of an npc", this::testNpcName);
		step("enchantments", this::testEnchantments);
		step("dispenser", this::testDispenser);
		game.getServer().runCommand("gamemode creative @a");
		Clicks.log("details: " + count + " of " + TESTS + " tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == TESTS, "Details: " + String.join("\n", problems));
	}

	/** The original had nothing for dispensers, the npc comes out as an item. It may neither get lost nor appear without an owner. */
	private void testDispenser() {
		BlockPos pos = ground.offset(0, 1, 3);
		List<ItemStack> eggs = game.getServer().computeOnServer(server -> List.of(
				io.github.steaf23.ancientwarfare.npc.item.NpcSpawnerItem.forRole(io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole.COMBAT),
				io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc.itemFromNpcData(server.registryAccess(),
						io.github.steaf23.ancientwarfare.core.registry.AWResources.npc(io.github.steaf23.ancientwarfare.core.AncientWarfare.id("empire/soldier")))));
		for (ItemStack egg : eggs) {
			onServer(player -> {
				ServerLevel level = player.level();
				level.setBlockAndUpdate(pos, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.NORTH));
				((net.minecraft.world.Container) level.getBlockEntity(pos)).setItem(0, egg.copy());
				level.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			});
			context.waitTicks(15);
			String result = game.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				int inside = ((net.minecraft.world.Container) level.getBlockEntity(pos)).countItem(egg.getItem());
				int outside = level.getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(10)).stream().filter(item -> ItemStack.isSameItemSameComponents(item.getItem(), egg)).mapToInt(item -> item.getItem().getCount()).sum()
						+ player(server).getInventory().countItem(egg.getItem());
				int npcs = NpcTest.all(level).size() + level.getEntitiesOfClass(io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc.class, new AABB(ground).inflate(10)).size();
				level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				return inside + " inside, " + outside + " outside, " + npcs + " npcs";
			});
			Clicks.log("details: dispenser with " + egg + ": " + result);
			check(result.equals("0 inside, 1 outside, 0 npcs"), "The dispenser with " + egg + " has " + result);
			onServer(player -> {
				player.getInventory().clearContent();
				player.level().getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(10)).forEach(ItemEntity::discard);
			});
		}
	}

	/** With the command, that asks the same as an anvil. */
	private void testEnchantments() {
		int weapons = 0;
		int tools = 0;
		for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
			if (!id.getNamespace().equals("ancientwarfare") || !new ItemStack(item).isDamageableItem()) {
				continue;
			}
			boolean reaches = io.github.steaf23.ancientwarfare.core.registry.AWItems.WEAPONS.contains(item) && !List.of("sickle", "pitchfork", "scythe", "death_scythe").contains(id.getPath());
			check(enchant(item, "unbreaking"), id + " can't be unbreaking");
			check(enchant(item, "mending"), id + " can't have mending");
			for (String enchantment : List.of("sharpness", "looting", "fire_aspect", "sweeping_edge", "knockback")) {
				boolean expected = reaches && !(id.getPath().equals("giant_club") && enchantment.equals("knockback"));
				check(enchant(item, enchantment) == expected, id + (expected ? " can't have " : " can have ") + enchantment);
			}
			check(!enchant(item, "efficiency"), id + " can have efficiency");
			if (reaches) {
				weapons++;
			} else {
				tools++;
			}
		}
		Clicks.log("details: enchanted " + weapons + " weapons and " + tools + " other things");
		check(weapons == 24 && tools == 36, "There are " + weapons + " weapons and " + tools + " other things");
	}

	private boolean enchant(net.minecraft.world.item.Item item, String enchantment) {
		return game.getServer().computeOnServer(server -> {
			player(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(item));
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "enchant @a minecraft:" + enchantment);
			return player(server).getMainHandItem().isEnchanted();
		});
	}

	private void step(String name, Runnable test) {
		onServer(player -> {
			player.setGameMode(GameType.SURVIVAL);
			player.getInventory().clearContent();
			player.level().getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(20)).forEach(ItemEntity::discard);
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-3, 1, -3), ground.offset(3, 4, 5))) {
				player.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
			player.getInventory().setSelectedSlot(0);
		});
		game.getServer().runCommand("tp @a %d %d %d 0 50".formatted(ground.getX(), ground.getY() + 1, ground.getZ() - 1));
		context.waitTicks(10);
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("details: " + name + " ok");
		} catch (Throwable e) {
			context.takeScreenshot("details_failed_" + name.replace(' ', '_'));
			problems.add(name + ": " + e.getMessage());
			Clicks.log("details: " + name + " FAILED: " + e);
		}
		count++;
	}

	private void onServer(Consumer<ServerPlayer> action) {
		game.getServer().runOnServer(server -> action.accept(player(server)));
	}

	private void use() {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(6);
	}

	private static ItemStack coins(CoinMetal metal, int amount) {
		ItemStack stack = new ItemStack(AWItems.COINS, amount);
		stack.set(AWComponents.COIN_METAL, metal);
		return stack;
	}

	private int coins() {
		return game.getServer().computeOnServer(server -> player(server).getInventory().countItem(AWItems.COINS));
	}

	private int dropped() {
		return game.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(10)).stream()
				.filter(item -> item.getItem().is(AWItems.COINS)).mapToInt(item -> item.getItem().getCount()).sum());
	}

	/** Where the coins are, there is only one stack. */
	private BlockPos stack() {
		return game.getServer().computeOnServer(server -> {
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-3, 1, -3), ground.offset(3, 4, 5))) {
				if (server.overworld().getBlockState(pos).is(AWBlocks.COIN_STACK)) {
					return pos.immutable();
				}
			}
			return null;
		});
	}

	private int size(BlockPos pos) {
		return game.getServer().computeOnServer(server -> server.overworld().getBlockState(pos).getOptionalValue(CoinStackBlock.STACK_SIZE).map(CoinStackBlock.StackSize::amount).orElse(0));
	}

	private void testCoins() {
		for (CoinMetal metal : CoinMetal.ALL) {
			onServer(player -> {
				player.getInventory().clearContent();
				player.setItemInHand(InteractionHand.MAIN_HAND, coins(metal, 20));
			});
			context.waitTicks(3);
			use();
			BlockPos pos = stack();
			check(pos != null && size(pos) == 8 && coins() == 12, metal + ": there are " + coins() + " left after the first 8");
			use();
			check(size(pos) == 16 && coins() == 4, metal + ": there are " + size(pos) + " and " + coins() + " left after the next 8");
			use();
			check(size(pos) + coins() == 20, metal + ": with only 4 coins there are " + size(pos) + " and " + coins());
			onServer(player -> player.getInventory().clearContent());
			context.waitTicks(3);
			use();
			check(size(pos) == 8 && coins() == 8, metal + ": taking 8 leaves " + size(pos) + " and gives " + coins());
			onServer(player -> {
				check(player.getInventory().getItem(0).get(AWComponents.COIN_METAL) == metal, "Other coins came out: " + player.getInventory().getItem(0));
				player.getInventory().clearContent();
			});
			context.waitTicks(3);
			use();
			check(stack() == null && coins() == 8, metal + ": the last coins did not come out");
		}
	}

	private void testFullInventory() {
		BlockPos pos = ground.offset(0, 1, 0);
		onServer(player -> {
			player.level().setBlockAndUpdate(pos, AWBlocks.COIN_STACK.defaultBlockState().setValue(CoinStackBlock.STACK_SIZE, CoinStackBlock.StackSize.SIZE_64));
			for (int i = 0; i < 36; i++) {
				player.getInventory().setItem(i, new ItemStack(Items.STICK, 64));
			}
			player.setShiftKeyDown(false);
		});
		context.waitTicks(3);
		use();
		check(size(pos) == 56 && coins() + dropped() == 8, "There are " + size(pos) + " left, " + coins() + " in the inventory and " + dropped() + " on the ground");
	}

	private void testBreakCoins() {
		BlockPos pos = ground.offset(0, 1, 0);
		for (CoinStackBlock.StackSize size : CoinStackBlock.StackSize.values()) {
			onServer(player -> {
				ServerLevel level = player.level();
				player.getInventory().clearContent();
				level.getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(20)).forEach(ItemEntity::discard);
				level.setBlockAndUpdate(pos, AWBlocks.COIN_STACK.defaultBlockState().setValue(CoinStackBlock.STACK_SIZE, size));
				check(player.gameMode.destroyBlock(pos), "The coins did not break");
				int found = level.getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(10)).stream().mapToInt(item -> item.getItem().getCount()).sum();
				check(found == size.amount(), "Breaking " + size.amount() + " coins gives " + found);
			});
		}
	}

	private void testFood() {
		onServer(player -> {
			player.getFoodData().setFoodLevel(2);
			player.getFoodData().setSaturation(0);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.FOOD_BUNDLE, 2));
		});
		context.waitTicks(3);
		context.getInput().holdKeyFor(options -> options.keyUse, 40);
		context.waitTicks(3);
		onServer(player -> check(player.getFoodData().getFoodLevel() == 17 && player.getInventory().countItem(AWItems.FOOD_BUNDLE) == 1,
				"The food is " + player.getFoodData().getFoodLevel() + " and there are " + player.getInventory().countItem(AWItems.FOOD_BUNDLE) + " left"));
	}

	private void testNpcName() {
		onServer(player -> {
			PlayerOwnedNpc npc = NpcTest.hire(player, NpcRole.WORKER, ground.offset(2, 0, 2));
			npc.setNpcName("Pippin");
			player.getInventory().clearContent();
			ItemStack stack = npc.item();
			check(stack.getHoverName().getString().contains("Pippin"), "The item of Pippin is called " + stack.getHoverName().getString());
			npc.discard();
		});
	}
}
