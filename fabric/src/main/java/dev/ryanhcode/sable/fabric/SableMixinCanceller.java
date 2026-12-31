package dev.ryanhcode.sable.fabric;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

/**
 * Veil 1.0's Sodium hook expects the {@code drawChunkLayer} signature of Sodium 0.5.3 and crashes the game on 0.5.11+.
 * Sable's own SodiumWorldRendererMixin fires the same Veil render stage instead.
 */
public class SableMixinCanceller implements MixinCanceller {
    @Override
    public boolean shouldCancel(final List<String> targetClassNames, final String mixinClassName) {
        return mixinClassName.equals("foundry.veil.fabric.mixin.client.stage.sodium.SodiumWorldRendererMixin");
    }
}
