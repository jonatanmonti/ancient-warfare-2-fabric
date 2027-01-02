package io.github.steaf23.ancientwarfare.structure.scanner;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Map;
import java.util.Queue;
import java.util.TreeMap;
import java.util.UUID;

/** Knows where the scanners are that were loaded since the world was opened, by the name of their structure. */
public final class ScannerTracker {
	private static final Map<String, GlobalPos> SCANNERS = new TreeMap<>();
	/** One in every tick, they can be big. */
	private static final Queue<Export> EXPORTS = new ArrayDeque<>();

	private record Export(UUID player, String name, GlobalPos pos, boolean reload, int number, int total) {
	}

	private ScannerTracker() {
	}

	public static void initialize() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof ScannerBlockEntity scanner) {
				track(level, scanner);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Export export = EXPORTS.poll();
			ServerPlayer player = export == null ? null : server.getPlayerList().getPlayer(export.player);
			ServerLevel level = player == null ? null : server.getLevel(export.pos.dimension());
			if (level != null && level.getBlockEntity(export.pos.pos()) instanceof ScannerBlockEntity scanner && scanner.export(player, export.reload)) {
				player.sendOverlayMessage(Component.translatable("command.ancientwarfare.structure.exporting", export.number, export.total));
			} else if (player != null) {
				player.sendSystemMessage(Component.translatable("command.ancientwarfare.structure.not_exported", export.name));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(_ -> {
			SCANNERS.clear();
			EXPORTS.clear();
		});
	}

	static void track(ServerLevel level, ScannerBlockEntity scanner) {
		GlobalPos pos = GlobalPos.of(level.dimension(), scanner.getBlockPos());
		SCANNERS.values().removeIf(pos::equals);
		String name = scanner.scanner().getOrDefault(AWComponents.SCAN_SETTINGS, ScanSettings.DEFAULT).name();
		if (!name.isBlank()) {
			SCANNERS.putIfAbsent(name, pos);
		}
	}

	static void forget(ServerLevel level, ScannerBlockEntity scanner) {
		SCANNERS.values().removeIf(GlobalPos.of(level.dimension(), scanner.getBlockPos())::equals);
	}

	public static Collection<String> names() {
		return SCANNERS.keySet();
	}

	public static @Nullable GlobalPos find(String name) {
		return SCANNERS.get(name);
	}

	/**
	 * Saves the structures of all scanners in the dimension of the player again.
	 *
	 * @param reload takes where they appear in the world from what was saved before, not from the scanner
	 * @return how many there are
	 */
	public static int exportAll(ServerPlayer player, boolean reload) {
		var here = SCANNERS.entrySet().stream().filter(entry -> entry.getValue().dimension().equals(player.level().dimension())).toList();
		for (int i = 0; i < here.size(); i++) {
			EXPORTS.add(new Export(player.getUUID(), here.get(i).getKey(), here.get(i).getValue(), reload, i + 1, here.size()));
		}
		return here.size();
	}
}
