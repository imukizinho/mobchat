package com.mobchat;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;

public class KeyHandler {
    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (!MobChatMod.talkKey.isPressed()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null || mc.player == null) return;
        Entity target = mc.objectMouseOver != null ? mc.objectMouseOver.entityHit : null;
        if (target instanceof EntityLivingBase && !(target instanceof EntityPlayer)) {
            mc.displayGuiScreen(new ChatScreen((EntityLivingBase) target));
        } else {
            mc.player.sendStatusMessage(new TextComponentString("Olhe para um mob (bem de perto) e aperte G."), true);
        }
    }
}
