package com.sqc.nuclearsq.data.client;

import com.sqc.nuclearsq.compat.render.RenderType;

/** net scanner overlay lines: 2.5 px, translucent, no culling, drawn through blocks */
public final class NetScanRenderTypes {
    private NetScanRenderTypes() {}

    public static final RenderType LINES = RenderType.linesNoDepth("nuclearsq_net_scan_lines", 2.5F);
}
