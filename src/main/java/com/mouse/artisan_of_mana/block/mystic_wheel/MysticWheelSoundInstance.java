package com.mouse.artisan_of_mana.block.mystic_wheel;

import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class MysticWheelSoundInstance extends AbstractTickableSoundInstance {

    private final MysticWheelBlockEntity forge;

    private MysticWheelSoundInstance(MysticWheelBlockEntity forge, SoundEvent event, boolean loop) {
        super(event, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());

        this.forge = forge;
        this.looping = loop;
        this.delay = 0;
        this.volume = 1.0f;
        this.pitch = 1.0f;

        BlockPos pos = forge.getBlockPos();
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
    }

    public static void playActivate(MysticWheelBlockEntity forge) {
        Minecraft.getInstance().getSoundManager().play(
                new MysticWheelSoundInstance(forge, SoundRegistry.MAGIC_ARROW_CHARGE.get(), false));
    }

    public static void playLoop(MysticWheelBlockEntity forge) {
        Minecraft.getInstance().getSoundManager().play(
                new MysticWheelSoundInstance(forge, SoundRegistry.MAGIC_ARROW_CHARGE.get(), false));
    }

    @Override
    public void tick() {
        if (forge.isRemoved() || !forge.isCrafting()) {
            this.stop();
        }
    }
}
