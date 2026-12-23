package com.hlysine.create_connected.mixin;

import com.hlysine.create_connected.content.crankwheel.CrankWheelItem;
import com.hlysine.create_connected.content.linkedtransmitter.LinkedTransmitterItem;
import com.hlysine.create_connected.registries.PreciseItemUseOverrides;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.AllItems;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultiPlayerGameMode.class, priority = 900)
public class MultiPlayerGameModeMixin {

    @Inject(
            method = "performUseItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"),
            cancellable = true
    )
    private void create_connected$itemUseFirst(
            LocalPlayer player,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir,
            @Local BlockPos pos,
            @Local ItemStack stack
    ) {
        Level level = player.level();
        InteractionResult result = CrankWheelItem.onItemUseFirst(level, player, stack, hand, hitResult, pos);
        if (result == null)
            result = LinkedTransmitterItem.onItemUseFirst(level, player, stack, hand, hitResult, pos);
        if (result != null && result != InteractionResult.PASS && result != InteractionResult.TRY_WITH_EMPTY_HAND)
            cir.setReturnValue(result);
    }

    @WrapOperation(
            method = "performUseItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSecondaryUseActive()Z")
    )
    private boolean create_connected$preciseItemUseOverride(
            LocalPlayer instance,
            Operation<Boolean> original,
            @Local BlockPos pos,
            @Local ItemStack stack
    ) {
        Block block = instance.level().getBlockState(pos).getBlock();
        if (!stack.is(AllItems.WRENCH) && PreciseItemUseOverrides.OVERRIDES.contains(BuiltInRegistries.BLOCK.getKey(block)))
            return false;
        return original.call(instance);
    }
}
