package com.mouse.artisan_of_mana.block.mystic_wheel;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

import javax.annotation.Nullable;

public class MysticWheelBlockRenderer extends GeoBlockRenderer<MysticWheelBlockEntity> {

    public MysticWheelBlockRenderer(BlockEntityRendererProvider.Context context) {
        super(new MysticWheelBlockModel());
    }

    @Nullable
    @Override
    public RenderType getRenderType(MysticWheelBlockEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(getTextureLocation(animatable));
    }
}

