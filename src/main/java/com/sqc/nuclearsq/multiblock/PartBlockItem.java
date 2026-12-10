package com.sqc.nuclearsq.multiblock;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;
import java.util.Set;

import com.sqc.nuclearsq.reactor.PartStages;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.block.Block;

public class PartBlockItem extends com.sqc.nuclearsq.compat.item.SqBlockItem {
    public static final Set<String> CATALOG = Set.of(
            "vent_grille_sqc", "heat_exchanger_sqc", "active_cooler_sqc", "cryo_cooling_core_sqc",
            "translator_basic_sqc", "translator_brass_sqc", "translator_composite_sqc", "translator_glowstone_sqc",
            "moderator_coal_sqc", "moderator_carbon_sqc", "moderator_obsidian_sqc", "moderator_fluorite_sqc", "moderator_heavy_water_sqc",
            "pump_basic_sqc", "pump_electric_sqc", "pump_high_pressure_sqc", "pump_sodium_sqc",
            "pressure_chamber_sqc", "pressure_chamber_reinforced_sqc", "pressure_chamber_hardened_sqc", "pressure_chamber_experimental_sqc",
            "turbine_basic_sqc", "turbine_brass_rotor_sqc", "turbine_steel_blades_sqc", "turbine_glowstone_generator_sqc",
            "cooling_tower_segment_sqc", "cooling_tower_plated_sqc", "cooling_tower_hardened_sqc", "cooling_tower_closed_sqc",
            "steam_purifier_sqc", "condenser_sqc", "water_treatment_sqc", "feedwater_pump_sqc",
            "water_inlet_sqc", "sodium_heat_exchanger_sqc");

    public PartBlockItem(Block block, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(block, props);
    }

    @Override
    public EnumActionResult place(BlockPlaceContext ctx) {
        EntityPlayer p = ctx.getPlayer();
        if (p != null && !ctx.getLevel().isRemote) {
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.part_not_placeable").withStyle(TextFormatting.GOLD), true);
        }
        return EnumActionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        super.appendHoverText(stack, ctx, tip, flag);
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.part.tip").withStyle(TextFormatting.DARK_AQUA));
        int m = PartStages.moderatorStage(stack), c = PartStages.coolerStage(stack), t = PartStages.translatorStage(stack);
        if (m > 0) {
            tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.part.moderator", m, Math.round(PartStages.moderatorPower(m) * 100),
                    Math.round(PartStages.moderatorHeat(m) * 100)).withStyle(TextFormatting.GOLD));
        }
        if (c > 0) {
            tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.part.cooler", c, PartStages.coolerCooling(c))
                    .withStyle(TextFormatting.AQUA));
        }
        if (t > 0) {
            tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.part.translator", t, PartStages.translatorFePct(t), PartStages.translatorFlowPct(t))
                    .withStyle(TextFormatting.YELLOW));
        }
    }
}
