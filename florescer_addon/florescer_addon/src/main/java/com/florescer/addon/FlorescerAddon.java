package com.florescer.addon;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(FlorescerAddon.MODID)
public class FlorescerAddon {
    public static final String MODID = "florescer_addon";

    public FlorescerAddon() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        FlorescerSpells.register(modBus);
    }
}
