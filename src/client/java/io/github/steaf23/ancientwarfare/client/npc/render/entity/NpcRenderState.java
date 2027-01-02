package io.github.steaf23.ancientwarfare.client.npc.render.entity;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import java.util.List;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public class NpcRenderState extends HumanoidRenderState {
	public boolean slim;
	public float thinness = 1;
	/** What it is doing, when the player may know that. */
	public List<NpcTask> tasks = List.of();
	public Identifier modelTexture = NpcEntityRenderer.FALLBACK;
}
