package io.github.steaf23.ancientwarfare.client.npc.render.entity;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import net.minecraft.resources.Identifier;

import java.util.Map;

public class NpcModels {

	private static Map<Identifier, NpcModel> models = Map.of();

	private NpcModels() {}

	public static void setModels(Map<Identifier, NpcModel> models) {
		NpcModels.models = models;
	}
	
	public static Identifier getSkinForFactionNpc(FactionNpc npc) {
		return getSkin(npc.getFullNpcId(), npc.skinVariant());
	}

	public static Identifier getSkinForPlayerNpc(PlayerOwnedNpc npc) {
		return getSkin(AncientWarfare.id("player_owned/" + npc.getJobName()), npc.getUUID().hashCode());
	}

	private static Identifier getSkin(Identifier id, int variant) {
		NpcModel model = models.get(id);
		if (model == null) {
			return NpcEntityRenderer.FALLBACK;
		} else {
			int index = Math.floorMod(variant, model.textures().size());
			return model.textures().get(index);
		}
	}
}
