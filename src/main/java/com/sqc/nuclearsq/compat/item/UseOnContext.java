package com.sqc.nuclearsq.compat.item;

import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 1.21 UseOnContext built from Item.onItemUse arguments (shares BlockPlaceContext's accessors) */
public class UseOnContext extends BlockPlaceContext {
    public UseOnContext(World w, BlockPos pos, EnumFacing face, float hx, float hy, float hz, EntityPlayer player, EnumHand hand) {
        super(w, pos, face, hx, hy, hz, player, hand);
    }
    public net.minecraft.item.ItemStack getHeldItem() { return getItemInHand(); }
}
