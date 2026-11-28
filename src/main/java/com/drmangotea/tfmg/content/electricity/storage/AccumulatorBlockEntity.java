/*
 * Copyright (c) 2026 Metallurgists of Create
 *
 * Code is licensed under the MIT NON-AI License. Assets under src/main/resources/assets/ are All Rights Reserved.
 * Full license: https://metallurgists.dev/about-us/licence
 */

package com.drmangotea.tfmg.content.electricity.storage;

import com.drmangotea.tfmg.base.lang.TFMGTexts;
import com.drmangotea.tfmg.config.TFMGConfigs;
import com.drmangotea.tfmg.content.electricity.base.CEEElectricBlockEntity;
import com.drmangotea.tfmg.registry.TFMGDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

import static net.minecraft.world.level.block.DirectionalBlock.FACING;

public class AccumulatorBlockEntity extends CEEElectricBlockEntity {
    public TFMGForgeEnergyStorage energy = createEnergyStorage(1);
    public int length = 1;
    boolean refreshNextTick = true;
    public BlockPos controller = getBlockPos();
    int signal;
    boolean signalChanged;

    public AccumulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        neighbourChanged();
    }
	
	@Override
	public boolean isOperational() {
		return false;
	}

    public void neighbourChanged() {
        if (level == null) return;

        if (isController()) {
            int power = level.getBestNeighborSignal(worldPosition);

            if (power != signal)
                signalChanged = true;
        }
        if (level.getBlockEntity(controller) instanceof AccumulatorBlockEntity be) {
            int power = level.getBestNeighborSignal(worldPosition);


            if (power != be.signal)
                be.signalChanged = true;
        }
    }


    @Override
    public void remove() {
        super.remove();
        refreshController();
    }

    public void onPlaced() {
        refreshController();
    }

    @Override
    public boolean makeMultimeterTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (level == null) return true;
        if (!isController())
            if (level.getBlockEntity(controller) instanceof AccumulatorBlockEntity be)
                return be.makeMultimeterTooltip(tooltip, isPlayerSneaking);
       // super.makeMultimeterTooltip(tooltip, isPlayerSneaking);
        TFMGTexts.electricalCapacity(energy.getEnergyStored()).forGoggles(tooltip, 1);
       // TFMGTexts.chargingRate(getChargingRate()).forGoggles(tooltip, 1);
        TFMGTexts.electricalMaxCapacity(getMaxCapacity()).forGoggles(tooltip, 1);

        return true;
    }

    public void refreshController() {
        if (level == null) return;

        Direction facing = getBlockState().getValue(FACING);
        for (int i = 0; i < 15; i++) {
            BlockPos pos = getBlockPos().relative(getBlockState().getValue(FACING), i);
            if (level.getBlockEntity(pos) instanceof AccumulatorBlockEntity be && be.getBlockState().getValue(FACING) == facing &&
                    !(level.getBlockEntity(pos.relative(facing)) instanceof AccumulatorBlockEntity otherBE && otherBE.getBlockState().getValue(FACING) == facing)) {
                be.refreshMultiblock();
            }
        }
    }

    public void refreshMultiblock() {
        if (level == null) return;

        Direction facing = getBlockState().getValue(FACING);
        refreshCapability();
        if (!(level.getBlockEntity(getBlockPos().relative(facing)) instanceof AccumulatorBlockEntity be && be.getBlockState().getValue(FACING) == facing)) {
            int newLength = 1;
            controller = getBlockPos();
            for (int i = 1; i < 15; i++) {
                BlockPos pos = getBlockPos().relative(getBlockState().getValue(FACING).getOpposite(), i);
                if (level.getBlockEntity(pos) instanceof AccumulatorBlockEntity otherBe && otherBe.getBlockState().getValue(FACING) == getBlockState().getValue(FACING)) {
                    otherBe.controller = this.getBlockPos();
                    otherBe.refreshCapability();
                    otherBe.length = 0;
                    otherBe.energy.setEnergy(0);

                    newLength++;
                } else break;
            }
            length = newLength;
            int oldEnergy = energy.getEnergyStored();
            energy = createEnergyStorage(length);
            energy.setEnergy(Math.min(oldEnergy, energy.getMaxEnergyStored() * length));
            refreshCapability();
            for (int i = 1; i < length; i++) {
                BlockPos pos = getBlockPos().relative(getBlockState().getValue(FACING).getOpposite(), i);
                if (level.getBlockEntity(pos) instanceof AccumulatorBlockEntity be) {
                    be.refreshCapability();
                    be.sendData();
                }
            }
			sendData();
        }
    }

    public void refreshCapability() {
        if (level == null) return;
        invalidateCapabilities();
    }

    public boolean isController() {
        return controller == getBlockPos();
    }

    public TFMGForgeEnergyStorage createEnergyStorage(int multiplier) {
        return new TFMGForgeEnergyStorage(getMaxCapacity(), 2500000) {
            @Override
            public void onEnergyChanged(int amount, int oldAmount) {
                sendData();
            }
        };
    }

    public void setCapacity(ItemStack stack) {
		var zappy = stack.get(TFMGDataComponents.ACCUMULATOR_STORAGE);
        if (zappy != null) energy.setEnergy(zappy);
    }

    protected void analogSignalChanged() {
        if (!isController()) {
            signal = level.getBestNeighborSignal(controller);
            return;
        }

        int newSignal = 0;

        for (int i = 0; i < length; i++) {
            BlockPos pos = getBlockPos().relative(getBlockState().getValue(FACING).getOpposite(), i);

            newSignal = Math.max(newSignal, level.getBestNeighborSignal(pos));


        }

        signal = newSignal;
    }

    @Override
    public void tick() {
        super.tick();
		
        if (!isController())
            return;

        if (refreshNextTick) {
            refreshMultiblock();
            refreshNextTick = false;
        }
	}

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);

        compound.putInt("ForgeEnergy", energy.getEnergyStored());
        compound.putInt("Length", length);

    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        length = compound.getInt("Length");
        //energy = createEnergyStorage(length);
        energy.setEnergy(compound.getInt("ForgeEnergy"));


    }

    //@Override
    //public float resistance() {
    //    if (voltageGeneration() > 0)
    //        return 0;
    //    if (!isController())
    //        return 0;
