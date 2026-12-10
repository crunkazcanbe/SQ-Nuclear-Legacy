package com.sqc.nuclearsq.transport;

import net.minecraft.block.properties.PropertyInteger;

public class LargePowerMastBlock extends PowerMastBlock {
    public static final int HEIGHT = 24, SPAN = 4 * GridNode.MAX_SPAN;
    public static final PropertyInteger PART = PropertyInteger.create("part", 0, HEIGHT - 1);

    public LargePowerMastBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Override public PropertyInteger part() { return PART; }
    @Override public int height() { return HEIGHT; }
    @Override protected double scale() { return 2; }
    @Override public int span() { return SPAN; }
}
