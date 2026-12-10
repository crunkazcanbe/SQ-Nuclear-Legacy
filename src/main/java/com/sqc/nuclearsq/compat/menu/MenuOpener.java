package com.sqc.nuclearsq.compat.menu;

import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import com.sqc.nuclearsq.compat.net.PacketDistributor;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * player.openMenu(provider, extraData) like 1.21: server builds the menu, sends one packet,
 * the client builds its copy from MenuType + the same extra data and shows the registered screen.
 */
public final class MenuOpener {
    private MenuOpener() {}
    static final List<MenuType<?>> TYPES = new ArrayList<>();

    @FunctionalInterface
    public interface ScreenFactory<M extends SqMenu> { GuiScreen create(M menu, net.minecraft.entity.player.InventoryPlayer inv, ITextComponent title); }
    private static final Map<MenuType<?>, ScreenFactory<?>> SCREENS = new HashMap<>();
    public static <M extends SqMenu> void registerScreen(MenuType<? extends M> type, ScreenFactory<M> f) { SCREENS.put(type, f); }

    public record OpenMenuPayload(int windowId, int typeId, String titleJson, byte[] data) implements CustomPacketPayload {
        public static final Type<OpenMenuPayload> TYPE = new Type<>(new ResourceLocation("nuclearsq", "open_menu"));
        public static final StreamCodec<PacketBuffer, OpenMenuPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OpenMenuPayload::windowId, ByteBufCodecs.VAR_INT, OpenMenuPayload::typeId,
                ByteBufCodecs.STRING_UTF8, OpenMenuPayload::titleJson, ByteBufCodecs.BYTE_ARRAY, OpenMenuPayload::data, OpenMenuPayload::new);
        public Type<OpenMenuPayload> type() { return TYPE; }
    }

    public static void open(EntityPlayer player, MenuProvider provider) { open(player, provider, (Consumer<PacketBuffer>) b -> {}); }
    public static void open(EntityPlayer player, MenuProvider provider, BlockPos pos) { open(player, provider, (Consumer<PacketBuffer>) b -> b.writeBlockPos(pos)); }

    public static void open(EntityPlayer player, MenuProvider provider, Consumer<PacketBuffer> extra) {
        if (!(player instanceof EntityPlayerMP mp)) return;
        if (mp.openContainer != mp.inventoryContainer) mp.closeScreen();
        mp.getNextWindowId();
        int id = mp.currentWindowId;
        SqMenu menu = provider.createMenu(id, mp.inventory, mp);
        if (menu == null) return;
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        extra.accept(buf);
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        PacketDistributor.sendToPlayer(mp, new OpenMenuPayload(id, menu.getType().netId, ITextComponent.Serializer.componentToJson(provider.getDisplayName()), data));
        mp.openContainer = menu;
        menu.windowId = id;
        menu.addListener(mp);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerContainerEvent.Open(mp, menu));
    }

    /** client side of OpenMenuPayload (registered in NuclearSQ with the other payloads) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void handleClient(OpenMenuPayload p) {
        Minecraft mc = Minecraft.getMinecraft();
        MenuType<?> type = TYPES.get(p.typeId());
        SqMenu menu = type.create(p.windowId(), mc.player.inventory, new PacketBuffer(Unpooled.wrappedBuffer(p.data())));
        ScreenFactory f = SCREENS.get(type);
        ITextComponent title = ITextComponent.Serializer.jsonToComponent(p.titleJson());
        mc.player.openContainer = menu;
        menu.windowId = p.windowId();
        if (f != null) mc.displayGuiScreen(f.create(menu, mc.player.inventory, title));
    }
}
