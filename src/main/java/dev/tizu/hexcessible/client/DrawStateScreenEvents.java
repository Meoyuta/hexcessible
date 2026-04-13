package dev.tizu.hexcessible.client;

import dev.tizu.hexcessible.Hexcessible;
import dev.tizu.hexcessible.accessor.DrawStateMixinAccessor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Hexcessible.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DrawStateScreenEvents {
    private DrawStateScreenEvents() {
    }

    @SubscribeEvent
    public static void onCharTyped(ScreenEvent.CharacterTyped.Pre event) {
        if (!(event.getScreen() instanceof DrawStateMixinAccessor accessor)) {
            return;
        }

        accessor.state().onCharType(event.getCodePoint());
        event.setCanceled(true);
    }
}