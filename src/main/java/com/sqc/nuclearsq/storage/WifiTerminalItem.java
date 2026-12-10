package com.sqc.nuclearsq.storage;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.text.TextFormatting;
import com.sqc.nuclearsq.compat.GlobalPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.energy.ComponentEnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;

public class WifiTerminalItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public WifiTerminalItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props.stacksTo(1));
    }

    public static int capacity() {
        return WifiValues.terminal().capacity();
    }

    public static int energy(ItemStack stack) {
        return MathHelper.clamp(com.sqc.nuclearsq.compat.item.Components.getOrDefault(stack, ModDataComponents.STORED_ENERGY.get(), 0), 0, capacity());
    }

    public static int charge(ItemStack stack, int fe) {
        int add = Math.max(0, Math.min(fe, capacity() - energy(stack)));
        if (add > 0) com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.STORED_ENERGY.get(), energy(stack) + add);
        return add;
    }

    public static boolean drain(ItemStack stack, int fe) {
        int have = energy(stack);
        if (fe <= 0) return true;
        if (have < fe) return false;
        com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.STORED_ENERGY.get(), have - fe);
        return true;
    }

    public static IEnergyStorage storage(ItemStack stack) {
        return new ComponentEnergyStorage(stack, ModDataComponents.STORED_ENERGY.get(), capacity(), WifiValues.terminal().maxReceive(), 0);
    }

    @Nullable
    public static GlobalPos link(ItemStack stack) {
        return stack.getItem() instanceof WifiTerminalItem ? com.sqc.nuclearsq.compat.item.Components.get(stack, ModDataComponents.WIFI_LINK.get()) : null;
    }

    public static void setLink(ItemStack stack, @Nullable GlobalPos pos) {
        if (pos == null) com.sqc.nuclearsq.compat.item.Components.remove(stack, ModDataComponents.WIFI_LINK.get());
        else com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.WIFI_LINK.get(), pos);
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && player instanceof EntityPlayerMP sp) {
            if (sp.isSneaking()) {
                setLink(stack, null);
                sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.wifi.unlinked"), true);
            } else {
                WifiLink.open(sp, hand);
            }
        }
        return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * energy(stack) / capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3AB8FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.wifi.energy", StorageFormat.count(energy(stack)), StorageFormat.count(capacity()))
                .withStyle(TextFormatting.AQUA));
        GlobalPos link = link(stack);
        if (link == null) {
            lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.wifi.unlinked").withStyle(TextFormatting.GRAY));
        } else {
            lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.wifi.linked", link.pos().getX(), link.pos().getY(), link.pos().getZ(),
                    String.valueOf(link.dimension())).withStyle(TextFormatting.GRAY));
        }
    }

    /** 1.21 Capabilities.EnergyStorage.ITEM registration (StorageRegistry) on 1.12 */
    @Override
    public net.minecraftforge.common.capabilities.ICapabilityProvider initCapabilities(ItemStack stack, @Nullable net.minecraft.nbt.NBTTagCompound nbt) {
        return new net.minecraftforge.common.capabilities.ICapabilityProvider() {
            @Override public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> cap, @Nullable net.minecraft.util.EnumFacing f) { return cap == net.minecraftforge.energy.CapabilityEnergy.ENERGY; }
            @Override public <T> T getCapability(net.minecraftforge.common.capabilities.Capability<T> cap, @Nullable net.minecraft.util.EnumFacing f) {
                return cap == net.minecraftforge.energy.CapabilityEnergy.ENERGY ? net.minecraftforge.energy.CapabilityEnergy.ENERGY.cast(storage(stack)) : null;
            }
        };
    }
}
