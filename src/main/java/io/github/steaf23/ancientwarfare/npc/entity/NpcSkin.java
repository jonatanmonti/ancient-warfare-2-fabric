package io.github.steaf23.ancientwarfare.npc.entity;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * How an npc looks: like it should, like a player, or like another kind of npc.
 *
 * @param player  the name of the player
 * @param npcType the kind of npc, for example ancientwarfare:elf/archer
 * @param texture one of the textures of that kind of npc, or null for any of them
 * @param slim    whether it has the arms of the slim model of players
 */
public record NpcSkin(Type type, String player, @Nullable Identifier npcType, @Nullable Identifier texture, boolean slim) {

	public static final NpcSkin DEFAULT = new NpcSkin(Type.DEFAULT, "", null, null, false);

	private static final int MAX_NAME_LENGTH = 16;
	private static final String SEPARATOR = ";";

	/** The client only gets texts, so this is one. */
	public static final Codec<NpcSkin> CODEC = Codec.STRING.xmap(NpcSkin::parse, NpcSkin::asString);
	public static final StreamCodec<ByteBuf, NpcSkin> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(NpcSkin::parse, NpcSkin::asString);

	public enum Type {
		DEFAULT, PLAYER, NPC
	}

	public NpcSkin withType(Type type) {
		return new NpcSkin(type, player, npcType, texture, slim);
	}

	public NpcSkin withPlayer(String player) {
		return new NpcSkin(type, player, npcType, texture, slim);
	}

	public NpcSkin withNpcType(@Nullable Identifier npcType) {
		return new NpcSkin(type, player, npcType, null, slim);
	}

	public NpcSkin withTexture(@Nullable Identifier texture) {
		return new NpcSkin(type, player, npcType, texture, slim);
	}

	public NpcSkin withSlim(boolean slim) {
		return new NpcSkin(type, player, npcType, texture, slim);
	}

	/** Without what is not needed for its type. */
	private NpcSkin minimized() {
		return switch (type) {
			case DEFAULT -> DEFAULT;
			case PLAYER -> new NpcSkin(type, player, null, null, slim);
			case NPC -> new NpcSkin(type, "", npcType, texture, slim);
		};
	}

	public String asString() {
		NpcSkin skin = minimized();
		if (skin.equals(DEFAULT)) {
			return "";
		}
		return String.join(SEPARATOR, type.name(), Boolean.toString(slim), type == Type.PLAYER ? skin.player : skin.npcType == null ? "" : skin.npcType.toString(), skin.texture == null ? "" : skin.texture.toString());
	}

	public static NpcSkin parse(String text) {
		String[] parts = text.split(SEPARATOR, -1);
		if (parts.length != 4) {
			return DEFAULT;
		}
		boolean slim = Boolean.parseBoolean(parts[1]);
		return switch (parts[0]) {
			case "PLAYER" -> new NpcSkin(Type.PLAYER, parts[2].substring(0, Math.min(MAX_NAME_LENGTH, parts[2].length())), null, null, slim);
			case "NPC" -> new NpcSkin(Type.NPC, "", parseId(parts[2]), parseId(parts[3]), slim);
			default -> DEFAULT;
		};
	}

	private static @Nullable Identifier parseId(String text) {
		return text.isEmpty() ? null : Identifier.tryParse(text);
	}
}
