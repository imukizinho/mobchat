package com.mobchat;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.Arrays;

public class MobChatCommand extends CommandBase {
    @Override
    public String getName() {
        return "mobchat";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/mobchat key <chave> | url <url> | model <modelo> | idioma <idioma> | esquecer | status";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    private void say(ICommandSender s, String msg) {
        s.sendMessage(new TextComponentString("[MobChat] " + msg));
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            say(sender, getUsage(sender));
            return;
        }
        String sub = args[0].toLowerCase();
        String value = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "";

        switch (sub) {
            case "key":
                if (value.isEmpty()) { say(sender, "Use: /mobchat key SUA_CHAVE"); return; }
                ChatConfig.set("api_key", value);
                say(sender, "Chave salva.");
                break;
            case "url":
                if (value.isEmpty()) { say(sender, "Use: /mobchat url https://..."); return; }
                ChatConfig.set("api_url", value);
                say(sender, "URL salva.");
                break;
            case "model":
                if (value.isEmpty()) { say(sender, "Use: /mobchat model NOME_DO_MODELO"); return; }
                ChatConfig.set("model", value);
                say(sender, "Modelo: " + value);
                break;
            case "idioma":
                if (value.isEmpty()) { say(sender, "Use: /mobchat idioma português do Brasil"); return; }
                ChatConfig.set("language", value);
                say(sender, "Idioma: " + value);
                break;
            case "esquecer": {
                Minecraft mc = Minecraft.getMinecraft();
                Entity e = mc.objectMouseOver != null ? mc.objectMouseOver.entityHit : null;
                if (e instanceof EntityLivingBase) {
                    MemoryStore.remove(e.getUniqueID());
                    say(sender, e.getName() + " esqueceu tudo sobre você.");
                } else {
                    say(sender, "Olhe para o mob que deve esquecer.");
                }
                break;
            }
            case "status":
                say(sender, "Chave: " + (ChatConfig.apiKey.trim().isEmpty() ? "NÃO definida" : "definida")
                        + " | Modelo: " + ChatConfig.model + " | URL: " + ChatConfig.apiUrl);
                break;
            default:
                say(sender, getUsage(sender));
        }
    }
}
