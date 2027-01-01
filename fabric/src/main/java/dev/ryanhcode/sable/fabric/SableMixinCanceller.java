package dev.ryanhcode.sable.fabric;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

/**
 * Veil 1.0's Sodium hook expects the {@code drawChunkLayer} signature of Sodium 0.5.3 and crashes the game on 0.5.11+.
 * Sable's own SodiumWorldRendererMixin fires the same Veil render stage instead.
 */
public class SableMixinCanceller implements MixinCanceller {
    static {
        // Veil's editor overlay crashes the game when a key press renders a frame, such as Enter on "Join Server".
        // Set here because it has to happen before Veil's first class loads.
        System.setProperty("veil.disableImgui", "true");
    }

    @Override
    public boolean shouldCancel(final List<String> targetClassNames, final String mixinClassName) {
        return mixinClassName.equals("foundry.veil.fabric.mixin.client.stage.sodium.SodiumWorldRendererMixin");
    }
}
