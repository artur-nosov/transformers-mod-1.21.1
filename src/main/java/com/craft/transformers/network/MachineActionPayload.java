package com.craft.transformers.network;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableMenu;
import com.craft.transformers.energy.EnergyColumnBlockEntity;
import com.craft.transformers.energy.IsoCondenserBlockEntity;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.transformer.ArmorColorData;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.workshop.DisplayStationBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MachineActionPayload(BlockPos pos, int action, int v1, int v2) implements CustomPacketPayload {
    public static final int ACTION_DISPLAY_TOGGLE_PREVIEW = 0;
    public static final int ACTION_DISPLAY_SWAP_SUIT = 1;
    public static final int ACTION_DISPLAY_SET_COLORS = 2;
    public static final int ACTION_DISPLAY_CLEAR_COLORS = 3;
    public static final int ACTION_DISPLAY_REINFORCE = 4;
    public static final int ACTION_ENERGY_CYCLE_REDSTONE = 5;
    public static final int ACTION_ENERGY_CYCLE_TARGET = 6;
    public static final int ACTION_ASSEMBLY_FILL_RECIPE = 7;
    public static final int ACTION_ASSEMBLY_CLEAR_GRID = 8;

    public static final Type<MachineActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "machine_action"));

    public static final StreamCodec<ByteBuf, MachineActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MachineActionPayload::pos,
            ByteBufCodecs.VAR_INT, MachineActionPayload::action,
            ByteBufCodecs.INT, MachineActionPayload::v1,
            ByteBufCodecs.INT, MachineActionPayload::v2,
            MachineActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MachineActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Level level = player.level();
            if (!level.isLoaded(payload.pos()) || player.distanceToSqr(payload.pos().getCenter()) > 100.0) {
                return;
            }
            if (player.containerMenu instanceof AssemblyTableMenu assemblyMenu
                    && assemblyMenu.getBlockPos().equals(payload.pos())) {
                if (payload.action() == ACTION_ASSEMBLY_FILL_RECIPE) {
                    assemblyMenu.autoFillRecipe(player, payload.v1(), payload.v2() != 0);
                    return;
                } else if (payload.action() == ACTION_ASSEMBLY_CLEAR_GRID) {
                    assemblyMenu.clearGridToPlayer(player);
                    return;
                }
            }
            BlockEntity be = level.getBlockEntity(payload.pos());

            if (be instanceof DisplayStationBlockEntity station) {
                ItemStackHandler inv = station.getInventory();
                switch (payload.action()) {
                    case ACTION_DISPLAY_TOGGLE_PREVIEW -> {
                        if (station.hasFullArmorSet()) {
                            station.setVehiclePreview(!station.isVehiclePreview());
                        }
                    }
                    case ACTION_DISPLAY_SWAP_SUIT -> {
                        boolean swapped = false;
                        for (int i = 0; i < 4; i++) {
                            EquipmentSlot eq = DisplayStationBlockEntity.ARMOR_SLOTS[i];
                            ItemStack playerArmor = player.getItemBySlot(eq);
                            ItemStack stationArmor = inv.getStackInSlot(i);
                            boolean canSwap = playerArmor.isEmpty() || playerArmor.getItem() instanceof TransformerArmorItem;
                            if (canSwap && (!playerArmor.isEmpty() || !stationArmor.isEmpty())) {
                                inv.setStackInSlot(i, playerArmor.copy());
                                player.setItemSlot(eq, stationArmor.copy());
                                swapped = true;
                            }
                        }
                        if (swapped) {
                            station.syncToClients();
                            level.playSound(null, payload.pos(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.9F, 1.0F);
                        }
                    }
                    case ACTION_DISPLAY_SET_COLORS -> {
                        ArmorColorData color = new ArmorColorData(payload.v1(), payload.v2());
                        boolean changed = false;
                        for (int i = 0; i < 4; i++) {
                            ItemStack st = inv.getStackInSlot(i);
                            if (st.getItem() instanceof TransformerArmorItem armor && armor.getTransformerType().supportsDyeing()) {
                                st.set(ModDataComponents.ARMOR_COLOR.get(), color);
                                changed = true;
                            }
                        }
                        if (changed) {
                            station.syncToClients();
                            level.playSound(null, payload.pos(), SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.85F, 1.0F);
                        }
                    }
                    case ACTION_DISPLAY_CLEAR_COLORS -> {
                        boolean cleared = false;
                        for (int i = 0; i < 4; i++) {
                            ItemStack st = inv.getStackInSlot(i);
                            if (!st.isEmpty() && st.has(ModDataComponents.ARMOR_COLOR.get())) {
                                st.remove(ModDataComponents.ARMOR_COLOR.get());
                                cleared = true;
                            }
                        }
                        if (cleared) {
                            station.syncToClients();
                            level.playSound(null, payload.pos(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.75F, 1.1F);
                        }
                    }
                    case ACTION_DISPLAY_REINFORCE -> {
                        ItemStack modSlot = inv.getStackInSlot(4);
                        if (modSlot.is(ModItems.ARMOR_COMPONENT.get()) && modSlot.getCount() > 0) {
                            boolean applied = false;
                            for (int i = 0; i < 4; i++) {
                                ItemStack st = inv.getStackInSlot(i);
                                if (st.getItem() instanceof TransformerArmorItem
                                        && !Boolean.TRUE.equals(st.get(ModDataComponents.ARMOR_REINFORCED.get()))) {
                                    st.set(ModDataComponents.ARMOR_REINFORCED.get(), true);
                                    applied = true;
                                }
                            }
                            if (applied) {
                                modSlot.shrink(1);
                                inv.setStackInSlot(4, modSlot);
                                station.syncToClients();
                                level.playSound(null, payload.pos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
                            }
                        }
                    }
                }
            } else if (be instanceof EnergyColumnBlockEntity column) {
                if (payload.action() == ACTION_ENERGY_CYCLE_REDSTONE) {
                    column.cycleRedstoneMode();
                } else if (payload.action() == ACTION_ENERGY_CYCLE_TARGET) {
                    column.cycleTargetFilter();
                }
            } else if (be instanceof IsoCondenserBlockEntity condenser) {
                if (payload.action() == ACTION_ENERGY_CYCLE_REDSTONE) {
                    condenser.cycleRedstoneMode();
                } else if (payload.action() == ACTION_ENERGY_CYCLE_TARGET) {
                    condenser.cycleTargetFilter();
                }
            }
        });
    }
}