//
    //    int power = 0;
    //    for (IElectric member : getOrCreateElectricNetwork().members)
    //        if (!(member instanceof ConverterBlockEntity) && !(member instanceof AccumulatorBlockEntity))
    //            power += member.getPowerUsage();
    //    if (energy.getEnergyStored() == getMaxCapacity() || getData().getVoltage() <= getOutputVoltage() || canPower())
    //        return 0;
    //    if (Math.min(Math.max((data.networkPowerGeneration - power), 0), getMaxChargingRate()) == 0) {
    //        return 0;
    //    }
//
    //    return (float) Math.min((Math.pow(data.voltage, 2)) / Math.min(Math.max((data.networkPowerGeneration - power), 0), getMaxChargingRate()), 750);
    //}

   // public boolean canPower() {
   //     return getData().networkResistance > 0 && (getData().getVoltage() <= getOutputVoltage()) && energy.getEnergyStored() > 0 && signal == 0;
   // }
//
//
   // public int getChargingRate() {
   //     //
   //     // int chargingRate = Math.max((data.networkPowerGeneration - getNetworkPowerUsage()), 0);
   //     if (energy.getEnergyStored() >= getMaxCapacity() || getData().getVoltage() < getOutputVoltage() || canPower() || data.notEnoughPower)
   //         return 0;
//
   //     //return Math.min(chargingRate, getMaxChargingRate());
   //     return getMaxChargingRate();
   // }

   // @Override
   // public int powerGeneration() {
   //     if (canPower()) {
   //         return getData().networkResistance > 0 ? maxPowerOutput() : 0;
   //     }
   //     return 0;
   // }

   // public int maxPowerOutput() {
   //     return getOutputVoltage() * TFMGConfigs.common().machines.accumulatorMaxAmpOutput.get();
   // }

    public int getMaxCapacity() {
        return TFMGConfigs.common().machines.accumulatorStorage.get() * length;
    }



   // public int getOutputVoltage() {
//
//
   //     return TFMGConfigs.common().machines.accumulatorVoltage.get() * length;
   // }

   // @Override
   // public int voltageGeneration() {
//
   //     return canPower() ? getOutputVoltage() : 0;
   // }


    public boolean hasElectricitySlot(Direction direction) {
        return false;
    }
}
