package dev.tizu.hexcessible.mixin;

import at.petrak.hexcasting.api.client.ClientRenderHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.tizu.hexcessible.Hexcessible;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientRenderHelper.class)
public class FloatiesMixin {
    private FloatiesMixin() {
    }

    @WrapMethod(method = "renderCastingStack", remap = false)
    private static void renderCastingStack(PoseStack ps, Player player, float pticks, Operation<Void> original) {
        if (!Hexcessible.cfg().hideFloaties)
            original.call(ps, player, pticks);
    }
}