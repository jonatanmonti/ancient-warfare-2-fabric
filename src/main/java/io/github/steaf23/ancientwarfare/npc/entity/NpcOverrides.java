package io.github.steaf23.ancientwarfare.npc.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a player in creative mode changed about one npc. The numbers are negative when it is like the others of its kind.
 */
public record NpcOverrides(int health, int damage, int armor, boolean canMove) {

	public static final NpcOverrides NONE = new NpcOverrides(-1, -1, -1, true);

	public static final Codec<NpcOverrides> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("health", -1).forGetter(NpcOverrides::health),
			Codec.INT.optionalFieldOf("damage", -1).forGetter(NpcOverrides::damage),
			Codec.INT.optionalFieldOf("armor", -1).forGetter(NpcOverrides::armor),
			Codec.BOOL.optionalFieldOf("can_move", true).forGetter(NpcOverrides::canMove)
	).apply(i, NpcOverrides::new));

	public static final StreamCodec<ByteBuf, NpcOverrides> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, NpcOverrides::health,
			ByteBufCodecs.VAR_INT, NpcOverrides::damage,
			ByteBufCodecs.VAR_INT, NpcOverrides::armor,
			ByteBufCodecs.BOOL, NpcOverrides::canMove,
			NpcOverrides::new);
}
