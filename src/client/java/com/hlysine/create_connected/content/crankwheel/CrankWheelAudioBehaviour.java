package com.hlysine.create_connected.content.crankwheel;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.HandCrankAudioBehaviour;
import com.zurrtum.create.content.kinetics.crank.HandCrankBlockEntity;

public class CrankWheelAudioBehaviour extends HandCrankAudioBehaviour {

    public CrankWheelAudioBehaviour(HandCrankBlockEntity be) {
        super(be);
    }

    @Override
    public void tickAudio() {
        super.tickAudio();
        if (blockEntity.inUse > 0 && AnimationTickHolder.getTicks() % 10 == 0)
            AllSoundEvents.CRANKING.playAt(
                    blockEntity.getLevel(),
                    blockEntity.getBlockPos(),
                    blockEntity.inUse / 2.5f,
                    0.65f + (10 - blockEntity.inUse) / 10f,
                    true
            );
    }
}
