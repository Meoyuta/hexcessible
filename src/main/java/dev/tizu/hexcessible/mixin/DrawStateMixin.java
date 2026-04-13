package dev.tizu.hexcessible.mixin;

import at.petrak.hexcasting.api.casting.eval.ResolvedPattern;
import at.petrak.hexcasting.api.casting.math.HexCoord;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.client.gui.GuiSpellcasting;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.tizu.hexcessible.Hexcessible;
import dev.tizu.hexcessible.accessor.CastRef;
import dev.tizu.hexcessible.accessor.CastingInterfaceAccessor;
import dev.tizu.hexcessible.accessor.DrawStateMixinAccessor;
import dev.tizu.hexcessible.drawstate.DrawState;
import dev.tizu.hexcessible.entries.PatternEntries;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;

@Mixin(GuiSpellcasting.class)
public class DrawStateMixin implements DrawStateMixinAccessor {
    @Unique
    private CastRef castref;

    @Unique
    private DrawState state;

    @Unique
    private boolean noActing;

    @Final
    @Shadow(remap = false)
    private InteractionHand handOpenedWith;

    @Shadow(remap = false)
    private List<ResolvedPattern> patterns;

    @Final
    @Shadow(remap = false)
    private Set<HexCoord> usedSpots;

    @SuppressWarnings("ShadowModifiers")
    @Shadow(remap = false, prefix = "hexcessible$")
    public boolean hexcessible$drawEnd() {
        return false;
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void init(CallbackInfo info) {
        PatternEntries.INSTANCE.invalidateCaches();

        GuiSpellcasting castui = (GuiSpellcasting) (Object) this;
        CastingInterfaceAccessor accessor = new CastingInterfaceAccessor(castui);

        castref = new CastRef(
                castui,
                accessor,
                handOpenedWith,
                patterns,
                usedSpots,
                this::hexcessible$drawEnd
        );

        state = DrawState.getNew(castref);
        noActing = !(Minecraft.getInstance().screen instanceof GuiSpellcasting);
    }

    @Inject(method = "mouseMoved", at = @At("HEAD"), remap = false)
    private void mouseMoved(double mxOut, double myOut, CallbackInfo info) {
        state.onMouseMove(mxOut, myOut);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void mouseClicked(double mxOut, double myOut, int pButton, CallbackInfoReturnable<Boolean> info) {
        state.onMousePress(mxOut, myOut, pButton);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void mouseScrolled(double pMouseX, double pMouseY, double pDelta, CallbackInfoReturnable<Boolean> info) {
        if (state.onMouseScroll((int) pDelta)) {
            info.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    public void render(GuiGraphics graphics, int pMouseX, int pMouseY, float pPartialTick, CallbackInfo info) {
        GuiSpellcasting self = (GuiSpellcasting) (Object) this;

        if (!noActing && DrawState.shouldClose(state)) {
            self.onClose();
            return;
        }

        DrawState nextState = DrawState.updateRequired(self, state);
        if (nextState != null) {
            state = nextState;
        }

        if (Hexcessible.cfg().debug) {
            renderDebug(graphics, state.getClass().getSimpleName(), 0);
            var debug = state.getDebugInfo();
            for (int i = 0; i < debug.size(); i++) {
                renderDebug(graphics, debug.get(i), i + 1);
            }
        }

        if (!noActing) {
            state.onRender(graphics, pMouseX, pMouseY);
            renderHints(graphics);
        }
    }

    @Unique
    private void renderDebug(GuiGraphics ctx, String text, int i) {
        ctx.drawWordWrap(
                Minecraft.getInstance().font,
                Component.literal(text),
                5,
                5 + (i * 10),
                1,
                0xFFFFFF
        );
    }

    @Unique
    private void renderHints(GuiGraphics ctx) {
        if (!Hexcessible.cfg().shortcutHints) {
            return;
        }

        var hints = state.getHints();
        if (hints.isEmpty()) {
            return;
        }

        int x = 6;
        int y = ctx.guiHeight() - 16;

        for (var hint : hints.entrySet()) {
            Component text = Component.empty()
                    .append(Component.literal(hint.getKey() + " ").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable("hexcessible.hint." + hint.getValue()).withStyle(ChatFormatting.DARK_GRAY));

            ctx.drawString(Minecraft.getInstance().font, text, x, y, 0xFFFFFF, true);
            y -= 10;
        }
    }

    @WrapMethod(method = "drawStart", remap = false)
    private boolean drawStart(double mxOut, double myOut, Operation<Boolean> original) {
        if (!state.allowStartDrawing()) {
            return false;
        }
        return original.call(mxOut, myOut);
    }

    @Override
    public DrawState state() {
        return state;
    }

    @Override
    public @Nullable HexPattern getPatternAt(int x, int y) {
        HexCoord coord = ((GuiSpellcasting) (Object) this).pxToCoord(new Vec2((float) x, (float) y));

        return patterns.stream()
                .filter(p -> p.getOrigin().equals(coord)
                        || p.getPattern().positions().stream()
                        .map(pt -> pt.plus(p.getOrigin()))
                        .anyMatch(pt -> pt.equals(coord)))
                .findFirst()
                .map(ResolvedPattern::getPattern)
                .orElse(null);
    }

    @Override
    public void disallowTyping() {
        castref.disallowTyping();
    }
}