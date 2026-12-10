package com.sqc.nuclearsq.reactor;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.SectionPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;

public final class Cherenkov {
    private Cherenkov() {}

    public static final int MAX = 15, DEFAULT = 10;
    private static final int RANGE = 12;

    public interface Holder {
        int cherenkov();

        void setCherenkov(int world);

        boolean cherenkovCovers(BlockPos pos);
    }

    @Nullable
    public static TileEntity find(World world, BlockPos pos) {
        for (int cx = SectionPos.blockToSectionCoord(pos.getX() - RANGE); cx <= SectionPos.blockToSectionCoord(pos.getX() + RANGE); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(pos.getZ() - RANGE); cz <= SectionPos.blockToSectionCoord(pos.getZ() + RANGE); cz++) {
                if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cx, cz)) continue;
                for (TileEntity be : world.getChunk(cx, cz).getTileEntityMap().values()) {
                    if (be instanceof Holder h && com.sqc.nuclearsq.compat.M12.distManhattan(be.getPos(), pos) <= 3 * RANGE && h.cherenkovCovers(pos)) return be;
                }
            }
        }
        return null;
    }

    public static void apply(EntityPlayer player, BlockPos holderPos, int value) {
        World world = player.world;
        if (!world.isBlockLoaded(holderPos) || !(world.getTileEntity(holderPos) instanceof Holder h)) return;
        if (com.sqc.nuclearsq.compat.M12.distanceToSqr(player, com.sqc.nuclearsq.compat.M12.atCenterOf(holderPos)) > (RANGE + 6) * (RANGE + 6)) return;
        if (h instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity be && player instanceof net.minecraft.entity.player.EntityPlayerMP sp
                && !be.access().can(sp, be.owner(), com.sqc.nuclearsq.machine.MachineAccess.USE)) return;
        int n = MathHelper.clamp(value, 0, MAX);
        h.setCherenkov(n);
        showLevel(player, n);
    }

    public static void showLevel(EntityPlayer player, int n) {
        ITextComponent bar = new com.sqc.nuclearsq.compat.gui.SqText.Literal("|".repeat(n)).withStyle(TextFormatting.AQUA)
                .append(new com.sqc.nuclearsq.compat.gui.SqText.Literal("|".repeat(MAX - n)).withStyle(TextFormatting.DARK_GRAY));
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.cherenkov", n, MAX).append(" ").append(bar), true);
    }
}
