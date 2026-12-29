package io.github.steaf23.ancientwarfare.npc.item;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Plays a note, higher when the player looks up.
 */
public class InstrumentItem extends Item {

	private final Holder<SoundEvent> sound;

	public InstrumentItem(Properties properties, Holder<SoundEvent> sound) {
		super(properties);
		this.sound = sound;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		float pitch = (float) Math.pow(2, -player.getXRot() / 90);
		level.playSound(player, player.getX(), player.getY(), player.getZ(), sound.value(), SoundSource.PLAYERS, 2.0f, pitch);
		return InteractionResult.SUCCESS;
	}
}
