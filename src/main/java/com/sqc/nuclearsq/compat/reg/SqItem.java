package com.sqc.nuclearsq.compat.reg;

import com.sqc.nuclearsq.compat.block.TooltipContext;
import com.sqc.nuclearsq.compat.item.UseOnContext;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** base for every ported item: takes the 1.21-style properties in its constructor */
public class SqItem extends Item {
    protected final ItemProps props;

    public SqItem(ItemProps p) {
        this.props = p;
        setMaxStackSize(p.stacksTo);
        if (p.durability > 0) setMaxDamage(p.durability);
        if (p.craftRemainder != null) setContainerItem(p.craftRemainder);
        setCreativeTab(com.sqc.nuclearsq.NuclearSQ.TAB);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return props.rarity; }

    // ---- 1.21 Item API -> 1.12 bridges (subclasses override the 1.21 names) ----
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {}
    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        List<ITextComponent> c = new ArrayList<>();
        appendHoverText(stack, new TooltipContext(world), c, flag);
        for (ITextComponent t : c) tooltip.add(t.getFormattedText());
    }
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) { return super.onItemRightClick(world, player, hand); }
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) { return use(world, player, hand); }
    public EnumActionResult useOn(UseOnContext ctx) { return EnumActionResult.PASS; }
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        return useOn(new UseOnContext(world, pos, face, hx, hy, hz, player, hand));
    }
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {}
    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) { inventoryTick(stack, world, entity, slot, selected); }
    public EnumAction getUseAnimation(ItemStack stack) { return EnumAction.NONE; }
    @Override public EnumAction getItemUseAction(ItemStack stack) { return getUseAnimation(stack); }
    public int getUseDuration(ItemStack stack, EntityLivingBase entity) { return 0; }
    @Override public int getMaxItemUseDuration(ItemStack stack) { return getUseDuration(stack, null); }
    public ItemStack finishUsingItem(ItemStack stack, World world, EntityLivingBase entity) { return stack; }
    @Override public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) { return finishUsingItem(stack, world, entity); }
    public void releaseUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) {}
    @Override public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) { releaseUsing(stack, world, entity, timeLeft); }
    public boolean isFoil(ItemStack stack) { return super.hasEffect(stack); }
    @Override public boolean hasEffect(ItemStack stack) { return isFoil(stack); }
    public boolean isBarVisible(ItemStack stack) { return super.showDurabilityBar(stack); }
    @Override public boolean showDurabilityBar(ItemStack stack) { return isBarVisible(stack); }
    public int getBarWidth(ItemStack stack) { return Math.round(13.0F - (float) super.getDurabilityForDisplay(stack) * 13.0F); }
    @Override public double getDurabilityForDisplay(ItemStack stack) { return 1.0 - getBarWidth(stack) / 13.0; }
    public int getBarColor(ItemStack stack) { return super.getRGBDurabilityForDisplay(stack); }
    @Override public int getRGBDurabilityForDisplay(ItemStack stack) { return getBarColor(stack); }
    public EnumActionResult interactLivingEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) { return EnumActionResult.PASS; }
    @Override public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        return interactLivingEntity(stack, player, target, hand) == EnumActionResult.SUCCESS;
    }
    public ITextComponent getName(ItemStack stack) { return new net.minecraft.util.text.TextComponentString(super.getItemStackDisplayName(stack)); }
    @Override public String getItemStackDisplayName(ItemStack stack) { return getName(stack).getFormattedText(); }
}
