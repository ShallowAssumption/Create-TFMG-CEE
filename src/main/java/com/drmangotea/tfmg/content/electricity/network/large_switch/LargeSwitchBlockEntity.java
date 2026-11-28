/*
 * Copyright (c) 2026 Metallurgists of Create
 *
 * Code is licensed under the MIT NON-AI License. Assets under src/main/resources/assets/ are All Rights Reserved.
 * Full license: https://metallurgists.dev/about-us/licence
 */

package com.drmangotea.tfmg.content.electricity.network.large_switch;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import static com.drmangotea.tfmg.content.electricity.network.large_switch.LargeSwitchBlock.IS_MAIN_PART;

public class LargeSwitchBlockEntity extends KineticBlockEntity {
    public boolean updateInFront = false;

    public boolean closed = false;

    public LerpedFloat visualAngle = LerpedFloat.angular();
    public float angle = 900;

    final boolean isMainPart;

    public LargeSwitchBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        isMainPart = state.getValue(IS_MAIN_PART);
        visualAngle.setValue(90);
    }

    /*@Override
    public int getMaxCurrent() {
        return 1000;
    }

    @Override
    public int getMaxVoltage() {
        return 100000;
    }*/

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        angle = compound.getFloat("Angle");
        closed = compound.getBoolean("Closed");
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.putFloat("Angle",angle);
        compound.putBoolean("Closed",closed);
    }

    /*@Override
    public float resistance() {
        if (!isMainPart)
            return 0;
        if(!closed)
            return 0;
        if (getControlledBlock() == null)
            return 0;

        Direction facing = getBlockState().getValue(HORIZONTAL_FACING);
        if (level != null && level.getBlockEntity(getBlockPos().relative(facing)) instanceof IElectric be && be.getData().getId() != data.getId()) {
            int count = getBlocksConnectedToNetworkCount(getControlledBlock().getData().getId());

            if(count!=0)
                return Math.max(be.getNetworkResistance()*count, 0);
        }
        return 0;
    }*/


    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) {
            visualAngle.chase(angle / 10d, 1d, LerpedFloat.Chaser.EXP);
            visualAngle.tickChaser();
        }
		/*
        if(updateInFront) {
            updateInFront();
            updateInFront = false;
        }
        if (!isMainPart)
            return;
        if (angle < 0)
            angle = 0;
        if (angle > 900)
            angle = 900;
        if (getSpeed() == 0)
            return;

        if (getSpeed() < 0 && angle != 900) {
            angle += getArmSpeed();
        }
        if (getSpeed() > 0 && angle != 0) {
            angle -= getArmSpeed();
        }

        boolean oldValue = closed;

        if (data.voltage < 1000) {
            closed = angle == 0;
        } else {
            closed = angle < data.voltage / 700f;
        }

        if (oldValue != closed)
            updateInFront();
		*/

    }

    public float getArmSpeed() {
        return Math.abs(getSpeed()) * 0.3f;
    }
}
