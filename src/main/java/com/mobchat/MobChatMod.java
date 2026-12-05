package com.mobchat;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;

@Mod(modid = MobChatMod.MODID, name = "MobChat", version = "1.0.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public class MobChatMod {
    public static final String MODID = "mobchat";
    public static KeyBinding talkKey;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        ChatConfig.load(e.getSuggestedConfigurationFile());
        MemoryStore.init(new File(e.getModConfigurationDirectory(), "mobchat"));
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        talkKey = new KeyBinding("Falar com o mob", Keyboard.KEY_G, "MobChat");
        ClientRegistry.registerKeyBinding(talkKey);
        MinecraftForge.EVENT_BUS.register(new KeyHandler());
        MinecraftForge.EVENT_BUS.register(new BehaviorHandler());
        ClientCommandHandler.instance.registerCommand(new MobChatCommand());
    }
}
