package com.hlysine.create_connected.content.linkedtransmitter;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import net.minecraft.network.chat.Component;

import java.util.List;

public class LinkedAnalogLeverTooltipBehaviour extends TooltipBehaviour<LinkedAnalogLeverBlockEntity> implements IHaveGoggleInformation {

    public LinkedAnalogLeverTooltipBehaviour(LinkedAnalogLeverBlockEntity be) {
        super(be);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CreateLang.translate("tooltip.analogStrength", blockEntity.getState()).forGoggles(tooltip);
        return true;
    }
}
