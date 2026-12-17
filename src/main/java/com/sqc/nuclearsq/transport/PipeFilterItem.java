package com.sqc.nuclearsq.transport;

import java.util.List;

import com.sqc.nuclearsq.compat.block.TooltipContext;
import com.sqc.nuclearsq.compat.gui.SqText;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

/** SQ-Nuclear 0.99.8 pipe filter: a 9-item whitelist cartridge for one side of an item pipe. */
public class PipeFilterItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public static final int SLOTS = 9;

    public PipeFilterItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    public static NonNullList<ItemStack> list(ItemStack filter) {
        NonNullList<ItemStack> out = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        NBTTagCompound tag = filter.getTagCompound();
        if (tag == null) return out;
        NBTTagList l = tag.getTagList("Filter", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            int slot = e.getByte("Slot");
            if (slot >= 0 && slot < SLOTS) out.set(slot, new ItemStack(e));
        }
        return out;
    }

    public static void store(ItemStack filter, List<ItemStack> items) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) continue;
            NBTTagCompound e = items.get(i).writeToNBT(new NBTTagCompound());
            e.setByte("Slot", (byte) i);
            l.appendTag(e);
        }
        if (l.tagCount() > 0) {
            if (!filter.hasTagCompound()) filter.setTagCompound(new NBTTagCompound());
            filter.getTagCompound().setTag("Filter", l);
        } else if (filter.hasTagCompound()) {
            filter.getTagCompound().removeTag("Filter");
            if (filter.getTagCompound().isEmpty()) filter.setTagCompound(null);
        }
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player instanceof EntityPlayerMP sp) {
            com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, new com.sqc.nuclearsq.compat.menu.SimpleMenuProvider(
                    (id, inv, p) -> new PipeFilterMenu(id, inv, hand), new SqText.Translatable("item.nuclearsq.pipe_filter_sqc.name")),
                    (java.util.function.Consumer<net.minecraft.network.PacketBuffer>) buf -> buf.writeBoolean(hand == EnumHand.OFF_HAND));
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    /** right-click an item pipe side with the filter: fit it (the old one comes back) */
    static boolean install(ItemStack stack, World world, ConduitBlockEntity be, EnumFacing d, EntityPlayer player) {
        ItemStack old = be.setFilter(d, stack);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        if (!old.isEmpty()) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(player, old);
        player.sendStatusMessage(new SqText.Translatable("message.nuclearsq.pipe_filter.set", new SqText.Translatable("direction.nuclearsq." + d.getName())), true);
        return true;
    }

    /** shift + right-click with an empty hand takes the filter off that side */
    static boolean remove(ConduitBlockEntity be, EnumFacing d, EntityPlayer player) {
        if (be.filter(d).isEmpty()) return false;
        net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(player, be.setFilter(d, ItemStack.EMPTY));
        player.sendStatusMessage(new SqText.Translatable("message.nuclearsq.pipe_filter.removed", new SqText.Translatable("direction.nuclearsq." + d.getName())), true);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        StringBuilder names = new StringBuilder();
        for (ItemStack s : list(stack)) {
            if (s.isEmpty()) continue;
            if (names.length() > 0) names.append(", ");
            names.append(s.getDisplayName());
        }
        tip.add((names.length() == 0 ? new SqText.Translatable("tooltip.nuclearsq.pipe_filter.empty")
                : new SqText.Translatable("tooltip.nuclearsq.pipe_filter.items", names.toString())).withStyle(TextFormatting.GRAY));
        tip.add(new SqText.Translatable("item.nuclearsq.pipe_filter_sqc.info").withStyle(TextFormatting.DARK_GRAY));
    }
}
