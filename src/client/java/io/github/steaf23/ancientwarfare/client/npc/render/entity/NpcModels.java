package io.github.steaf23.ancientwarfare.client.npc.render.entity;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.component.ResolvableProfile;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.NpcSkin;
import net.minecraft.client.Minecraft;
import java.util.List;
import java.util.Set;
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
	
	/** Whether the arms of the npc are those of the slim model of players. */
	public static boolean isSlim(FactionNpc npc) {
		NpcModel model = models.get(npc.getFullNpcId());
		return model != null && model.modelType() == NpcModel.ModelType.SLIM;
	}

	/** All kinds of npcs that others can look like. */
	public static Set<Identifier> getTypes() {
		return models.keySet();
	}

	public static List<Identifier> getTextures(Identifier type) {
		NpcModel model = models.get(type);
		return model == null ? List.of() : model.textures();
	}

	/** What the npc looks like after a player chose something else for it. */
	public static Identifier getChosenSkin(BaseNpc npc, NpcSkin skin) {
		if (skin.type() == NpcSkin.Type.PLAYER) {
			return skin.player().isBlank() ? NpcEntityRenderer.FALLBACK
					: Minecraft.getInstance().playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(skin.player())).playerSkin().body().texturePath();
		}
		return skin.texture() != null ? skin.texture() : getSkin(skin.npcType(), npc.getUUID().hashCode());
	}

	public static Identifier getSkinForFactionNpc(FactionNpc npc) {
		return getSkin(npc.getFullNpcId(), npc.skinVariant());
	}

	public static Identifier getSkinForPlayerNpc(PlayerOwnedNpc npc) {
		return getSkin(AncientWarfare.id("player_owned/" + npc.getJobName()), npc.getUUID().hashCode());
	}

	private static Identifier getSkin(@Nullable Identifier id, int variant) {
		NpcModel model = id == null ? null : models.get(id);
		if (model == null) {
			return NpcEntityRenderer.FALLBACK;
		} else {
			int index = Math.floorMod(variant, model.textures().size());
			return model.textures().get(index);
		}
	}
}
