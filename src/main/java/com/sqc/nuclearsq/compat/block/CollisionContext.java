package com.sqc.nuclearsq.compat.block;

import net.minecraft.entity.Entity;

/** 1.21 CollisionContext: who is asking for the shape (null = no entity) */
public final class CollisionContext {
    private static final CollisionContext EMPTY = new CollisionContext(null);
    private final Entity entity;
    private CollisionContext(Entity e) { entity = e; }
    public static CollisionContext empty() { return EMPTY; }
    public static CollisionContext of(Entity e) { return e == null ? EMPTY : new CollisionContext(e); }
    public Entity getEntity() { return entity; }
    public boolean isHoldingItem(net.minecraft.item.Item item) {
        return entity instanceof net.minecraft.entity.EntityLivingBase l && l.getHeldItemMainhand().getItem() == item;
    }
    public boolean isDescending() { return entity != null && entity.isSneaking(); }
}
