package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.fluid.Fluids;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import com.sqc.nuclearsq.compat.item.UseOnContext;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceResult;

import com.sqc.nuclearsq.registry.CatalogRegistry;

public class DeconSprayerItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public static final int CHARGES = 32;
    public static final int RADIUS = 2;
    public static final float CLEAN_SV_H = RadiationValues.MAX_GROUND_SV_H;

    public DeconSprayerItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    public static int water(ItemStack st) {
        return st.getMaxDamage() - st.getItemDamage();
    }

    @Override
    public EnumActionResult useOn(UseOnContext ctx) {
        World world = ctx.getLevel();
        EntityPlayer player = ctx.getPlayer();
        ItemStack st = ctx.getHeldItem();
        if (refill(world, player, st)) return EnumActionResult.SUCCESS;
        if (!(world instanceof WorldServer sl)) return water(st) > 0 ? EnumActionResult.SUCCESS : EnumActionResult.FAIL;
        if (water(st) <= 0) {
            if (player != null) player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.empty"), true);
            return EnumActionResult.FAIL;
        }
        if (Contamination.isFixed(sl, ctx.getClickedPos())) {
            if (player != null) player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.source"), true);
            return EnumActionResult.FAIL;
        }
        if (player != null && !player.canPlayerEdit(ctx.getClickedPos(), ctx.getClickedFace(), st)) return EnumActionResult.FAIL;
        BlockPos c = ctx.getClickedPos().offset(ctx.getClickedFace());
        int cleaned = spray(sl, c);
        if (player == null || !player.capabilities.isCreativeMode) st.setItemDamage(st.getItemDamage() + 1);
        if (player != null) {
            player.sendStatusMessage(cleaned > 0
                    ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.cleaned", cleaned, water(st), CHARGES)
                    : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.clean", water(st), CHARGES), true);
        }
        return EnumActionResult.SUCCESS;
    }

    public static int spray(WorldServer sl, BlockPos c) {
        int n = Contamination.clean(sl, c, RADIUS, CLEAN_SV_H);
        for (BlockPos p : net.minecraft.util.math.BlockPos.getAllInBoxMutable(c.add(-RADIUS, -1, -RADIUS), c.add(RADIUS, 1, RADIUS))) {
            if (com.sqc.nuclearsq.compat.M12.is(sl.getBlockState(p), CatalogRegistry.FALLOUT.get())) {
                sl.setBlockToAir(p);
                n++;
            }
        }
        for (var ie : sl.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
                new net.minecraft.util.math.AxisAlignedBB(c).grow(RADIUS, 1, RADIUS))) {
            if (ItemContamination.get(ie.getItem()) > 0) {
                ItemStack clean = ie.getItem().copy();
                ItemContamination.set(clean, 0f);
                ie.setItem(clean);
                n++;
            }
        }
        com.sqc.nuclearsq.compat.Particles.send(sl, ParticleTypes.SPLASH, c.getX() + 0.5, c.getY() + 0.2, c.getZ() + 0.5, 40, RADIUS * 0.6, 0.1, RADIUS * 0.6, 0.1);
        com.sqc.nuclearsq.compat.Particles.send(sl, ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 0.3, c.getZ() + 0.5, 6, RADIUS * 0.5, 0.1, RADIUS * 0.5, 0.01);
        sl.playSound(null, c, net.minecraft.init.SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 0.6f, 1.3f);
        return n;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack st = player.getHeldItem(hand);
        if (refill(world, player, st)) return new ActionResult<>(EnumActionResult.SUCCESS, st);
        if (!player.isSneaking()) return new ActionResult<>(EnumActionResult.PASS, st);
        return sprayPlayer(world, player, player, st) ? new ActionResult<>(EnumActionResult.SUCCESS, st)
                : new ActionResult<>(EnumActionResult.PASS, st);
    }

    @Override
    public EnumActionResult interactLivingEntity(ItemStack st, EntityPlayer player, net.minecraft.entity.EntityLivingBase target, EnumHand hand) {
        if (!(target instanceof EntityPlayer other)) return EnumActionResult.PASS;
        return sprayPlayer(player.world, player, other, st) ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
    }

    private static boolean sprayPlayer(World world, EntityPlayer user, EntityPlayer target, ItemStack st) {
        if (water(st) <= 0) {
            if (!world.isRemote) user.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.empty"), true);
            return false;
        }
        if (!(world instanceof WorldServer sl)) return true;
        boolean washed = Contamination.sprayBody(target);
        if (!user.capabilities.isCreativeMode) st.setItemDamage(st.getItemDamage() + 1);
        com.sqc.nuclearsq.compat.Particles.send(sl, ParticleTypes.SPLASH, target.posX, target.posY + 1.0, target.posZ, 30, 0.3, 0.5, 0.3, 0.1);
        com.sqc.nuclearsq.compat.Particles.send(sl, ParticleTypes.CLOUD, target.posX, target.posY + 1.0, target.posZ, 4, 0.3, 0.4, 0.3, 0.01);
        sl.playSound(null, target.getPosition(), net.minecraft.init.SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 0.6f, 1.4f);
        user.sendStatusMessage(washed
                ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.body", RadiationManager.fmtRate(Contamination.body(target)), water(st), CHARGES)
                : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.sprayer.clean", water(st), CHARGES), true);
        return true;
    }

    private boolean refill(World world, EntityPlayer player, ItemStack st) {
        if (player == null || st.getItemDamage() == 0) return false;
        RayTraceResult hit = rayTrace(world, player, true);
        if (hit.typeOfHit != RayTraceResult.Type.BLOCK) return false;
        BlockPos p = ((RayTraceResult) hit).getBlockPos();
        if (!com.sqc.nuclearsq.compat.M12.isWaterSource(world, p)) return false;
        if (!world.isRemote) {
            st.setItemDamage(0);
            world.playSound(null, p, net.minecraft.init.SoundEvents.ITEM_BUCKET_FILL, SoundCategory.PLAYERS, 1f, 1f);
        }
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.sprayer.water", water(stack), CHARGES).withStyle(TextFormatting.AQUA));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.sprayer.use").withStyle(TextFormatting.GRAY));
    }
}
