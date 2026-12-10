package com.sqc.nuclearsq.compat.block;

/** 1.21 ItemInteractionResult: PASS_TO_DEFAULT_BLOCK_INTERACTION falls through to useWithoutItem */
public enum ItemInteractionResult {
    SUCCESS, CONSUME, CONSUME_PARTIAL, PASS_TO_DEFAULT_BLOCK_INTERACTION, SKIP_DEFAULT_BLOCK_INTERACTION, FAIL;
    public static ItemInteractionResult sidedSuccess(boolean client) { return SUCCESS; }
    public boolean consumesAction() { return this == SUCCESS || this == CONSUME || this == CONSUME_PARTIAL; }
}
