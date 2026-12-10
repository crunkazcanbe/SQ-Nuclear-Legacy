package com.sqc.nuclearsq.machine.big.client;

import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.RenderType;
import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Original: records a machine's static GeckoLib geometry once into vertex buffers and replays them (only animated bones are
 * drawn live). TODO(1.12): that VBO cache is a pure performance path and is not ported yet - active() is false, so every
 * renderer takes the original's plain GeckoLib path (same picture, more CPU). Translated original: tools/setaside/chunkbaking/.
 */
public final class BakedMachines {
    private BakedMachines() {}

    public interface Painter {
        void paint(PoseStack pose, MultiBufferSource buffers);
    }

    public static boolean active() { return false; }

    static boolean eligible(BigMachineBlockEntity be) {
        return be.machine() != BigMachine.CONTAINMENT && be.machine() != BigMachine.CONTROL_ROD_DRIVE;
    }

    public static void reapply() {}

    public static final class Dyn {
        public void hideDynamic() {}
        void hideStatic() {}
        public void showOnlyDynamic() {}
        public void reset() {}
        public boolean any() { return false; }
    }

    public static Dyn dyn(Object m, Object model, ResourceLocation animations) { return null; }

    public static boolean draw(World world, BlockPos pos, int rot, Object kind, PoseStack pose, MultiBufferSource buffers, int light,
                               RenderType glow, Painter painter) { return false; }
    public static boolean draw(World world, BlockPos pos, int rot, Object kind, PoseStack pose, MultiBufferSource buffers, int light,
                               RenderType glow, Painter painter, boolean glowOnly) { return false; }
    public static boolean draw(World world, BlockPos pos, int rot, Object kind, PoseStack pose, MultiBufferSource buffers, int light,
                               RenderType glow, Painter painter, boolean glowOnly, long variant) { return false; }

    public static void clear() {}
    public static void clearAll() {}
}
