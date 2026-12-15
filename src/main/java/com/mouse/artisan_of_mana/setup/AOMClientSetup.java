package com.mouse.artisan_of_mana.setup;

import com.mouse.artisan_of_mana.ArtisanOfMana;
import com.mouse.artisan_of_mana.block.mystic_wheel.MysticWheelBlockRenderer;
import com.mouse.artisan_of_mana.registeries.AOMBlockEntityRegisteries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ArtisanOfMana.MODID, value = Dist.CLIENT)
public class AOMClientSetup {

    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {

        //Blocks
        event.registerBlockEntityRenderer(AOMBlockEntityRegisteries.MYSTIC_WHEEL.get(), MysticWheelBlockRenderer::new);
    }
}
