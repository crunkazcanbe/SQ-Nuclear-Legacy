package com.sqc.nuclearsq.progression;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.registry.ModCreativeTabs;
import com.sqc.nuclearsq.transport.BigPipeBlock;
import com.sqc.nuclearsq.transport.ConduitBlock;
import com.sqc.nuclearsq.transport.PowerGateBlock;
import com.sqc.nuclearsq.transport.PowerMastBlock;
import com.sqc.nuclearsq.turbine.TurbineControllerBlockEntity;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.text.TextFormatting;
import com.sqc.nuclearsq.compat.SectionPos;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.attach.AttachmentType;
import com.sqc.nuclearsq.compat.net.PacketDistributor;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.NeoForgeRegistries;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class GuideProgress {
    private GuideProgress() {}

    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NuclearSQ.MODID);

    private static final Codec<Set<String>> CODEC = Codec.STRING.listOf().xmap(LinkedHashSet::new, List::copyOf);

    public static final Supplier<AttachmentType<Set<String>>> MILESTONES = TYPES.register("guide_milestones",
            () -> AttachmentType.<Set<String>>builder(() -> new LinkedHashSet<>()).serialize(CODEC).copyOnDeath().build());

    public static final Supplier<AttachmentType<Boolean>> BOOK_GIVEN = TYPES.register("book_given",
            () -> AttachmentType.<Boolean>builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    public static final Supplier<AttachmentType<Boolean>> TEXTURE_HINT_SHOWN = TYPES.register("texture_hint_shown",
            () -> AttachmentType.<Boolean>builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    public static final int SCAN_CHUNKS = 6;

    private static volatile Set<String> client = Set.of();

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    public static boolean known(String key) {
        return client.contains(key);
    }

    public static boolean known(EntityPlayerMP p, String key) {
        return com.sqc.nuclearsq.compat.attach.Attachments.get(p, MILESTONES.get()).contains(key);
    }

    public static boolean award(EntityPlayerMP p, String key) {
        Set<String> seen = com.sqc.nuclearsq.compat.attach.Attachments.get(p, MILESTONES.get());
        if (!seen.add(key)) return false;
        com.sqc.nuclearsq.compat.attach.Attachments.set(p, MILESTONES.get(), seen);
        sync(p);
        return true;
    }

    public static boolean scan(EntityPlayerMP p) {
        if (!(p.world instanceof WorldServer world)) return false;
        Set<String> found = new LinkedHashSet<>();
        boolean shared = TeamProgress.shared(p);
        int pcx = SectionPos.blockToSectionCoord(p.getPosition().getX()), pcz = SectionPos.blockToSectionCoord(p.getPosition().getZ());
        for (int cx = pcx - SCAN_CHUNKS; cx <= pcx + SCAN_CHUNKS; cx++) {
            for (int cz = pcz - SCAN_CHUNKS; cz <= pcz + SCAN_CHUNKS; cz++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
                if (chunk == null) continue;
                for (TileEntity be : List.copyOf(chunk.getTileEntityMap().values())) {
                    if (be instanceof BigMachineBlockEntity m) {
                        if (TeamProgress.counts(p, m.owner(), shared)) look(m, found);
                    } else if (be instanceof TurbineControllerBlockEntity t && t.isFormed()) {
                        found.add("formed:turbine");
                        if (t.lastFe() > 0) found.add("power:turbine");
                    }
                }
            }
        }
        Set<String> seen = com.sqc.nuclearsq.compat.attach.Attachments.get(p, MILESTONES.get());
        boolean added = false;
        for (String k : found) added |= seen.add(k);
        if (added) {
            com.sqc.nuclearsq.compat.attach.Attachments.set(p, MILESTONES.get(), seen);
            sync(p);
        }
        return added;
    }

    private static void look(BigMachineBlockEntity m, Set<String> out) {
        if (!m.isFormed()) return;
        String id = m.machine().id;
        out.add("formed:" + id);
        if (m.lastOut() > 0) out.add("power:" + id);
        if (m.rodCount() > 0) out.add("rods");
        if (m.reactorPower() > 0) out.add("reactor_power");
    }

    public static void sync(EntityPlayerMP p) {
        if (p.connection == null) return;
        PacketDistributor.sendToPlayer(p, new Payload(new ArrayList<>(com.sqc.nuclearsq.compat.attach.Attachments.get(p, MILESTONES.get()))));
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        if (e.player instanceof EntityPlayerMP sp && sp.ticksExisted % 40 == 13) scan(sp);
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP sp)) return;
        sync(sp);
        giveBook(sp);
        if (sp.getStatFile().readStat(net.minecraft.stats.StatList.LEAVE_GAME) == 0) welcome(sp);
    }

    public static boolean giveBook(EntityPlayerMP sp) {
        if (com.sqc.nuclearsq.compat.attach.Attachments.get(sp, BOOK_GIVEN.get())) return false;
        com.sqc.nuclearsq.compat.attach.Attachments.set(sp, BOOK_GIVEN.get(), true);
        if (com.sqc.nuclearsq.compat.M12.countItem(sp.inventory, ModCreativeTabs.PROGRESSION_BOOK.get()) > 0) return false;
        ItemStack book = new ItemStack(ModCreativeTabs.PROGRESSION_BOOK.get());
        if (!sp.inventory.addItemStackToInventory(book)) com.sqc.nuclearsq.compat.M12.drop(sp, book, false);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(net.minecraftforge.event.world.BlockEvent.PlaceEvent e) {
        if (!(e.getPlayer() instanceof EntityPlayerMP sp) || com.sqc.nuclearsq.compat.attach.Attachments.get(sp, TEXTURE_HINT_SHOWN.get())) return;
        boolean machine = isMachine(e.getPlacedBlock());
        if (!machine && e instanceof net.minecraftforge.event.world.BlockEvent.MultiPlaceEvent m) {
            for (net.minecraftforge.common.util.BlockSnapshot s : m.getReplacedBlockSnapshots()) {
                if (isMachine(e.getWorld().getBlockState(s.getPos()))) {
                    machine = true;
                    break;
                }
            }
        }
        if (machine) textureHint(sp);
    }

    public static boolean isMachine(IBlockState st) {
        Block b = st.getBlock();
        return b instanceof EntityBlock && NuclearSQ.MODID.equals(BuiltInRegistries.BLOCK.getKey(b).getNamespace())
                && !(b instanceof ConduitBlock || b instanceof BigPipeBlock || b instanceof PowerMastBlock || b instanceof PowerGateBlock);
    }

    public static boolean textureHint(EntityPlayerMP sp) {
        if (com.sqc.nuclearsq.compat.attach.Attachments.get(sp, TEXTURE_HINT_SHOWN.get())) return false;
        com.sqc.nuclearsq.compat.attach.Attachments.set(sp, TEXTURE_HINT_SHOWN.get(), true);
        ITextComponent cmd = new com.sqc.nuclearsq.compat.gui.SqText.Literal("/nsqperf chunk").withStyle(s -> s
                .withColor(TextFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/nsqperf chunk")));
        sp.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.texture_hint", cmd).withStyle(TextFormatting.GRAY));
        return true;
    }

    private static final String DISCORD = "https://discord.gg/9DUcANyAvV";

    private static void welcome(EntityPlayerMP sp) {
        ITextComponent link = new com.sqc.nuclearsq.compat.gui.SqText.Literal(DISCORD).withStyle(s -> s
                .withColor(TextFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, DISCORD)));
        sp.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.welcome").withStyle(TextFormatting.GREEN));
        sp.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.welcome_discord", link));
    }

    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP sp) sync(sp);
    }

    public record Payload(List<String> keys) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "guide_milestones"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Payload::keys, Payload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void receive(Payload p) {
        client = Set.copyOf(p.keys());
    }
}
