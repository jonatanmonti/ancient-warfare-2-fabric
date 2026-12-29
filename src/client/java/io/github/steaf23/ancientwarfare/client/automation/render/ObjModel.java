package io.github.steaf23.ancientwarfare.client.automation.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * A model from an .obj file, of which every group can move on its own. Only has faces with four corners.
 */
public class ObjModel {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<String, ObjModel> CACHE = new HashMap<>();

	private final Map<String, List<Quad>> groups;
	private final Map<String, Part> parts = new HashMap<>();

	private record Vertex(float x, float y, float z, float u, float v) {
	}

	private record Quad(Vertex[] corners, Vector3f normal) {
	}

	/** A few of the groups, which move together. */
	public record Part(List<Quad> quads) {

		public void render(PoseStack.Pose pose, VertexConsumer buffer, int color, int light, int overlay) {
			for (Quad quad : quads) {
				for (Vertex corner : quad.corners) {
					buffer.addVertex(pose, corner.x, corner.y, corner.z)
							.setColor(color)
							.setUv(corner.u, corner.v)
							.setOverlay(overlay)
							.setLight(light)
							.setNormal(pose, quad.normal.x, quad.normal.y, quad.normal.z);
				}
			}
		}
	}

	private ObjModel(Map<String, List<Quad>> groups) {
		this.groups = groups;
	}

	public static ObjModel get(String name) {
		return CACHE.computeIfAbsent(name, ObjModel::load);
	}

	/** @param prefixes the groups that belong to it, together with the groups inside of them. Those after a "!" don't. */
	public Part part(String... prefixes) {
		return parts.computeIfAbsent(String.join(" ", prefixes), _ -> {
			List<Quad> quads = new ArrayList<>();
			Predicate<String> included = group -> {
				boolean result = prefixes[0].startsWith("!");
				for (String prefix : prefixes) {
					boolean exclude = prefix.startsWith("!");
					if ((group + ".").startsWith((exclude ? prefix.substring(1) : prefix) + ".")) {
						result = !exclude;
					}
				}
				return result;
			};
			groups.forEach((group, content) -> {
				if (included.test(group)) {
					quads.addAll(content);
				}
			});
			if (quads.isEmpty()) {
				LOGGER.warn("No such part in the model: {}", String.join(" ", prefixes));
			}
			return new Part(quads);
		});
	}

	private static ObjModel load(String name) {
		Map<String, List<Quad>> groups = new LinkedHashMap<>();
		List<Vector3f> positions = new ArrayList<>();
		List<float[]> textures = new ArrayList<>();
		Identifier id = AncientWarfare.id("obj/" + name + ".obj");
		try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(id)) {
			List<Quad> group = new ArrayList<>();
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				String[] words = line.trim().split("\\s+");
				switch (words[0]) {
					case "v" -> positions.add(new Vector3f(Float.parseFloat(words[1]), Float.parseFloat(words[2]), Float.parseFloat(words[3])));
					case "vt" -> textures.add(new float[]{Float.parseFloat(words[1]), 1 - Float.parseFloat(words[2])});
					case "g" -> group = groups.computeIfAbsent(words[1], _ -> new ArrayList<>());
					case "f" -> group.add(readQuad(words, positions, textures));
					default -> {
					}
				}
			}
		} catch (IOException | RuntimeException e) {
			LOGGER.error("Can't read the model {}", id, e);
		}
		return new ObjModel(groups);
	}

	private static Quad readQuad(String[] words, List<Vector3f> positions, List<float[]> textures) {
		Vertex[] corners = new Vertex[4];
		Vector3f[] points = new Vector3f[4];
		for (int i = 0; i < 4; i++) {
			String[] indices = words[i + 1].split("/");
			points[i] = positions.get(Integer.parseInt(indices[0]) - 1);
			float[] texture = textures.get(Integer.parseInt(indices[1]) - 1);
			corners[i] = new Vertex(points[i].x, points[i].y, points[i].z, texture[0], texture[1]);
		}
		Vector3f normal = new Vector3f(points[2]).sub(points[0]).cross(new Vector3f(points[3]).sub(points[1])).normalize();
		return new Quad(corners, normal);
	}
}
