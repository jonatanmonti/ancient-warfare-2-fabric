package io.github.steaf23.ancientwarfare.client.structure.editor;

import io.github.steaf23.ancientwarfare.structure.block.statue.StatueInfo;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A creature whose parts stand as the statue says. */
public class StatueModel extends Model<StatueInfo> {
	private static final String HEAD = "Head";
	private static final String HEADWEAR = "Headwear";

	private record Kind(ModelLayerLocation layer, String texture, Map<String, String> parts) {
	}

	private static final Map<String, Kind> KINDS = new LinkedHashMap<>();

	static {
		Map<String, String> biped = new LinkedHashMap<>();
		biped.put(HEAD, "head");
		biped.put(HEADWEAR, "head/hat");
		biped.put("Body", "body");
		biped.put("Right Arm", "right_arm");
		biped.put("Left Arm", "left_arm");
		biped.put("Right Leg", "right_leg");
		biped.put("Left Leg", "left_leg");
		KINDS.put("Zombie", new Kind(ModelLayers.ZOMBIE, "zombie/zombie", biped));
		KINDS.put("Enderman", new Kind(ModelLayers.ENDERMAN, "enderman/enderman", biped));
		KINDS.put("Skeleton", new Kind(ModelLayers.SKELETON, "skeleton/skeleton", biped));
		Map<String, String> vex = new LinkedHashMap<>();
		vex.put(HEAD, "root/head");
		vex.put("Body", "root/body");
		vex.put("Right Arm", "root/body/right_arm");
		vex.put("Left Arm", "root/body/left_arm");
		vex.put("Right Wing", "root/body/right_wing");
		vex.put("Left Wing", "root/body/left_wing");
		KINDS.put("Vex", new Kind(ModelLayers.VEX, "illager/vex", vex));
		KINDS.put("Zombie Villager", new Kind(ModelLayers.ZOMBIE_VILLAGER, "zombie_villager/zombie_villager", biped));
		Map<String, String> guardian = new LinkedHashMap<>();
		guardian.put("Body", "head");
		guardian.put("Eye", "head/eye");
		for (int i = 0; i < 12; i++) {
			guardian.put("Spine " + (i + 1), "head/spike" + i);
		}
		guardian.put("Tail 1", "head/tail0");
		guardian.put("Tail 2", "head/tail0/tail1");
		guardian.put("Tail 3", "head/tail0/tail1/tail2");
		KINDS.put("Elder Guardian", new Kind(ModelLayers.ELDER_GUARDIAN, "guardian/guardian_elder", guardian));
		KINDS.put("Guardian", new Kind(ModelLayers.GUARDIAN, "guardian/guardian", guardian));
	}

	private final Identifier texture;
	private final Map<String, ModelPart> parts = new LinkedHashMap<>();

	private StatueModel(ModelPart root, Kind kind) {
		super(root, RenderTypes::entityCutout);
		texture = Identifier.withDefaultNamespace("textures/entity/" + kind.texture() + ".png");
		kind.parts().forEach((name, path) -> {
			ModelPart part = root;
			for (String step : path.split("/")) {
				// Not every model has all of its parts in another one.
				part = part.hasChild(step) ? part.getChild(step) : part;
			}
			if (part != root) {
				parts.put(name, part);
			}
		});
	}

	public static Map<String, StatueModel> bakeAll(EntityModelSet models) {
		Map<String, StatueModel> result = new LinkedHashMap<>();
		KINDS.forEach((name, kind) -> result.put(name, new StatueModel(models.bakeLayer(kind.layer()), kind)));
		return result;
	}

	/** What can be moved on its own. */
	public static List<String> partNames(String model) {
		return List.copyOf(KINDS.get(model).parts().keySet());
	}

	public Identifier texture() {
		return texture;
	}

	@Override
	public void setupAnim(StatueInfo info) {
		resetPose();
		parts.forEach((name, part) -> {
			StatueInfo.Transform transform = info.part(name);
			StatueInfo.Transform head = StatueInfo.Transform.NONE;
			if (name.equals(HEADWEAR)) {
				// It was on its own once, now it follows the head.
				if (!info.parts().containsKey(HEADWEAR)) {
					return;
				}
				head = info.part(HEAD);
			}
			part.x += (transform.x() - head.x()) * 16;
			part.y += (transform.y() - head.y()) * 16;
			part.z += (transform.z() - head.z()) * 16;
			part.xRot += transform.rotX() - head.rotX();
			part.yRot += transform.rotY() - head.rotY();
			part.zRot += transform.rotZ() - head.rotZ();
		});
	}
}
