package dev.ryanhcode.sable.mixin.port.sublevel_render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Projects global block entities on sub-levels to where the sub-level is.
 * Normal compiled block entities are rendered by {@link LevelRendererMixin}; this covers renderers whose shouldRenderOffScreen() is true.
 */
// Oculus 1.8.0 modifies renderLevel's entity iterator at priority 999.
// Apply afterwards so its implicit local-variable discriminator sees vanilla's table.
@Mixin(value = LevelRenderer.class, priority = 900)
public abstract class GlobalBlockEntityMixin {
    @Unique private final Matrix4f sable$baseWorldPose = new Matrix4f();
    @Unique private final Matrix3f sable$baseWorldNormal = new Matrix3f();

    /**
     * Capture the camera/view basis before vanilla applies any per-block translation.
     * Plot coordinates are around twenty million blocks; trying to undo vanilla's
     * float translation after it happened loses several blocks of precision.
     */
    @Redirect(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 1)
    )
    private void sable$captureWorldRenderBasis(final PoseStack poseStack) {
        this.sable$baseWorldPose.set(poseStack.last().pose());
        this.sable$baseWorldNormal.set(poseStack.last().normal());
        poseStack.pushPose();
    }

    @Redirect(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V",
                    ordinal = 1
            )
    )
    private <E extends BlockEntity> void sable$renderGlobalBlockEntity(
            final BlockEntityRenderDispatcher dispatcher,
            final E blockEntity,
            final float partialTick,
            final PoseStack poseStack,
            final MultiBufferSource bufferSource
    ) {
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(blockEntity);
        if (subLevel == null || subLevel.getRenderData() == null) {
            dispatcher.render(blockEntity, partialTick, poseStack, bufferSource);
            return;
        }

        final Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        final BlockPos blockPos = blockEntity.getBlockPos();
        final Pose3dc renderPose = subLevel.renderPose();
        final Vec3 localCamera = renderPose.transformPositionInverse(camera);
        final BlockEntityRenderDispatcherExtension extension = (BlockEntityRenderDispatcherExtension) dispatcher;
        final PoseStack physicalPoseStack = new PoseStack();

        try {
            physicalPoseStack.last().pose().set(this.sable$baseWorldPose);
            physicalPoseStack.last().normal().set(this.sable$baseWorldNormal);
            physicalPoseStack.translate(renderPose.position().x() - camera.x,
                    renderPose.position().y() - camera.y,
                    renderPose.position().z() - camera.z);
            physicalPoseStack.mulPose(new Quaternionf(renderPose.orientation()));
            physicalPoseStack.scale((float) renderPose.scale().x(),
                    (float) renderPose.scale().y(), (float) renderPose.scale().z());
            physicalPoseStack.translate(blockPos.getX() - renderPose.rotationPoint().x(),
                    blockPos.getY() - renderPose.rotationPoint().y(),
                    blockPos.getZ() - renderPose.rotationPoint().z());
            extension.sable$setCameraPosition(localCamera);
            dispatcher.render(blockEntity, partialTick, physicalPoseStack, bufferSource);
        } finally {
            extension.sable$setCameraPosition(null);
        }
    }
}
