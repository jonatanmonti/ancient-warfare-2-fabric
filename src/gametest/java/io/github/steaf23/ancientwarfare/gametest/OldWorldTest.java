package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** A world of the older version of the game with all blocks, all items and npcs, that the newer one opens. Set AW_KEEP_WORLD in the old one and AW_OLD_WORLD in the new one. */
final class OldWorldTest {
	private static final String FILE = "ancientwarfare_test.txt";
	private static final int ROW = 16;
	private static List<String> lines = List.of();

	private OldWorldTest() {
	}

	private static List<Block> blocks() {
		return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("ancientwarfare"))
				.sorted(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString())).toList();
	}

	private static BlockPos blockAt(BlockPos ground, int i) {
		return ground.offset(-30 + i % ROW * 3, 30, -20 + i / ROW * 3);
	}

	private static BlockPos chestAt(BlockPos ground, int i) {
		return ground.offset(-30 + i % ROW * 2, 40, -20 + i / ROW * 2);
	}

	static void fill(MinecraftServer server, BlockPos ground) {
		ServerLevel level = server.overworld();
		List<Block> blocks = blocks();
		for (int i = 0; i < blocks.size(); i++) {
			BlockPos pos = blockAt(ground, i);
			for (BlockPos below : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, -1, 1))) {
				level.setBlock(below, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			level.setBlock(pos, blocks.get(i).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		List<ItemStack> items = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("ancientwarfare")).map(ItemStack::new).toList();
		for (int i = 0; i < items.size(); i++) {
			BlockPos pos = chestAt(ground, i / 27);
			if (i % 27 == 0) {
				level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
			}
			((Container) level.getBlockEntity(pos)).setItem(i % 27, items.get(i).copy());
		}
		for (String name : List.of("empire/soldier", "elf/archer", "vampire/trader", "orc/leader")) {
			var data = AWResources.npc(AncientWarfare.id(name));
			check(data != null, "There is no " + name);
			SmokeTest.useOn(player(server), FactionNpc.itemFromNpcData(level.registryAccess(), data), ground.offset(8 + name.length() % 5, 0, -8));
		}
		NpcTest.all(level).forEach(npc -> npc.setPersistenceRequired());
	}

	/** What is there, one thing for each line. */
	private static List<String> look(MinecraftServer server, BlockPos ground) {
		ServerLevel level = server.overworld();
		List<String> found = new ArrayList<>();
		for (int i = 0; i < blocks().size(); i++) {
			BlockPos pos = blockAt(ground, i);
			found.add("block " + i + " " + level.getBlockState(pos) + " " + (level.getBlockEntity(pos) == null ? "" : level.getBlockEntity(pos).getClass().getSimpleName()));
		}
		for (int i = 0; level.getBlockEntity(chestAt(ground, i)) instanceof Container chest; i++) {
			for (int slot = 0; slot < chest.getContainerSize(); slot++) {
				ItemStack stack = chest.getItem(slot);
				found.add("item " + i + " " + slot + " " + stack + " " + stack.getHoverName().getString() + " " + stack.getMaxStackSize() + " " + stack.getMaxDamage());
			}
		}
		level.getEntitiesOfClass(FactionNpc.class, new AABB(ground).inflate(60)).stream()
				.map(npc -> "npc " + npc.getUUID() + " " + npc.getFullNpcId() + " " + npc.getHealth() + " " + npc.getMaxHealth() + " " + npc.getMainHandItem()).sorted().forEach(found::add);
		return found;
	}

	static void describe(MinecraftServer server, BlockPos ground, UUID worker, UUID catapult, String state) {
		lines = new ArrayList<>(List.of(ground.getX() + " " + ground.getY() + " " + ground.getZ(), worker.toString(), catapult.toString(), state));
		lines.addAll(look(server, ground));
	}

	static void keep(TestWorldSave save, Path to) {
		copy(save.getSaveDirectory(), to);
		try {
			Files.write(to.resolve(FILE), lines);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Clicks.log("old world: kept " + lines.size() + " things");
	}

	static void open(ClientGameTestContext context, Path old) {
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			save = game.getWorldSave();
		}
		copy(old, save.getSaveDirectory());
		List<String> before;
		try {
			before = Files.readAllLines(old.resolve(FILE));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		String[] xyz = before.getFirst().split(" ");
		BlockPos ground = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
		ReopenTest test = ReopenTest.of(ground, UUID.fromString(before.get(1)), UUID.fromString(before.get(2)));
		try (TestSingleplayerContext game = save.open()) {
			Clicks.log("old world: was " + before.get(3));
			Clicks.log("old world: is  " + game.getServer().computeOnServer(test::describe));
			List<String> now = game.getServer().computeOnServer(server -> look(server, ground));
			List<String> gone = new ArrayList<>(before.subList(4, before.size()));
			now.forEach(gone::remove);
			List<String> added = new ArrayList<>(now);
			before.forEach(added::remove);
			gone.forEach(line -> Clicks.log("old world: GONE " + line));
			added.forEach(line -> Clicks.log("old world: NEW  " + line));
			test.goOn(context, game);
			context.takeScreenshot("old_world");
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("old world: " + now.size() + " things, " + gone.size() + " different");
			check(gone.isEmpty() && added.isEmpty(), gone.size() + " things changed");
		}
	}

	private static void copy(Path from, Path to) {
		try {
			if (Files.exists(to)) {
				try (Stream<Path> files = Files.walk(to)) {
					for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
						Files.delete(file);
					}
				}
			}
			try (Stream<Path> files = Files.walk(from)) {
				for (Path file : files.toList()) {
					if (!file.endsWith("session.lock")) {
						Files.copy(file, to.resolve(from.relativize(file).toString()));
					}
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
