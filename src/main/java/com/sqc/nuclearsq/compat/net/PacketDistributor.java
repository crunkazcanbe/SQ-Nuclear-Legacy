package com.sqc.nuclearsq.compat.net;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.IThreadListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** NeoForge PacketDistributor calls over a single 1.12 channel: [payload id][payload bytes] */
public final class PacketDistributor {
    private PacketDistributor() {}

    private record Entry<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, StreamCodec<? super PacketBuffer, T> codec,
                                                       BiConsumer<T, IPayloadContext> handler, boolean toClient, boolean toServer) {}
    private static final Map<String, Entry<?>> BY_ID = new HashMap<>();
    private static SimpleNetworkWrapper channel;

    static <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, StreamCodec<? super PacketBuffer, T> codec,
                                                          BiConsumer<T, IPayloadContext> handler, boolean toClient, boolean toServer) {
        BY_ID.put(type.id().toString(), new Entry<>(type, codec, handler, toClient, toServer));
    }

    /** call once in preInit after every payload is registered */
    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(NuclearSQ.MODID);
        channel.registerMessage(Handler.class, Envelope.class, 0, Side.CLIENT);
        channel.registerMessage(Handler.class, Envelope.class, 1, Side.SERVER);
    }

    public static final class Envelope implements IMessage {
        CustomPacketPayload payload;
        String id;
        ByteBuf data;
        public Envelope() {}
        Envelope(CustomPacketPayload p) { this.payload = p; }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void toBytes(ByteBuf buf) {
            String key = payload.type().id().toString();
            Entry e = BY_ID.get(key);
            if (e == null) throw new IllegalStateException("unregistered payload " + key);
            ByteBufUtils.writeUTF8String(buf, key);
            ((StreamCodec) e.codec()).encode(new PacketBuffer(buf), payload);
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.id = ByteBufUtils.readUTF8String(buf);
            this.data = buf.retainedSlice();
        }
    }

    public static final class Handler implements IMessageHandler<Envelope, IMessage> {
        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public IMessage onMessage(Envelope m, MessageContext ctx) {
            Entry e = BY_ID.get(m.id);
            if (e == null || (ctx.side.isServer() ? !e.toServer() : !e.toClient())) {
                NuclearSQ.LOG.warn("dropped unknown/wrong-side payload {}", m.id);
                m.data.release();
                return null;
            }
            Object payload;
            try { payload = ((StreamCodec) e.codec()).decode(new PacketBuffer(m.data)); }
            finally { m.data.release(); }
            boolean server = ctx.side.isServer();
            EntityPlayer player = server ? ctx.getServerHandler().player : clientPlayer();
            IThreadListener thread = server ? (WorldServer) ctx.getServerHandler().player.world : clientThread();
            IPayloadContext c = new IPayloadContext() {
                public EntityPlayer player() { return player; }
                public void enqueueWork(Runnable r) { thread.addScheduledTask(r); }
                public void reply(CustomPacketPayload p) {
                    if (server) sendToPlayer((EntityPlayerMP) player, p); else sendToServer(p);
                }
            };
            ((BiConsumer) e.handler()).accept(payload, c);
            return null;
        }
        private static EntityPlayer clientPlayer() { return Minecraft.getMinecraft().player; }
        private static IThreadListener clientThread() { return Minecraft.getMinecraft(); }
    }

    public static void sendToPlayer(EntityPlayerMP player, CustomPacketPayload... payloads) {
        for (CustomPacketPayload p : payloads) channel.sendTo(new Envelope(p), player);
    }
    public static void sendToServer(CustomPacketPayload... payloads) {
        for (CustomPacketPayload p : payloads) channel.sendToServer(new Envelope(p));
    }
    public static void sendToAllPlayers(CustomPacketPayload... payloads) {
        for (CustomPacketPayload p : payloads) channel.sendToAll(new Envelope(p));
    }
    public static void sendToPlayersInDimension(WorldServer level, CustomPacketPayload... payloads) {
        for (CustomPacketPayload p : payloads) channel.sendToDimension(new Envelope(p), level.provider.getDimension());
    }
    public static void sendToPlayersNear(WorldServer level, EntityPlayerMP except, double x, double y, double z, double radius, CustomPacketPayload... payloads) {
        for (EntityPlayer pl : level.playerEntities) {
            if (pl == except || !(pl instanceof EntityPlayerMP mp)) continue;
            if (pl.getDistanceSq(x, y, z) <= radius * radius) sendToPlayer(mp, payloads);
        }
    }
    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload... payloads) {
        if (!(entity.world instanceof WorldServer ws)) return;
        for (EntityPlayer pl : ws.getEntityTracker().getTrackingPlayers(entity)) if (pl instanceof EntityPlayerMP mp) sendToPlayer(mp, payloads);
        if (entity instanceof EntityPlayerMP self) sendToPlayer(self, payloads);
    }
    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload... payloads) {
        if (!(entity.world instanceof WorldServer ws)) return;
        for (EntityPlayer pl : ws.getEntityTracker().getTrackingPlayers(entity)) if (pl instanceof EntityPlayerMP mp) sendToPlayer(mp, payloads);
    }
}
