package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.inventory_manipulation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import io.github.fabricators_of_create.porting_lib.util.StorageProvider;
import net.createmod.catnip.math.BlockFace;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CapManipulationBehaviourBase.class)
public class CapManipulationBehaviourBaseMixin<T> {

    @Shadow
    protected CapManipulationBehaviourBase.Filter<T> filter;

    @WrapOperation(method = "findNewCapability", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/inventory/CapManipulationBehaviourBase;getProvider(Lnet/minecraft/core/BlockPos;Z)Lio/github/fabricators_of_create/porting_lib/util/StorageProvider;"))
    private StorageProvider<T> sable$findNewCapOnSubLevel(final CapManipulationBehaviourBase<?, ?> instance, final BlockPos blockPos, final boolean bypassSided, final Operation<StorageProvider<T>> original,
                                                          @Local final Level level, @Local final BlockFace target) {
        final ActiveSableCompanion helper = Sable.HELPER;
        final StorageProvider<T> found = helper.runIncludingSubLevels(level, blockPos.getCenter(), true, helper.getContaining(level, blockPos), (subLevel, internalPos) -> {
            final StorageProvider<T> provider = original.call(instance, internalPos, bypassSided);
            final Storage<T> storage = provider.get(target.getFace());
            return storage != null && this.filter.test(storage, provider) ? provider : null;
        });

        return found != null ? found : original.call(instance, blockPos, bypassSided);
    }
}
