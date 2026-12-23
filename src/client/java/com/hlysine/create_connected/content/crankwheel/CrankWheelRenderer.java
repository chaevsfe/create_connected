package com.hlysine.create_connected.content.crankwheel;

import com.hlysine.create_connected.registries.CCPartialModels;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.crank.HandCrankRenderer;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.kinetics.crank.HandCrankBlockEntity;
import com.zurrtum.create.content.kinetics.simpleRelays.ICogWheel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CrankWheelRenderer extends HandCrankRenderer {

    public CrankWheelRenderer(Context context) {
        super(context);
    }

    @Override
    public void extractRenderState(HandCrankBlockEntity be, HandCrankRenderState state, float partialTicks,
                                   Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
        super.extractRenderState(be, state, partialTicks, cameraPos, crumblingOverlay);
        BlockState blockState = be.getBlockState();
        boolean large = ICogWheel.isLargeCog(blockState);
        Direction facing = blockState.getValue(BlockStateProperties.FACING);
        CardinalLighting cardinalLighting = SmartBlockEntityRenderer.getCardinalLighting(be.getLevel());
        int color = KineticBlockEntityRenderer.getTintColor(be);
        state.model = CachedBuffers.partialFacingVertical(
                large ? CCPartialModels.LARGE_CRANK_WHEEL_BASE : CCPartialModels.CRANK_WHEEL_BASE,
                blockState,
                facing
        ).cardinalLighting(cardinalLighting).light(state.lightCoords).color(color).extractRenderState();
        state.handle = CachedBuffers.partialFacing(
                large ? CCPartialModels.LARGE_CRANK_WHEEL_HANDLE : CCPartialModels.CRANK_WHEEL_HANDLE,
                blockState,
                facing.getOpposite()
        ).cardinalLighting(cardinalLighting).light(state.lightCoords).color(color).extractRenderState();
    }
}
