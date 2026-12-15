package com.mouse.artisan_of_mana.screens.mystic_wheel;

import com.mouse.artisan_of_mana.block.mystic_wheel.MysticWheelBlockEntity;
import com.mouse.artisan_of_mana.registeries.AOMBlockRegisteries;
import com.mouse.artisan_of_mana.registeries.AOMMenuRegisteries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;

import static com.mouse.artisan_of_mana.block.mystic_wheel.MysticWheelBlockEntity.*;

public class MysticWheelMenu extends AbstractContainerMenu {

    private static final int NORTH_X = 68, NORTH_Y = 36;
    private static final int NORTH_EAST_X = 92, NORTH_EAST_Y = 36;
    private static final int EAST_X = 80, EAST_Y = 58;
    private static final int SOUTH_EAST_X = 28, SOUTH_EAST_Y = 97;
    private static final int SOUTH_X = 80, SOUTH_Y = 98;
    private static final int SOUTH_WEST_X = 133, SOUTH_WEST_Y = 98;
    private static final int WEST_X = 133, WEST_Y = 98;
    private static final int NORTH_WEST_X = 133, NORTH_WEST_Y = 98;
    private static final int OUTPUT_X = 133, OUTPUT_Y = 98;

    private static final int INV_X = 8, INV_Y = 140;
    private static final int HOTBAR_X = 8, HOTBAR_Y = 198;

    private static final int PLAYER_SLOT_COUNT = 36;
    private static final int WHEEL_FIRST_SLOT = 36;

    public final MysticWheelBlockEntity blockEntity;
    private final Level level;
    private final ContainerData data;

    public MysticWheelMenu(int containerId, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(containerId, inv, inv.player.level().getBlockEntity(buf.readBlockPos()), new SimpleContainerData(4));
    }

    public MysticWheelMenu(int containerId, Inventory inv, BlockEntity entity, ContainerData data) {
        super(AOMMenuRegisteries.MYSTIC_WHEEL.get(), containerId);
        this.blockEntity = (MysticWheelBlockEntity) entity;
        this.level = inv.player.level();
        this.data = data;

        addPlayerInventory(inv);
        addPlayerHotbar(inv);

        var handler = this.blockEntity.getItems();
        addSlot(new SlotItemHandler(handler, NORTH, NORTH_X, NORTH_Y));
        addSlot(new SlotItemHandler(handler, NORTH_EAST, NORTH_EAST_X, NORTH_EAST_Y));
        addSlot(new SlotItemHandler(handler, EAST, EAST_X, EAST_Y));
        addSlot(new SlotItemHandler(handler, SOUTH_EAST, SOUTH_EAST_X, SOUTH_EAST_Y));
        addSlot(new SlotItemHandler(handler, SOUTH, SOUTH_X, SOUTH_Y));
        addSlot(new SlotItemHandler(handler, SOUTH_WEST, SOUTH_WEST_X, SOUTH_WEST_Y));
        addSlot(new SlotItemHandler(handler, WEST, WEST_X, WEST_Y));
        addSlot(new SlotItemHandler(handler, NORTH_WEST, NORTH_WEST_X, NORTH_WEST_Y));
        addSlot(new SlotItemHandler(handler, OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        addDataSlots(data);
    }

    private void addPlayerInventory(Inventory inv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory inv) {
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, HOTBAR_X + col * 18, HOTBAR_Y));
        }
    }

    public int getProgress() {
        return data.get(0);
    }

    public int getMaxProgress() {
        return Math.max(1, data.get(1));
    }

    public float getProgressFraction() {
        return Math.min(1f, (float) getProgress() / getMaxProgress());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot source = this.slots.get(index);
        if (!source.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = source.getItem();
        ItemStack original = stack.copy();

        if (index < PLAYER_SLOT_COUNT) {
            if (!moveIntoWheel(stack)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, PLAYER_SLOT_COUNT, true)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            source.setByPlayer(ItemStack.EMPTY);
        } else {
            source.setChanged();
        }
        source.onTake(player, stack);
        return original;
    }

        private boolean moveIntoWheel(ItemStack stack) {
            return moveItemStackTo(stack, WHEEL_FIRST_SLOT + NORTH, WHEEL_FIRST_SLOT + NORTH_WEST + 1, false);
        }


    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = blockEntity.getBlockPos();
        return stillValid(ContainerLevelAccess.create(level, pos), player, AOMBlockRegisteries.MYSTIC_WHEEL.get());
    }
}