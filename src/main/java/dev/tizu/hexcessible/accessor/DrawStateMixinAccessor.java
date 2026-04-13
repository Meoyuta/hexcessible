package dev.tizu.hexcessible.accessor;

import at.petrak.hexcasting.api.casting.math.HexPattern;
import dev.tizu.hexcessible.drawstate.DrawState;
import org.jetbrains.annotations.Nullable;

public interface DrawStateMixinAccessor {
    DrawState state();

    @Nullable
    HexPattern getPatternAt(int x, int y);

    void disallowTyping();

    @SuppressWarnings("UnusedReturnValue")
    default boolean hexcessible$drawEnd() {
        return false;
    }
}