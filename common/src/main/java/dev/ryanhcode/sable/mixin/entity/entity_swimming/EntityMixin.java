package dev.ryanhcode.sable.mixin.entity.entity_swimming;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.math.LevelReusedVectors;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LevelExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Lets entities float in, be pushed by, and swim in fluids on sub-levels.
 * Runs after the vanilla fluid pass instead of overwriting it, because other Fabric mods (Lithium) also modify that method.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow
    protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;

    @Shadow
    @Final
    private Set<TagKey<Fluid>> fluidOnEyes;

    @Shadow
    private Level level;

    @Shadow
    private Vec3 position;

    @Shadow
    public abstract boolean touchingUnloadedChunk();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract boolean isPushedByFluid();

    @Shadow
    public abstract Vec3 getDeltaMovement();

    @Shadow
    public abstract void setDeltaMovement(Vec3 movement);

    @Shadow
    public abstract Vec3 getEyePosition();

    @Inject(method = "updateFluidHeightAndDoFluidPushing", at = @At("RETURN"), cancellable = true)
    private void sable$subLevelFluidHeight(final TagKey<Fluid> tag, final double motionScale, final CallbackInfoReturnable<Boolean> cir) {
        if (this.touchingUnloadedChunk()) {
            return;
        }

        final Entity self = (Entity) (Object) this;
        final ActiveSableCompanion helper = Sable.HELPER;
        final BoundingBox3d globalBounds = new BoundingBox3d(this.getBoundingBox().deflate(0.001));

        double fluidHeight = 0.0;
        Vec3 flowSum = Vec3.ZERO;
        int flowCount = 0;

        for (final SubLevel subLevel : helper.getAllIntersecting(this.level, globalBounds)) {
            final Pose3dc pose = subLevel.lastPose();
            final BoundingBox3d localBounds = new BoundingBox3d();
            globalBounds.transformInverse(pose, localBounds);

            final LevelReusedVectors jomlSink = ((LevelExtension) this.level).sable$getJOMLSink();
            final Quaterniond localOrientation = pose.orientation().conjugate(new Quaterniond());
            localOrientation.rotateY(SubLevelEntityCollision.getHitBoxYaw(pose));

            final OrientedBoundingBox3d entityBox = new OrientedBoundingBox3d(
                    pose.transformPositionInverse(globalBounds.center(new Vector3d())),
                    globalBounds.size(new Vector3d()), localOrientation, jomlSink);
            final OrientedBoundingBox3d fluidBox = new OrientedBoundingBox3d(
                    new Vector3d(), new Vector3d(1.0), JOMLConversion.QUAT_IDENTITY, jomlSink);

            double minEntityY = Double.MAX_VALUE;
            for (final Vector3d vertex : entityBox.vertices(jomlSink.a)) {
                minEntityY = Math.min(minEntityY, vertex.y);
            }

            for (final BlockPos pos : BlockPos.betweenClosed(
                    Mth.floor(localBounds.minX), Mth.floor(localBounds.minY), Mth.floor(localBounds.minZ),
                    Mth.ceil(localBounds.maxX) - 1, Mth.ceil(localBounds.maxY) - 1, Mth.ceil(localBounds.maxZ) - 1)) {
                final FluidState fluidState = this.level.getFluidState(pos);
                if (!fluidState.is(tag)) {
                    continue;
                }

                final double surface = pos.getY() + fluidState.getHeight(this.level, pos);
                if (surface < minEntityY) {
                    continue;
                }

                fluidBox.getPosition().set(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                if (!(OrientedBoundingBox3d.sat(entityBox, fluidBox).lengthSquared() > 0.0)) {
                    continue;
                }

                fluidHeight = Math.max(surface - minEntityY, fluidHeight);

                if (helper.getTrackingSubLevel(self) == null && helper.getContaining(self) != subLevel) {
                    ((EntityMovementExtension) this).sable$setTrackingSubLevel(subLevel);
                }

                if (this.isPushedByFluid()) {
                    final Vec3 flow = fluidState.getFlow(this.level, pos);
                    flowSum = flowSum.add(pose.transformNormal(fluidHeight < 0.4 ? flow.scale(fluidHeight) : flow));
                    flowCount++;
                }
            }
        }

        if (fluidHeight <= 0.0) {
            return;
        }

        if (flowSum.length() > 0.0) {
            Vec3 push = flowSum.scale(1.0 / flowCount);
            if (!(self instanceof Player)) {
                push = push.normalize();
            }

            push = push.scale(motionScale);
            final Vec3 movement = this.getDeltaMovement();
            if (Math.abs(movement.x) < 0.003 && Math.abs(movement.z) < 0.003 && push.length() < 0.0045000000000000005) {
                push = push.normalize().scale(0.0045000000000000005);
            }

            this.setDeltaMovement(movement.add(push));
        }

        this.fluidHeight.put(tag, Math.max(fluidHeight, this.fluidHeight.getDouble(tag)));
        cir.setReturnValue(true);
    }

    @ModifyExpressionValue(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState sable$startSwimmingOnSubLevel(final FluidState original) {
        if (original.is(FluidTags.WATER)) {
            return original;
        }

        final BoundingBox3d searchBounds = new BoundingBox3d(BlockPos.containing(this.position)).expand(0.5);
        for (final SubLevel subLevel : Sable.HELPER.getAllIntersecting(this.level, searchBounds)) {
            final FluidState state = this.level.getFluidState(BlockPos.containing(subLevel.lastPose().transformPositionInverse(this.position)));
            if (state.is(FluidTags.WATER)) {
                return state;
            }
        }

        return original;
    }

    @Inject(method = "updateFluidOnEyes", at = @At("TAIL"))
    private void sable$subLevelFluidOnEyes(final CallbackInfo ci) {
        if (!this.fluidOnEyes.isEmpty()) {
            return;
        }

        final Vec3 globalEyePos = this.getEyePosition();
        final BoundingBox3d searchBounds = new BoundingBox3d(BlockPos.containing(globalEyePos)).expand(0.5);
        for (final SubLevel subLevel : Sable.HELPER.getAllIntersecting(this.level, searchBounds)) {
            final Vec3 localEyePos = subLevel.lastPose().transformPositionInverse(globalEyePos);
            final BlockPos localPos = BlockPos.containing(localEyePos);
            final FluidState fluidState = this.level.getFluidState(localPos);

            if (!fluidState.isEmpty() && localPos.getY() + fluidState.getHeight(this.level, localPos) > localEyePos.y) {
                fluidState.getTags().forEach(this.fluidOnEyes::add);
                return;
            }
        }
    }
}
