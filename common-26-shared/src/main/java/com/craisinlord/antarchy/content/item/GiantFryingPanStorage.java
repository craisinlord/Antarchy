package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public final class GiantFryingPanStorage implements Container {
    public static final int SLOT_COUNT = 9;
    public static final int MAX_STACK = 64;
    private static final String SLOTS = "antarchy.giant_frying_pan_slots";
    private static final String SLOT = "Slot";
    private static final String ITEM = "Item";
    private static final String START = "Start";
    private static final Cache<CustomData, Long> EARLIEST_START = CacheBuilder.newBuilder().weakKeys().build();
    private final Player player;
    private final int panSlot;
    private final ItemStack fixedPan;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final long[] startTimes = new long[SLOT_COUNT];
    private final ItemStack[] startItems = new ItemStack[SLOT_COUNT];
    private CustomData loadedFrom;
    private ItemStack loadedPan = ItemStack.EMPTY;

    public GiantFryingPanStorage(ItemStack pan, Player player) {
        this.player = player;
        this.panSlot = -1;
        this.fixedPan = pan;
        this.reloadIfChanged();
    }

    public GiantFryingPanStorage(Player player, int panSlot) {
        this.player = player;
        this.panSlot = panSlot;
        this.fixedPan = null;
        this.reloadIfChanged();
    }

    public ItemStack pan() {
        if (this.fixedPan != null) {
            return this.fixedPan;
        }
        if (this.panSlot < 0 || this.panSlot >= this.player.getInventory().getContainerSize()) {
            return ItemStack.EMPTY;
        }
        return this.player.getInventory().getItem(this.panSlot);
    }

    public int panSlot() {
        return this.panSlot;
    }

    public boolean hasPan() {
        return this.pan().getItem() instanceof GiantFryingPanItem;
    }

    public static int findPanSlot(Player player) {
        if (player.getMainHandItem().getItem() instanceof GiantFryingPanItem) {
            return player.getInventory().getSelectedSlot();
        }
        if (player.getOffhandItem().getItem() instanceof GiantFryingPanItem) {
            return 40;
        }
        for (int i = 0; i < player.getInventory().getNonEquipmentItems().size(); i++) {
            if (player.getInventory().getNonEquipmentItems().get(i).getItem() instanceof GiantFryingPanItem) {
                return i;
            }
        }
        return -1;
    }

    public static void tick(Player player, ItemStack pan, Level level) {
        if (!(level instanceof ServerLevel serverLevel) || !(pan.getItem() instanceof GiantFryingPanItem)) {
            return;
        }
        CustomData data = pan.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        long now = level.getGameTime();
        Long earliest = EARLIEST_START.getIfPresent(data);
        if (earliest != null && now - earliest < cookTime()) {
            return;
        }
        GiantFryingPanStorage storage = new GiantFryingPanStorage(pan, player);
        if (earliest == null) {
            EARLIEST_START.put(data, storage.earliestStart());
        }
        if (storage.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack input = storage.items.get(slot);
            if (input.isEmpty() || now - storage.startTimes[slot] < cookTime()) {
                continue;
            }
            Optional<RecipeHolder<CampfireCookingRecipe>> recipe = serverLevel.recipeAccess().getRecipeFor(
                    RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(input), serverLevel);
            if (recipe.isEmpty()) {
                continue;
            }
            ItemStack cooked = recipe.get().value().assemble(new SingleRecipeInput(input));
            input.shrink(1);
            storage.startTimes[slot] = now;
            changed = true;
            if (!cooked.isEmpty()) {
                ItemEntity output = new ItemEntity(level, player.getX(), player.getY() + 1.2D, player.getZ(), cooked);
                output.setDeltaMovement(player.getLookAngle().scale(0.35D).add(0.0D, 0.2D, 0.0D));
                output.setPickUpDelay(10);
                level.addFreshEntity(output);
            }
        }
        if (changed) storage.setChanged();
    }

    private long earliestStart() {
        long earliest = Long.MAX_VALUE;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (!this.items.get(slot).isEmpty()) {
                earliest = Math.min(earliest, this.startTimes[slot]);
            }
        }
        return earliest;
    }

    public static boolean isCampfireInput(Player player, ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof GiantFryingPanItem) {
            return false;
        }
        Level level = player.level();
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.recipeAccess().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(stack), serverLevel).isPresent();
        }
        return level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(stack);
    }

    public boolean insertOne(ItemStack food) {
        if (!isCampfireInput(this.player, food)) {
            return false;
        }
        this.reloadIfChanged();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack existing = this.items.get(slot);
            if (canMergeInto(existing, food)) {
                existing.grow(1);
                food.shrink(1);
                this.setChanged();
                return true;
            }
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (this.items.get(slot).isEmpty()) {
                this.setItem(slot, food.split(1));
                return true;
            }
        }
        return false;
    }

    public boolean hasSpace(ItemStack food) {
        this.reloadIfChanged();
        for (ItemStack stack : this.items) {
            if (stack.isEmpty() || canMergeInto(stack, food)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canMergeInto(ItemStack existing, ItemStack food) {
        return !existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, food)
                && existing.getCount() < Math.min(MAX_STACK, existing.getMaxStackSize());
    }

    public static int cookTime() {
        return Math.max(1, AntarchySettings.giantFryingPanCookTimeTicks());
    }

    public float cookProgress(int slot) {
        this.reloadIfChanged();
        if (this.items.get(slot).isEmpty()) {
            return 0.0F;
        }
        long elapsed = this.player.level().getGameTime() - this.startTimes[slot];
        return Math.max(0.0F, Math.min(1.0F, elapsed / (float) cookTime()));
    }

    private void reloadIfChanged() {
        ItemStack pan = this.pan();
        CustomData data = pan.get(DataComponents.CUSTOM_DATA);
        if (pan == this.loadedPan && data == this.loadedFrom) {
            return;
        }
        this.loadedPan = pan;
        this.loadedFrom = data;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            this.items.set(slot, ItemStack.EMPTY);
            this.startTimes[slot] = 0L;
            this.startItems[slot] = null;
        }
        if (data == null) {
            return;
        }
        ListTag list = data.copyTag().getListOrEmpty(SLOTS);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompoundOrEmpty(i);
            int slot = tag.getIntOr(SLOT, 0);
            if (slot < 0 || slot >= SLOT_COUNT || tag.getCompound(ITEM).isEmpty()) {
                continue;
            }
            ItemStack stack = tag.read(ITEM, ItemStack.OPTIONAL_CODEC, this.player.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY);
            this.items.set(slot, stack);
            this.startTimes[slot] = tag.getLongOr(START, 0L);
            this.startItems[slot] = stack;
        }
    }

    private void refreshStartTimes() {
        long now = this.player.level().getGameTime();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.isEmpty()) {
                this.startItems[slot] = null;
                this.startTimes[slot] = 0L;
            } else if (this.startItems[slot] == null || !ItemStack.isSameItemSameComponents(this.startItems[slot], stack)) {
                this.startItems[slot] = stack;
                this.startTimes[slot] = now;
            }
        }
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        this.reloadIfChanged();
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        this.reloadIfChanged();
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        this.reloadIfChanged();
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = stack.split(amount);
        this.setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        this.reloadIfChanged();
        ItemStack result = this.items.get(slot);
        this.items.set(slot, ItemStack.EMPTY);
        this.setChanged();
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.reloadIfChanged();
        this.items.set(slot, stack);
        this.setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return MAX_STACK;
    }

    @Override
    public void setChanged() {
        ItemStack pan = this.pan();
        if (!(pan.getItem() instanceof GiantFryingPanItem)) {
            return;
        }
        this.refreshStartTimes();
        ListTag list = new ListTag();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            tag.putInt(SLOT, slot);
            tag.putLong(START, this.startTimes[slot]);
            tag.store(ITEM, ItemStack.CODEC, this.player.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack);
            list.add(tag);
        }
        CustomData.update(DataComponents.CUSTOM_DATA, pan, root -> {
            if (list.isEmpty()) root.remove(SLOTS);
            else root.put(SLOTS, list);
        });
        this.loadedPan = pan;
        this.loadedFrom = pan.get(DataComponents.CUSTOM_DATA);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && this.hasPan();
    }

    @Override
    public void clearContent() {
        this.reloadIfChanged();
        for (int slot = 0; slot < SLOT_COUNT; slot++) this.items.set(slot, ItemStack.EMPTY);
        this.setChanged();
    }
}
