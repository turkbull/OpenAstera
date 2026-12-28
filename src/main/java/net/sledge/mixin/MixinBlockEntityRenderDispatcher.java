package net.sledge.mixin;

import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBlockEntityRenderDispatcher {
    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity, S extends BlockEntityRenderState> void astera$limitBlockEntityRenderDistance(
            E blockEntity, float tickProgress, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay,
            boolean renderTranslucent,
            CallbackInfoReturnable<S> cir) {
        NoRenderFunction noRender = NoRenderFunction.INSTANCE;
        if (!noRender.getEnabled() || noRender.getTileEntity().getValue() < 2.0) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        BlockPos blockPos = blockEntity.getBlockPos();
        BlockPos playerPos = mc.player.blockPosition();
        double maxDistance = noRender.getTileEntity().getValue();
        if (blockPos.distSqr(playerPos) > maxDistance * maxDistance) {
            cir.setReturnValue(null);
        }
    }
}
