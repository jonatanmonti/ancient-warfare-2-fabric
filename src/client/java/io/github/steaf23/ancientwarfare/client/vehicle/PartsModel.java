package io.github.steaf23.ancientwarfare.client.vehicle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** A model that is read from a file in the folder vehicle_models. */
public class PartsModel<S> extends Model<S> {
	private final Map<String, ModelPart> parts = new HashMap<>();

	public PartsModel(ResourceManager resources, String name) {
		this(read(resources, name));
	}

	private PartsModel(JsonObject json) {
		super(bake(json), RenderTypes::entityCutout);
		collect(root(), json.getAsJsonObject("parts"));
	}

	private void collect(ModelPart parent, JsonObject children) {
		for (Map.Entry<String, JsonElement> child : children.entrySet()) {
			ModelPart part = parent.getChild(child.getKey());
			parts.put(child.getKey(), part);
			JsonObject json = child.getValue().getAsJsonObject();
			if (json.has("children")) {
				collect(part, json.getAsJsonObject("children"));
			}
		}
	}

	private static JsonObject read(ResourceManager resources, String name) {
		try (Reader reader = resources.openAsReader(AncientWarfare.id("vehicle_models/" + name + ".json"))) {
			return GsonHelper.parse(reader);
		} catch (IOException e) {
			throw new IllegalStateException("Could not read the model of " + name, e);
		}
	}

	private static ModelPart bake(JsonObject json) {
		MeshDefinition mesh = new MeshDefinition();
		addChildren(mesh.getRoot(), json.getAsJsonObject("parts"));
		JsonArray size = json.getAsJsonArray("texture_size");
		return LayerDefinition.create(mesh, size.get(0).getAsInt(), size.get(1).getAsInt()).bakeRoot();
	}

	private static void addChildren(PartDefinition parent, JsonObject children) {
		for (Map.Entry<String, JsonElement> child : children.entrySet()) {
			JsonObject json = child.getValue().getAsJsonObject();
			CubeListBuilder cubes = CubeListBuilder.create();
			for (JsonElement element : json.getAsJsonArray("boxes")) {
				float[] box = floats(element.getAsJsonArray(), 8);
				cubes.texOffs((int) box[0], (int) box[1]).addBox(box[2], box[3], box[4], box[5], box[6], box[7]);
			}
			float[] pos = floats(json.getAsJsonArray("pos"), 3);
			float[] rotation = floats(json.getAsJsonArray("rot"), 3);
			PartDefinition part = parent.addOrReplaceChild(child.getKey(), cubes, PartPose.offsetAndRotation(pos[0], pos[1], pos[2], rotation[0], rotation[1], rotation[2]));
			if (json.has("children")) {
				addChildren(part, json.getAsJsonObject("children"));
			}
		}
	}

	private static float[] floats(JsonArray array, int size) {
		float[] numbers = new float[size];
		for (int i = 0; array != null && i < size; i++) {
			numbers[i] = array.get(i).getAsFloat();
		}
		return numbers;
	}

	/** Turns a part up or down, by degrees. Does nothing when this model doesn't have it. */
	protected void pitch(String name, float degrees) {
		ModelPart part = parts.get(name);
		if (part != null) {
			part.xRot = degrees * Mth.DEG_TO_RAD;
		}
	}

	protected void yaw(String name, float degrees) {
		ModelPart part = parts.get(name);
		if (part != null) {
			part.yRot = degrees * Mth.DEG_TO_RAD;
		}
	}
}
