package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.explosion.bomb.FallingBombEntity;
import com.sqc.nuclearsq.explosion.bomb.LargeNuclearBombBlock;
import com.sqc.nuclearsq.explosion.bomb.NuclearBombBlock;
import com.sqc.nuclearsq.explosion.bomb.NuclearBombBlockEntity;
import com.sqc.nuclearsq.explosion.bomb.TsarBombBlock;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.entity.EntityList;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import net.minecraft.item.EnumRarity;
import net.minecraft.block.SoundType;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.EnumPushReaction;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class BombRegistry {
    private BombRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NuclearSQ.MODID);
    public static final DeferredBlock<NuclearBombBlock> BOMB = BLOCKS.register("nuclear_bomb_sqc",
            () -> new NuclearBombBlock(BlockProps.of()
                    .mapColor(null)
                    .strength(5.0f, 1200.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .pushReaction(EnumPushReaction.NORMAL)));
    public static final DeferredItem<ItemBlock> BOMB_ITEM = ITEMS.registerSimpleBlockItem("nuclear_bomb_sqc", BOMB,
            new com.sqc.nuclearsq.compat.reg.ItemProps().stacksTo(1).rarity(EnumRarity.EPIC));

    public static final DeferredBlock<LargeNuclearBombBlock> LARGE_BOMB = BLOCKS.register("nuclear_bomb_large_sqc",
            () -> new LargeNuclearBombBlock(BlockProps.of()
                    .mapColor(null)
                    .strength(6.0f, 1200.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .pushReaction(EnumPushReaction.BLOCK)));
    public static final DeferredItem<ItemBlock> LARGE_BOMB_ITEM = ITEMS.registerSimpleBlockItem("nuclear_bomb_large_sqc", LARGE_BOMB,
            new com.sqc.nuclearsq.compat.reg.ItemProps().stacksTo(1).rarity(EnumRarity.EPIC));

    public static final DeferredBlock<TsarBombBlock> TSAR_BOMB = BLOCKS.register("nuclear_bomb_tsar_sqc",
            () -> new TsarBombBlock(BlockProps.of()
                    .mapColor(null)
                    .strength(8.0f, 1200.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .pushReaction(EnumPushReaction.BLOCK)));
    public static final DeferredItem<ItemBlock> TSAR_BOMB_ITEM = ITEMS.registerSimpleBlockItem("nuclear_bomb_tsar_sqc", TSAR_BOMB,
            new com.sqc.nuclearsq.compat.reg.ItemProps().stacksTo(1).rarity(EnumRarity.EPIC));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NuclearBombBlockEntity>> BOMB_BE =
            BLOCK_ENTITIES.register("nuclear_bomb",
                    () -> BlockEntityType.Builder.of(NuclearBombBlockEntity::new, BOMB.get(), LARGE_BOMB.get(), TSAR_BOMB.get()).build(null));

    // FALLING_BOMB entity: registered by explosion/bomb/BombEntities on 1.12

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
