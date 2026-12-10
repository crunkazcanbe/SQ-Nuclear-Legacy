package com.sqc.nuclearsq.progression;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.attach.AttachmentType;
import com.sqc.nuclearsq.compat.net.PacketDistributor;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.NeoForgeRegistries;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class Discovered {
    private Discovered() {}

    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NuclearSQ.MODID);

    private static final Codec<Set<String>> CODEC = Codec.STRING.listOf().xmap(LinkedHashSet::new, List::copyOf);

    public static final Supplier<AttachmentType<Set<String>>> ITEMS = TYPES.register("discovered_items",
            () -> AttachmentType.<Set<String>>builder(() -> new LinkedHashSet<>()).serialize(CODEC).copyOnDeath().build());

    private static volatile Set<String> client = Set.of();

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    public static boolean known(String path) {
        return client.contains(path);
    }

    public static boolean known(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(NuclearSQ.MODID) && known(id.getPath());
    }

    public static boolean known(EntityPlayerMP p, String path) {
        return com.sqc.nuclearsq.compat.attach.Attachments.get(p, ITEMS.get()).contains(path);
    }

    public static boolean scan(EntityPlayerMP p) {
        Set<String> seen = com.sqc.nuclearsq.compat.attach.Attachments.get(p, ITEMS.get());
        boolean added = false;
        InventoryPlayer inv = p.inventory;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack st = inv.getStackInSlot(i);
            if (st.isEmpty()) continue;
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(st.getItem());
            if (id.getNamespace().equals(NuclearSQ.MODID)) added |= seen.add(id.getPath());
        }
        if (added) {
            com.sqc.nuclearsq.compat.attach.Attachments.set(p, ITEMS.get(), seen);
            sync(p);
        }
        return added;
    }

    public static void sync(EntityPlayerMP p) {
        PacketDistributor.sendToPlayer(p, new Payload(new ArrayList<>(com.sqc.nuclearsq.compat.attach.Attachments.get(p, ITEMS.get()))));
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        if (e.player instanceof EntityPlayerMP sp && sp.ticksExisted % 20 == 7) scan(sp);
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP sp) sync(sp);
    }

    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP sp) sync(sp);
    }

    public record Payload(List<String> items) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "discovered_items"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Payload::items, Payload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void receive(Payload p) {
        client = Set.copyOf(p.items());
    }
}
