package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.reg.Registries;
import com.sqc.nuclearsq.compat.reg.ResourceKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

public final class ModDamageTypes {
    private ModDamageTypes() {}

    /** data/nuclearsq/damage_type/radiation.json: message_id nuclearsq.radiation, scaling never, no exhaustion */
    public static DamageSource radiation(World world) {
        return new DamageSource(NuclearSQ.MODID + ".radiation").setDamageBypassesArmor().setDamageIsAbsolute();
    }
}
