package com.frnc.createvoid.block.entity;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 允许任意物品作为过滤器的 {@link FilteringBehaviour}。
 * <p>
 * Create 原版的过滤器槽把“可取回”限定在 {@link FilterItem} 上：普通物品作为
 * 过滤器时，替换/破坏方块会直接丢失。这里补齐两点：</p>
 * <ul>
 *   <li>替换过滤器时，把旧的过滤器（无论是不是 Create 过滤器）还回玩家背包；</li>
 *   <li>方块被破坏时，普通物品过滤器也以掉落物形式释放。</li>
 * </ul>
 * Create 过滤器仍由父类按原逻辑处理，不会重复掉落。
 */
public class CollectionBoxFilteringBehaviour extends FilteringBehaviour {

    public CollectionBoxFilteringBehaviour(SmartBlockEntity be, ValueBoxTransform slot) {
        super(be, slot);
    }

    @Override
    public void onShortInteract(Player player, InteractionHand hand, Direction side,
                                BlockHitResult hitResult) {
        Level level = getWorld();
        BlockPos pos = getPos();
        ItemStack itemInHand = player.getItemInHand(hand);
        ItemStack toApply = itemInHand.copy();

        if (!canShortInteract(toApply)) {
            return;
        }
        if (level.isClientSide) {
            return;
        }

        // 旧过滤器可能是普通物品，也必须归还
        ItemStack previous = getFilter(side);
        if (!previous.isEmpty() && (!player.isCreative() || !(previous.getItem() instanceof FilterItem))) {
            player.getInventory().placeItemBackInInventory(previous.copy());
        }

        // 过滤器只保存 1 个
        if (!toApply.isEmpty()) {
            toApply.setCount(1);
        }

        if (!setFilter(side, toApply)) {
            player.displayClientMessage(CreateLang.translateDirect("logistics.filter.invalid_item"), true);
            AllSoundEvents.DENY.playOnServer(player.level(), player.blockPosition(), 1, 1);
            return;
        }

        if (!player.isCreative() && !itemInHand.isEmpty()) {
            itemInHand.shrink(1);
        }

        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM,
                SoundSource.BLOCKS, 0.25F, 0.1F);
    }

    @Override
    public void destroy() {
        ItemStack filterStack = getFilter();
        if (!filterStack.isEmpty() && !(filterStack.getItem() instanceof FilterItem)) {
            Vec3 pos = VecHelper.getCenterOf(getPos());
            Level world = getWorld();
            world.addFreshEntity(new ItemEntity(world, pos.x, pos.y, pos.z, filterStack.copy()));
        }
        // Create 过滤器由父类按原逻辑掉落
        super.destroy();
    }
}
