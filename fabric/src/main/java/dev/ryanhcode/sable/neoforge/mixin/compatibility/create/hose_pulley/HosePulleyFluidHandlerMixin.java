package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.hose_pulley;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyFluidHandler;
import com.simibubi.create.content.fluids.transfer.FluidDrainingBehaviour;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

@Mixin(HosePulleyFluidHandler.class)
public abstract class HosePulleyFluidHandlerMixin {

	@Shadow
	private FluidDrainingBehaviour drainer;

	@Shadow
	private Supplier<BlockPos> rootPosGetter;
	@Unique
	private BlockPos sable$lastValidPos = null;

	@Inject(method = "extract(Lnet/fabricmc/fabric/api/transfer/v1/fluid/FluidVariant;JLnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;)J", at = @At("HEAD"))
	public void sable$updateLastValidPos(final FluidVariant resource, final long maxAmount, final TransactionContext transaction, final CallbackInfoReturnable<Long> cir) {
        final ActiveSableCompanion helper = Sable.HELPER;
		final Level level = this.drainer.getWorld();
		final float distance = 1.5f;

        this.sable$lastValidPos = helper.runIncludingSubLevels(level, this.rootPosGetter.get().getCenter(), true, helper.getContaining(level, this.drainer.getPos()), (sublevel, pos) -> {
			if (sable$hasFluid(level, pos)) {
				//add some leniency to the fluid gathering, while keeping large jumps (local -> other sublevel etc) possible
				if (this.sable$lastValidPos == null || this.sable$lastValidPos.distSqr(pos) > distance * distance) {
					return pos;
				}

				//no changes needed
				return this.sable$lastValidPos;
			}

			return null;
		});
	}

	@WrapOperation(method = "extract(Lnet/fabricmc/fabric/api/transfer/v1/fluid/FluidVariant;JLnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;)J", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/fluids/transfer/FluidDrainingBehaviour;getDrainableFluid(Lnet/minecraft/core/BlockPos;)Lio/github/fabricators_of_create/porting_lib/fluids/FluidStack;"))
	public FluidStack sable$modifyGetDrainableFluid(final FluidDrainingBehaviour instance, final BlockPos rootPos, final Operation<FluidStack> original) {
		if (this.sable$lastValidPos != null) {
			return original.call(instance, this.sable$lastValidPos);
		}

		return original.call(instance, rootPos);
	}

	@WrapOperation(method = "extract(Lnet/fabricmc/fabric/api/transfer/v1/fluid/FluidVariant;JLnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;)J", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/fluids/transfer/FluidDrainingBehaviour;pullNext(Lnet/minecraft/core/BlockPos;Lnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;)Z"))
	public boolean sable$modifyPullNext(final FluidDrainingBehaviour instance, final BlockPos root, final TransactionContext transaction, final Operation<Boolean> original) {
		if (this.sable$lastValidPos != null) {
			return original.call(instance, this.sable$lastValidPos, transaction);
		}

		return original.call(instance, root, transaction);
	}

	@WrapOperation(method = "getResource()Lnet/fabricmc/fabric/api/transfer/v1/fluid/FluidVariant;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"))
	public FluidState sable$modifyGetResource(final Level instance, final BlockPos rootPos, final Operation<FluidState> original) {
		return original.call(instance, this.sable$lastValidPos != null ? this.sable$lastValidPos : rootPos);
	}

	@Unique
	private static boolean sable$hasFluid(final Level level, final BlockPos pos) {
		return !level.getFluidState(pos).isEmpty();
	}
}
