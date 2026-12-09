package com.frnc.createvoid.block.entity;

import com.frnc.createvoid.config.CollectionBoxConfig;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import net.createmod.catnip.data.Iterate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 收集箱方块实体。
 *
 * <h3>行为</h3>
 * <ul>
 *   <li>需要旋转动力：{@code getSpeed() == 0}（未接动力或过载）时不收集；</li>
 *   <li>收集半径随转速线性增长，在配置的上下限之间取值；</li>
 *   <li>27 格内部缓存只能由收集箱自己写入，外部物品能力是只出不进的；</li>
 *   <li>缓存中的物品会定时转移到六个相邻的容器；</li>
 *   <li>Create 过滤器决定哪些地面掉落物可以被吸入。</li>
 * </ul>
 *
 * <h3>为什么外部能力只读</h3>
 * <p>
 * 内部使用普通的 {@link ItemStackHandler}，但对外返回一个包装：{@code insertItem}
 * 原样退回、{@code isItemValid} 恒为 false，只有 {@code extractItem} 放行。
 * 这样漏斗、管道和玩家都无法主动塞入物品，符合「临时缓存只能输出」的设定；
 * 收集箱自己的 {@link #collectItems()} 直接操作内部 handler，不受此限制。
 * </p>
 */
public class CollectionBoxBlockEntity extends KineticBlockEntity {

    /** 内部缓存格数。 */
    public static final int SLOT_COUNT = 27;

    /** 内容物变化后最多每 4 tick 同步一次，避免管道高频抽取时每 tick 发包。 */
    private static final int SYNC_INTERVAL = 4;

    /** 护目镜内容物提示最多列出的物品行数。 */
    private static final int MAX_TOOLTIP_LINES = 8;

    /** 内部光点从熄灭到完全亮起所需的时间（tick）。 */
    private static final int GLOW_RAMP_TICKS = 100;

    /** 内部同时存在的光点数量上限。 */
    private static final int MAX_GLOW_DOTS = 48;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncPending = true;
        }
    };

    private LazyOptional<IItemHandler> itemCapability;

    /**
     * 过滤器行为。
     * <p>注意：不能在字段上内联初始化。SmartBlockEntity 的构造函数会先调用
     * {@link #addBehaviours(List)}，父类构造完成后再执行子类字段初始化，
     * 内联初始化会把这里注册好的实例覆盖成 null。</p>
     */
    private FilteringBehaviour filter;

    private int collectionTimer;
    private int transferTimer;

    /** 内容物有变动、等待下一次节流同步（护目镜内容物提示依赖客户端数据）。 */
    private boolean syncPending;

    // ==================== 客户端装饰动画状态 ====================

    private boolean pyramidInitialized;
    private float pyramidYaw;
    private float pyramidTilt;
    private float pyramidRoll;
    private float pyramidYawSpeed;
    private float pyramidTiltSpeed;
    private float pyramidRollSpeed;
    private int glowTicks;
    private final List<GlowDot> glowDots = new ArrayList<>();

    public CollectionBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COLLECTION_BOX.get(), pos, state);
        itemCapability = LazyOptional.of(this::createExtractionHandler);
    }

    // ==================== 行为 ====================

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        filter = new FilteringBehaviour(this, new CollectionBoxFilterSlot())
                .withPredicate(stack -> stack.isEmpty() || stack.getItem() instanceof FilterItem);
        behaviours.add(filter);
    }

    // ==================== 每 tick 逻辑 ====================

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            tickClientEffects();
            return;
        }

        flushSync();

        // 转移不依赖动力：断电后缓存里的物品仍应继续送出
        int transferInterval = Math.max(1, CollectionBoxConfig.TRANSFER_INTERVAL.get());
        if (++transferTimer >= transferInterval) {
            transferTimer = 0;
            transferItems();
        }

        // getSpeed() 在过载时返回 0，因此过载自然停止收集
        if (getSpeed() == 0) {
            return;
        }
        int collectionInterval = Math.max(1, CollectionBoxConfig.COLLECTION_INTERVAL.get());
        if (++collectionTimer >= collectionInterval) {
            collectionTimer = 0;
            collectItems();
        }
    }

    // ==================== 客户端装饰动画 ====================

    /**
     * 客户端：按当前 RPM 推进三棱锥旋转，并推进内部光点的亮起/熄灭进度。
     */
    private void tickClientEffects() {
        ensurePyramidInitialized();

        float factor = getPyramidSpeedFactor();
        pyramidYaw = (pyramidYaw + pyramidYawSpeed * factor) % 360.0F;
        pyramidTilt = (pyramidTilt + pyramidTiltSpeed * factor) % 360.0F;
        pyramidRoll = (pyramidRoll + pyramidRollSpeed * factor) % 360.0F;

        float rpm = Math.abs(getSpeed());
        if (rpm > 0) {
            glowTicks = Math.min(GLOW_RAMP_TICKS, glowTicks + 1);
        } else {
            glowTicks = Math.max(0, glowTicks - 4);
        }

        // 光点随机出现、随机消失；位置也是随机的。
        Iterator<GlowDot> iterator = glowDots.iterator();
        while (iterator.hasNext()) {
            GlowDot dot = iterator.next();
            if (++dot.age >= dot.lifetime) {
                iterator.remove();
            }
        }
        if (glowTicks <= 0) {
            return;
        }

        float activity = glowTicks / (float) GLOW_RAMP_TICKS;
        float speedFactor = Math.min(1.0F, rpm / 128.0F);
        int target = (int) (MAX_GLOW_DOTS * activity * (0.35F + 0.65F * speedFactor));
        int toSpawn = Math.min(Math.max(0, target - glowDots.size()), 3);
        for (int i = 0; i < toSpawn; i++) {
            float x = 0.15F + level.random.nextFloat() * 0.7F;
            float y = 0.15F + level.random.nextFloat() * 0.7F;
            float z = 0.15F + level.random.nextFloat() * 0.7F;
            float size = 0.035F + level.random.nextFloat() * 0.035F;
            int lifetime = 30 + level.random.nextInt(70);
            glowDots.add(new GlowDot(x, y, z, size, lifetime));
        }
    }

    private void ensurePyramidInitialized() {
        if (pyramidInitialized) {
            return;
        }
        long seed = worldPosition.asLong();
        pyramidYaw = ((seed >>> 32) & 0xFF) / 255F * 360F;
        pyramidTilt = ((seed >>> 40) & 0xFF) / 255F * 360F;
        pyramidRoll = ((seed >>> 48) & 0xFF) / 255F * 360F;
        pyramidYawSpeed = 0.4F + ((seed >>> 8) & 0xFF) / 255F * 0.8F;
        pyramidTiltSpeed = 0.2F + ((seed >>> 16) & 0xFF) / 255F * 0.6F;
        pyramidRollSpeed = 0.15F + ((seed >>> 24) & 0xFF) / 255F * 0.5F;
        pyramidInitialized = true;
    }

    /** 64 RPM 时为 1 倍基础角速度；转速越高，三棱锥旋转越快。 */
    private float getPyramidSpeedFactor() {
        return Math.abs(getSpeed()) / 64.0F;
    }

    public float getPyramidYaw(float partialTicks) {
        ensurePyramidInitialized();
        return pyramidYaw + pyramidYawSpeed * getPyramidSpeedFactor() * partialTicks;
    }

    public float getPyramidTilt(float partialTicks) {
        ensurePyramidInitialized();
        return pyramidTilt + pyramidTiltSpeed * getPyramidSpeedFactor() * partialTicks;
    }

    public float getPyramidRoll(float partialTicks) {
        ensurePyramidInitialized();
        return pyramidRoll + pyramidRollSpeed * getPyramidSpeedFactor() * partialTicks;
    }

    /** 客户端渲染用：当前存在的光点列表。 */
    public List<GlowDot> getGlowDots() {
        return glowDots;
    }

    /** 一个随机位置、随机寿命的内部光点。 */
    public static final class GlowDot {
        public final float x;
        public final float y;
        public final float z;
        public final float size;
        public final int lifetime;
        public int age;

        private GlowDot(float x, float y, float z, float size, int lifetime) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.lifetime = lifetime;
        }

        /** 淡入淡出后的可见度。 */
        public float getAlpha() {
            int fade = Math.max(1, Math.min(12, lifetime / 4));
            float fadeIn = Math.min(1.0F, age / (float) fade);
            float fadeOut = Math.min(1.0F, (lifetime - age) / (float) fade);
            return Math.min(fadeIn, fadeOut);
        }
    }

    // ==================== 收集 ====================

    /**
     * 当前转速下的收集正方体边长（格）。
     * <p>转速 &gt; 0 时从 minRange 线性增长，到 speedForMaxRange 封顶 maxRange。
     * 收集区域是以方块中心为中心、边长为该值的正方体。</p>
     */
    public double getCollectionSideLength() {
        float speed = Math.abs(getSpeed());
        if (speed <= 0) {
            return 0;
        }
        double min = Math.max(0, CollectionBoxConfig.MIN_RANGE.get());
        double max = Math.max(min, CollectionBoxConfig.MAX_RANGE.get());
        double maxSpeed = Math.max(1, CollectionBoxConfig.SPEED_FOR_MAX_RANGE.get());
        double progress = Math.min(1.0D, speed / maxSpeed);
        return min + (max - min) * progress;
    }

    private void collectItems() {
        double side = getCollectionSideLength();
        if (side <= 0) {
            return;
        }

        // 以方块中心为中心的正方体，边长 = side
        Vec3 center = Vec3.atCenterOf(worldPosition);
        double half = side / 2.0D;
        AABB area = new AABB(center, center).inflate(half);
        int budget = Math.max(1, CollectionBoxConfig.MAX_ITEMS_PER_CYCLE.get());

        for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (budget <= 0) {
                break;
            }
            if (itemEntity.isRemoved() || !itemEntity.isAlive()) {
                continue;
            }

            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty() || (filter != null && !filter.test(stack))) {
                continue;
            }

            ItemStack toInsert = stack.copy();
            if (toInsert.getCount() > budget) {
                toInsert.setCount(budget);
            }
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, toInsert, false);
            int moved = toInsert.getCount() - remainder.getCount();
            if (moved <= 0) {
                continue;
            }
            budget -= moved;

            ItemStack remaining = stack.copy();
            remaining.shrink(moved);
            if (remaining.isEmpty()) {
                itemEntity.discard();
            } else {
                itemEntity.setItem(remaining);
            }
        }
    }

    // ==================== 转移到相邻容器 ====================

    private void transferItems() {
        if (isInventoryEmpty()) {
            return;
        }

        int budget = Math.max(1, CollectionBoxConfig.MAX_ITEMS_PER_CYCLE.get());
        for (Direction side : Iterate.directions) {
            if (budget <= 0 || isInventoryEmpty()) {
                break;
            }

            BlockEntity neighbour = level.getBlockEntity(worldPosition.relative(side));
            if (neighbour == null || neighbour == this) {
                continue;
            }

            IItemHandler target = neighbour
                    .getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite())
                    .orElse(null);
            if (target == null && neighbour instanceof Container container) {
                target = new InvWrapper(container);
            }
            if (target == null || target == inventory) {
                continue;
            }

            budget -= moveTo(target, budget);
        }
    }

    /**
     * 把缓存里的物品尽可能塞进目标容器。
     *
     * @return 实际转移的物品数量
     */
    private int moveTo(IItemHandler target, int budget) {
        int movedTotal = 0;
        for (int slot = 0; slot < inventory.getSlots() && budget > 0; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }

            ItemStack toInsert = stack.copy();
            if (toInsert.getCount() > budget) {
                toInsert.setCount(budget);
            }
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, toInsert, false);
            int moved = toInsert.getCount() - remainder.getCount();
            if (moved <= 0) {
                continue;
            }

            inventory.extractItem(slot, moved, false);
            movedTotal += moved;
            budget -= moved;
        }
        return movedTotal;
    }

    private boolean isInventoryEmpty() {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ==================== 只出不进的能力 ====================

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (isItemHandlerCap(cap)) {
            return itemCapability.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        itemCapability.invalidate();
    }

    /**
     * 渲染包围盒向四周扩半格：顶部过滤虚影可能略微伸出方块，
     * 这样在视锥边缘也不会被提前裁掉。
     */
    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(0.5D);
    }

    private IItemHandler createExtractionHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return inventory.getSlots();
            }

            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                if (slot < 0 || slot >= inventory.getSlots()) {
                    return ItemStack.EMPTY;
                }
                return inventory.getStackInSlot(slot);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                // 外部禁止输入
                return stack;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot < 0 || slot >= inventory.getSlots() || amount <= 0) {
                    return ItemStack.EMPTY;
                }
                return inventory.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return inventory.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return false;
            }
        };
    }

    // ==================== 数据同步 / 持久化 / 掉落 ====================

    /**
     * 内容物变化后节流同步一次，保证护目镜能读到客户端的物品列表。
     * <p>27 格缓存的变化可能来自收集、相邻容器转移或管道抽取，统一在这里节流发包。</p>
     */
    private void flushSync() {
        if (!syncPending || level == null || level.isClientSide) {
            return;
        }
        if (level.getGameTime() % SYNC_INTERVAL != 0L) {
            return;
        }
        syncPending = false;
        sendData();
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        // 客户端需要缓存内容来显示护目镜里的“内容物”列表
        tag.put("Inventory", inventory.serializeNBT());
        super.write(tag, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        super.read(tag, clientPacket);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !level.isClientSide) {
            ItemHelper.dropContents(level, worldPosition, inventory);
        }
    }

    // ==================== 护目镜 ====================

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        // 保留 Create 的应力统计
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        tooltip.add(Component.literal("    ").append(
                Component.translatable("gui.create_void.collection_box.title")
                        .withStyle(ChatFormatting.WHITE)));

        tooltip.add(Component.literal("    ").append(
                Component.translatable("gui.create_void.collection_box.range",
                                String.format(Locale.ROOT, "%.1f", getCollectionSideLength()))
                        .withStyle(ChatFormatting.AQUA)));

        if (getSpeed() == 0) {
            String key = isOverStressed()
                    ? "gui.create_void.collection_box.overstressed"
                    : "gui.create_void.collection_box.no_power";
            tooltip.add(Component.literal("    ").append(
                    Component.translatable(key).withStyle(ChatFormatting.RED)));
        } else {
            tooltip.add(Component.literal("    ").append(
                    Component.translatable("gui.create_void.collection_box.speed",
                                    String.format(Locale.ROOT, "%.0f", Math.abs(getSpeed())))
                            .withStyle(ChatFormatting.GRAY)));
        }

        if (filter != null) {
            ItemStack filterStack = filter.getFilter();
            if (!filterStack.isEmpty()) {
                tooltip.add(Component.literal("    ").append(
                        Component.translatable("gui.create_void.collection_box.filter",
                                        filterStack.getHoverName())
                                .withStyle(ChatFormatting.GRAY)));
            }
        }

        List<Map.Entry<Item, Integer>> contents = getContentsForTooltip();
        if (contents.isEmpty()) {
            tooltip.add(Component.literal("    ").append(
                    Component.translatable("gui.create_void.collection_box.contents_label")
                            .withStyle(ChatFormatting.GRAY)));
            tooltip.add(Component.literal("    ").append(
                    Component.translatable("gui.create_void.collection_box.empty")
                            .withStyle(ChatFormatting.GRAY)));
        } else {
            tooltip.add(Component.literal("    ").append(
                    Component.translatable("gui.create_void.collection_box.contents", contents.size())
                            .withStyle(ChatFormatting.GRAY)));

            int shown = 0;
            for (Map.Entry<Item, Integer> entry : contents) {
                if (shown >= MAX_TOOLTIP_LINES) {
                    tooltip.add(Component.literal("    ").append(
                            Component.translatable("gui.create_void.collection_box.more",
                                            contents.size() - shown)
                                    .withStyle(ChatFormatting.DARK_GRAY)));
                    break;
                }
                tooltip.add(Component.literal("    ")
                        .append(new ItemStack(entry.getKey()).getHoverName().copy()
                                .withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" × " + entry.getValue())
                                .withStyle(ChatFormatting.GOLD)));
                shown++;
            }
        }
        return true;
    }

    /** 护目镜用：按物品 ID 汇总 27 格缓存（与实体万象的提示风格一致）。 */
    private List<Map.Entry<Item, Integer>> getContentsForTooltip() {
        Map<Item, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        return new ArrayList<>(counts.entrySet());
    }
}
