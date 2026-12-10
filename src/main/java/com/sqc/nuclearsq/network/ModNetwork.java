package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.machine.DeviceMenu;
import com.sqc.nuclearsq.network.client.ClientPayloadHandler;
import com.sqc.nuclearsq.radiation.RadiationState;
import com.sqc.nuclearsq.turbine.TurbineControllerBlockEntity;
import com.sqc.nuclearsq.turbine.TurbineMenu;

import com.sqc.nuclearsq.compat.net.RegisterPayloadHandlersEvent;
import com.sqc.nuclearsq.compat.net.PayloadRegistrar;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(com.sqc.nuclearsq.compat.menu.MenuOpener.OpenMenuPayload.TYPE, com.sqc.nuclearsq.compat.menu.MenuOpener.OpenMenuPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> com.sqc.nuclearsq.compat.menu.MenuOpener.handleClient(payload)));
        registrar.playToClient(com.sqc.nuclearsq.compat.block.ExtraStates.Payload.TYPE, com.sqc.nuclearsq.compat.block.ExtraStates.Payload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> com.sqc.nuclearsq.compat.block.ExtraStates.handle(payload)));
        registrar.playToClient(com.sqc.nuclearsq.gamedata.GameDataPayload.TYPE, com.sqc.nuclearsq.gamedata.GameDataPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.gameData(payload)));
        registrar.playToClient(ExplosionFlashPayload.TYPE, ExplosionFlashPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.explosionFlash(payload)));
        registrar.playToServer(TurbineControlPayload.TYPE, TurbineControlPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player().openContainer instanceof TurbineMenu tm
                            && ctx.player().world.getTileEntity(tm.pos) instanceof TurbineControllerBlockEntity be) {
                        be.setControl(payload.running(), payload.throttle());
                    }
                }));
        registrar.playToServer(DeviceControlPayload.TYPE, DeviceControlPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player().openContainer instanceof DeviceMenu dm && dm.kind == DeviceMenu.ROD_DRIVE
                            && ctx.player().world.getTileEntity(dm.pos) instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity be) {
                        switch (payload.action()) {
                            case DeviceControlPayload.ROD_TARGET -> be.setRodTarget(payload.value());
                            case DeviceControlPayload.SCRAM -> be.scram();
                            case DeviceControlPayload.ROD_MODE -> be.setTerminalMode(payload.value() == 1);
                            case DeviceControlPayload.ROD_CHANNEL -> be.setChannel(payload.value());
                            case DeviceControlPayload.ROD_LOCK -> be.setShaftLocked(payload.value() / 2, payload.value() % 2 == 1);
                            default -> { }
                        }
                    }
                    if (ctx.player().openContainer instanceof DeviceMenu dm && dm.kind == DeviceMenu.BIG
                            && ctx.player().world.getTileEntity(dm.pos) instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity be) {
                        switch (payload.action()) {
                            case DeviceControlPayload.BIG_ENABLE -> be.setEnabled(payload.value() == 1);
                            case DeviceControlPayload.BIG_MANUAL -> be.setManual(payload.value() == 1);
                            case DeviceControlPayload.BIG_DUMP -> be.dumpTank(payload.value());
                            case DeviceControlPayload.BIG_REPAIR -> be.repair();
                            case DeviceControlPayload.BIG_BURN -> be.setBurn(payload.value());
                            default -> { }
                        }
                    }
                    if (payload.action() == DeviceControlPayload.GATE_SET && ctx.player().openContainer instanceof DeviceMenu dm
                            && dm.kind == DeviceMenu.POWER_GATE && com.sqc.nuclearsq.data.RemoteAccess.inReach(ctx.player(), dm.pos)
                            && ctx.player().world.getTileEntity(dm.pos) instanceof com.sqc.nuclearsq.transport.PowerGateBlockEntity gate) {
                        int which = payload.value() / 128, pct = payload.value() % 128;
                        if (which == 0) gate.setRatePct(pct);
                        else gate.setThreshold(which - 1, pct);
                    }
                    if (payload.action() == DeviceControlPayload.DOOR_OPEN && ctx.player().openContainer instanceof DeviceMenu dm
                            && dm.kind == DeviceMenu.DOOR && com.sqc.nuclearsq.data.RemoteAccess.inReach(ctx.player(), dm.pos)
                            && ctx.player().world.getTileEntity(dm.pos) instanceof com.sqc.nuclearsq.door.DoorBlockEntity door) {
                        net.minecraft.util.text.ITextComponent err = door.setOpen(payload.value() == 1);
                        if (err != null) ctx.player().sendStatusMessage(err, true);
                    }
                    if (payload.action() == DeviceControlPayload.AIRLOCK_DOOR && ctx.player().openContainer instanceof DeviceMenu dm
                            && dm.kind == DeviceMenu.AIRLOCK && com.sqc.nuclearsq.data.RemoteAccess.inReach(ctx.player(), dm.pos)
                            && ctx.player().world.getTileEntity(dm.pos) instanceof com.sqc.nuclearsq.door.AirlockBlockEntity airlock) {
                        airlock.request(Math.max(0, Math.min(2, payload.value())) - 1);
                    }
                    if (ctx.player().openContainer instanceof DeviceMenu dm && dm.kind == DeviceMenu.BIG_BATTERY
                            && ctx.player().world.getTileEntity(dm.pos) instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity be
                            && be.battery() != null) {
                        switch (payload.action()) {
                            case DeviceControlPayload.BATTERY_PORT -> be.battery().setPortOn(payload.value() / 2, payload.value() % 2 == 1);
                            case DeviceControlPayload.BATTERY_MODE -> be.battery().setMode(payload.value());
                            case DeviceControlPayload.BATTERY_PORT_DIR -> be.battery().setPortOut(payload.value() / 2, payload.value() % 2 == 1);
                            case DeviceControlPayload.BATTERY_THRESH -> be.battery().setThreshold(payload.value() / 128, payload.value() % 128);
                            default -> { }
                        }
                    }
                    if (ctx.player().openContainer instanceof com.sqc.nuclearsq.machine.big.BigCrafterMenu cm
                            && ctx.player().world.getTileEntity(cm.pos) instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity be) {
                        if (payload.action() == DeviceControlPayload.BIG_ENABLE) be.setEnabled(payload.value() == 1);
                        if (payload.action() == DeviceControlPayload.RACK_TOGGLE && be.machine() == com.sqc.nuclearsq.machine.big.BigMachine.SPENT_FUEL_RACK) {
                            be.setRackReleased(payload.value(), !be.rackReleased(payload.value()));
                        }
                    }
                }));
        registrar.playToServer(com.sqc.nuclearsq.data.DataPayloads.Select.TYPE, com.sqc.nuclearsq.data.DataPayloads.Select.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.data.DataTerminalMenu m
                            && PacketLimit.allow(sp, "data_select", 5)) {
                        com.sqc.nuclearsq.data.DataTerminalBlock.select(sp, m.pos, payload.source());
                    }
                }));
        registrar.playToServer(com.sqc.nuclearsq.data.DataPayloads.Control.TYPE, com.sqc.nuclearsq.data.DataPayloads.Control.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.data.DataTerminalMenu m
                            && m.stillValid(sp) && PacketLimit.allow(sp, "data_control", 10)) {
                        var err = com.sqc.nuclearsq.data.DataTree.control(sp.world, m.pos, payload.source(), payload.key(), payload.value(), sp);
                        if (err != null) sp.sendStatusMessage(err, true);
                        m.refresh();
                    }
                }));
        registrar.playToServer(com.sqc.nuclearsq.data.DataPayloads.Locate.TYPE, com.sqc.nuclearsq.data.DataPayloads.Locate.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.data.DataTerminalMenu m
                            && m.stillValid(sp) && PacketLimit.allow(sp, "data_locate", 4)) {
                        com.sqc.nuclearsq.data.DataTree.locate(sp, m.pos, payload.source());
                    }
                }));
        registrar.playToClient(com.sqc.nuclearsq.data.DataPayloads.Tree.TYPE, com.sqc.nuclearsq.data.DataPayloads.Tree.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.dataTree(payload)));
        registrar.playToServer(com.sqc.nuclearsq.data.DataPayloads.Command.TYPE, com.sqc.nuclearsq.data.DataPayloads.Command.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.data.DataConsoleMenu m
                            && m.allowCommand(sp.world.getTotalWorldTime())) {
                        var lines = com.sqc.nuclearsq.data.DataConsole.runChecked(sp.world, m.pos, sp, payload.line());
                        if (sp.openContainer == m) com.sqc.nuclearsq.compat.net.PacketDistributor.sendToPlayer(sp, new com.sqc.nuclearsq.data.DataPayloads.Output(lines));
                    }
                }));
        registrar.playToClient(com.sqc.nuclearsq.data.DataPayloads.Output.TYPE, com.sqc.nuclearsq.data.DataPayloads.Output.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.dataOutput(payload)));
        registrar.playToClient(com.sqc.nuclearsq.data.LogbookPayload.TYPE, com.sqc.nuclearsq.data.LogbookPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.logbook(payload)));
        registrar.playToClient(com.sqc.nuclearsq.data.PowerPayload.TYPE, com.sqc.nuclearsq.data.PowerPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.power(payload)));
        registrar.playToServer(com.sqc.nuclearsq.storage.StoragePayloads.Action.TYPE, com.sqc.nuclearsq.storage.StoragePayloads.Action.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.storage.StorageTerminalMenu m
                            && m.containerId == payload.containerId() && m.stillValid(sp) && PacketLimit.allow(sp, "storage_action", 40)) {
                        m.action(sp, payload.proto(), payload.mode());
                    }
                }));
        registrar.playToClient(com.sqc.nuclearsq.storage.StoragePayloads.Items.TYPE, com.sqc.nuclearsq.storage.StoragePayloads.Items.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.storageItems(payload)));
        registrar.playToServer(com.sqc.nuclearsq.storage.StoragePayloads.Order.TYPE, com.sqc.nuclearsq.storage.StoragePayloads.Order.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.storage.StorageTerminalMenu m
                            && m.containerId == payload.containerId() && m.stillValid(sp) && PacketLimit.allow(sp, "storage_order", 4)) {
                        m.order(payload.proto(), payload.amount());
                    }
                }));
        registrar.playToServer(com.sqc.nuclearsq.storage.CraftingPayloads.Clear.TYPE, com.sqc.nuclearsq.storage.CraftingPayloads.Clear.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.storage.CraftingTerminalMenu m
                            && m.containerId == payload.containerId() && m.stillValid(sp) && PacketLimit.allow(sp, "crafting_clear", 5)) {
                        m.clearGrid();
                    }
                }));
        registrar.playToServer(com.sqc.nuclearsq.storage.CraftingPayloads.Fill.TYPE, com.sqc.nuclearsq.storage.CraftingPayloads.Fill.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp && sp.openContainer instanceof com.sqc.nuclearsq.storage.CraftingTerminalMenu m
                            && m.containerId == payload.containerId() && m.stillValid(sp) && PacketLimit.allow(sp, "crafting_fill", 5)) {
                        var msg = m.fillRecipe(payload.recipe());
                        if (!msg.getFormattedText().isEmpty()) sp.sendStatusMessage(msg, true);
                    }
                }));
        registrar.playToClient(com.sqc.nuclearsq.storage.StoragePayloads.Craftables.TYPE, com.sqc.nuclearsq.storage.StoragePayloads.Craftables.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.storageCraftables(payload)));
        registrar.playToServer(VeinMinePayload.TYPE, VeinMinePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.entity.player.EntityPlayerMP sp) com.sqc.nuclearsq.VeinMiner.setHeld(sp, payload.held());
                }));
        // LATER(stage3): exo payloads
        registrar.playToServer(CherenkovPayload.TYPE, CherenkovPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (PacketLimit.allow(ctx.player(), "cherenkov", 20)) com.sqc.nuclearsq.reactor.Cherenkov.apply(ctx.player(), payload.pos(), payload.world());
                }));
        registrar.playToClient(DosimeterPayload.TYPE,DosimeterPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.dosimeter(payload)));
        registrar.playToClient(GeigerPayload.TYPE, GeigerPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.geiger(payload)));
        registrar.playToClient(RadiationDebugPayload.TYPE, RadiationDebugPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.radiationDebug(payload)));
        registrar.playToClient(com.sqc.nuclearsq.data.NetScanPayload.TYPE, com.sqc.nuclearsq.data.NetScanPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.netScan(payload)));
        // LATER(stage3): nanobot payloads
        registrar.playToClient(RadiationDosePayload.TYPE, RadiationDosePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RadiationState.set(payload.dose())));
        registrar.playToClient(com.sqc.nuclearsq.progression.Discovered.Payload.TYPE, com.sqc.nuclearsq.progression.Discovered.Payload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> com.sqc.nuclearsq.progression.Discovered.receive(payload)));
        registrar.playToClient(com.sqc.nuclearsq.progression.GuideProgress.Payload.TYPE, com.sqc.nuclearsq.progression.GuideProgress.Payload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> com.sqc.nuclearsq.progression.GuideProgress.receive(payload)));
        // LATER(stage3): monitor/apps payloads
        registrar.playToServer(com.sqc.nuclearsq.machine.AccessPayloads.Action.TYPE, com.sqc.nuclearsq.machine.AccessPayloads.Action.STREAM_CODEC,
                com.sqc.nuclearsq.machine.AccessPayloads::handle);
        registrar.playToClient(com.sqc.nuclearsq.machine.AccessPayloads.State.TYPE, com.sqc.nuclearsq.machine.AccessPayloads.State.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.access(payload)));
        registrar.playToClient(MushroomCloudPayload.TYPE, MushroomCloudPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPayloadHandler.mushroomCloud(payload)));
        // LATER(stage3): robotics payloads
    }
}
