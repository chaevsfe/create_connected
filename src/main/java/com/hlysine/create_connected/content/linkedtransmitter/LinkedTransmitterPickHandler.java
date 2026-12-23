package com.hlysine.create_connected.content.linkedtransmitter;

import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class LinkedTransmitterPickHandler {

    public static void register() {
        PlayerPickItemEvents.BLOCK.register(LinkedTransmitterPickHandler::pickBase);
    }

    private static @Nullable ItemStack pickBase(ServerPlayer player, BlockPos pos, BlockState state, boolean includeData) {
        if (!(state.getBlock() instanceof LinkedTransmitterBlock linked))
            return null;
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(ServerPlayer.calculateViewVector(player.getXRot(), player.getYRot()).scale(player.blockInteractionRange()));
        BlockHitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS || !hit.getBlockPos().equals(pos))
            return null;
        return linked.isHittingBase(state, player.level(), pos, hit) ? new ItemStack(linked.getBase()) : null;
    }
}
