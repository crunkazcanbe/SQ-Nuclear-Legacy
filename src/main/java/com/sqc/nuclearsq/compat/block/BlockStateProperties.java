package com.sqc.nuclearsq.compat.block;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.util.EnumFacing;

/** the 1.21 BlockStateProperties SQ Nuclear uses, as 1.12 properties */
public final class BlockStateProperties {
    private BlockStateProperties() {}
    public static final PropertyDirection HORIZONTAL_FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyDirection FACING_HOPPER = PropertyDirection.create("facing", f -> f != EnumFacing.UP);
    public static final PropertyEnum<EnumFacing.Axis> AXIS = PropertyEnum.create("axis", EnumFacing.Axis.class);
    public static final PropertyEnum<EnumFacing.Axis> HORIZONTAL_AXIS = PropertyEnum.create("axis", EnumFacing.Axis.class, EnumFacing.Axis.X, EnumFacing.Axis.Z);
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyBool LIT = PropertyBool.create("lit");
    public static final PropertyBool OPEN = PropertyBool.create("open");
    public static final PropertyBool ENABLED = PropertyBool.create("enabled");
    public static final PropertyBool TRIGGERED = PropertyBool.create("triggered");
    /** 1.12 has no waterlogging here: kept so states still declare it, always false */
    public static final PropertyBool WATERLOGGED = PropertyBool.create("waterlogged");
    public static final PropertyBool NORTH = PropertyBool.create("north"), SOUTH = PropertyBool.create("south"),
            EAST = PropertyBool.create("east"), WEST = PropertyBool.create("west"), UP = PropertyBool.create("up"), DOWN = PropertyBool.create("down");
    public static final PropertyBool ATTACHED = PropertyBool.create("attached");
    public static final PropertyBool HANGING = PropertyBool.create("hanging");
    public static final PropertyInteger POWER = PropertyInteger.create("power", 0, 15);
    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 15);
    public static final PropertyInteger LAYERS = PropertyInteger.create("layers", 1, 8);
    public static final PropertyInteger AGE_3 = PropertyInteger.create("age", 0, 3);
    public static final PropertyInteger ROTATION_16 = PropertyInteger.create("rotation", 0, 15);
    public static final PropertyEnum<AttachFace> ATTACH_FACE = PropertyEnum.create("face", AttachFace.class);
    public static final PropertyEnum<Half> HALF = PropertyEnum.create("half", Half.class);
    public static final PropertyEnum<DoubleBlockHalf> DOUBLE_BLOCK_HALF = PropertyEnum.create("half", DoubleBlockHalf.class);
    public enum DoubleBlockHalf implements net.minecraft.util.IStringSerializable {
        UPPER, LOWER;
        public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
        public DoubleBlockHalf getOtherHalf() { return this == UPPER ? LOWER : UPPER; }
    }

    public enum AttachFace implements net.minecraft.util.IStringSerializable {
        FLOOR, WALL, CEILING;
        public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public enum Half implements net.minecraft.util.IStringSerializable {
        TOP, BOTTOM;
        public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
}
