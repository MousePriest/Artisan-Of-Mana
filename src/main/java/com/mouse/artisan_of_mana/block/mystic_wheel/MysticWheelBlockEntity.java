package com.mouse.artisan_of_mana.block.mystic_wheel;

import com.mouse.artisan_of_mana.registeries.AOMBlockEntityRegisteries;
import com.mouse.artisan_of_mana.registeries.AOMRecipeRegisteries;
import com.mouse.artisan_of_mana.screens.mystic_wheel.MysticWheelMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

import static net.minecraft.world.inventory.AbstractFurnaceMenu.SLOT_COUNT;

public class MysticWheelBlockEntity extends BlockEntity implements GeoBlockEntity, MenuProvider {
    protected static final RawAnimation DEPLOY_ANIM = RawAnimation.begin().thenLoop("idle");

    public static final int NORTH = 0;
    public static final int NORTH_EAST = 1;
    public static final int EAST = 2;
    public static final int SOUTH_EAST = 3;
    public static final int SOUTH = 4;
    public static final int SOUTH_WEST = 5;
    public static final int WEST = 6;
    public static final int NORTH_WEST = 7;
    public static final int OUTPUT = 8;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MysticWheelBlockEntity(BlockPos pos, BlockState state) {
        super(AOMBlockEntityRegisteries.MYSTIC_WHEEL.get(), pos, state);
    }

    public void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private static final int ACTIVATE_TICKS = 40;
    private static final int LOOP_TICKS = 110;

    private int loopTimer = 0;

    private final ItemStackHandler items = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            sync();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case OUTPUT -> false;
                default -> true;
            };
        }
    };

    public ItemStackHandler getItems() {
        return this.items;
    }

    @Nullable
    public ItemStackHandler getItemHandler(@Nullable Direction side) {
        return this.items;
    }

    private int progress = 0;
    private int maxProgress = MysticWheelRecipe.DEFAULT_SMELT_TIME;
    private boolean crafting = false;

    private int craftingTicks = 0;
    private boolean clientTicked = false;

    private final RecipeManager.CachedCheck<MysticWheelRecipe.Input, MysticWheelRecipe> quickCheck =
            RecipeManager.createCheck(AOMRecipeRegisteries.MYSTIC_WHEEL_TYPE.get());

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> maxProgress;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> maxProgress = value;
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public boolean isCrafting() {
        return this.crafting;
    }

    public float getCraftingTicks(float partialTick) {
        return craftingTicks + (craftingTicks > 0 ? partialTick : 0f);
    }

    public boolean hasAnyMainItem() {
        for (int i = NORTH; i <= NORTH_WEST; i++) {
            if (!items.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.artisan_of_mana.mystic_wheel");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new MysticWheelMenu(containerId, inventory, this, this.data);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MysticWheelBlockEntity be) {
        // Two separate flags on purpose. saveDirty is cheap bookkeeping; itemsDirty triggers a block-update packet for the renderer.
        // Fuel and progress change every single tick, and firing sendBlockUpdated that often would flood the network -- the open GUI
        // already gets those numbers through the ContainerData.
        boolean saveDirty = false;
        boolean itemsDirty = false;

        MysticWheelRecipe.Input input = be.createRecipeInput();
        Optional<RecipeHolder<MysticWheelRecipe>> match = input.isEmpty()
                ? Optional.empty()
                : be.quickCheck.getRecipeFor(input, level);

        boolean working = false;

        if (match.isPresent()) {
            MysticWheelRecipe recipe = match.get().value();
            ItemStack result = recipe.assemble(input, level.registryAccess());

            if (be.canOutput(result)) {

                int target = Math.max(1, Math.round(recipe.smeltTime()));
                if (be.maxProgress != target) {
                    be.maxProgress = target;
                    saveDirty = true;
                }

                if (be.progress >= be.maxProgress) {
                        be.craft(recipe, input, result);
                        be.progress = 0;
                        itemsDirty = true;
                }
            }
        }

        // No fuel, or nothing valid in the slots: unwind rather than snap to zero.
        if (!working && be.progress > 0) {
            be.progress = Math.max(0, be.progress - 2);
            saveDirty = true;
        }

        // One packet when a craft starts and one when it stops.
        if (be.crafting != working) {
            be.crafting = working;
            saveDirty = true;
            itemsDirty = true;
        }

        if (saveDirty) be.setChanged();
        if (itemsDirty) be.sync();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, MysticWheelBlockEntity be) {
        boolean firstTick = !be.clientTicked;
        be.clientTicked = true;

        if (be.crafting) {
            if (firstTick) {
                be.craftingTicks = ACTIVATE_TICKS;
                MysticWheelSoundInstance.playLoop(be);
                be.loopTimer = LOOP_TICKS;
            } else {
                be.craftingTicks++;
                if (be.craftingTicks == 1) {
                    MysticWheelSoundInstance.playActivate(be);
                } else if (be.craftingTicks == ACTIVATE_TICKS) {
                    MysticWheelSoundInstance.playLoop(be);
                    be.loopTimer = LOOP_TICKS;
                } else if (be.craftingTicks > ACTIVATE_TICKS && --be.loopTimer <= 0) {
                    MysticWheelSoundInstance.playLoop(be);
                    be.loopTimer = LOOP_TICKS;
                }
            }
        } else {
            be.craftingTicks = 0;
            be.loopTimer = 0;
        }

        double cx = pos.getX() + 0.5;
        double cz = pos.getZ() + 0.5;

        if (!be.crafting) return;

        RandomSource random = level.random;
        level.addParticle(ParticleTypes.ENCHANT,
                cx, pos.getY() + 3, cz,
                (random.nextDouble() - 0.5) * 0.9,
                5 - 3,
                (random.nextDouble() - 0.5) * 0.9);
    }

    public MysticWheelRecipe.Input createRecipeInput() {
        return new MysticWheelRecipe.Input(List.of(
                items.getStackInSlot(NORTH),
                items.getStackInSlot(NORTH_EAST),
                items.getStackInSlot(EAST)));
    }

    private boolean canOutput(ItemStack result) {
        ItemStack out = items.getStackInSlot(OUTPUT);
        if (out.isEmpty()) return true;
        if (!ItemStack.isSameItemSameComponents(out, result)) return false;
        return out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void craft(MysticWheelRecipe recipe, MysticWheelRecipe.Input input, ItemStack result) {
        int[] assignment = recipe.findAssignment(input);
        if (assignment == null) return;

        for (int i = 0; i < assignment.length; i++) {
            ItemStack stack = items.getStackInSlot(assignment[i]);
            int count = recipe.countFor(i);

            stack.shrink(count);
        }

        ItemStack out = items.getStackInSlot(OUTPUT);
        if (out.isEmpty()) {
            items.setStackInSlot(OUTPUT, result.copy());
        } else {
            out.grow(result.getCount());
        }

        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_USE,
                    SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        if (pkt.getTag() != null) {
            handleUpdateTag(pkt.getTag(), registries);
        }
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer inv = new SimpleContainer(items.getSlots());
        for (int i = 0; i < items.getSlots(); i++) {
            inv.setItem(i, items.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, inv);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, this::deployAnimController));
    }

    protected <E extends MysticWheelBlockEntity> PlayState deployAnimController(final AnimationState<E> state) {
        return state.setAndContinue(DEPLOY_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
