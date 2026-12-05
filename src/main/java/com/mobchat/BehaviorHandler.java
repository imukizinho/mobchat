package com.mobchat;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Aplica o humor dos mobs (amigo / bravo) e o "seguir".
 * Funciona em mundo solo (servidor integrado do proprio jogo).
 */
public class BehaviorHandler {
    private int tick = 0;
    private final Set<UUID> meleeAdded = new HashSet<UUID>();

    private static boolean isFriend(Entity e) {
        if (e == null) return false;
        MemoryStore.Mem m = MemoryStore.peek(e.getUniqueID());
        return m != null && "amigo".equals(m.mood);
    }

    // ---- amigos nunca escolhem o jogador como alvo
    @SubscribeEvent
    public void onTarget(LivingSetAttackTargetEvent e) {
        if (!(e.getEntityLiving() instanceof EntityLiving)) return;
        if (!(e.getTarget() instanceof EntityPlayer)) return;
        if (isFriend(e.getEntityLiving())) {
            ((EntityLiving) e.getEntityLiving()).setAttackTarget(null);
        }
    }

    // ---- amigos nao machucam o jogador
    @SubscribeEvent
    public void onAttack(LivingAttackEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayer)) return;
        if (isFriend(e.getSource().getTrueSource())) e.setCanceled(true);
    }

    // ---- creeper amigo nao explode
    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Start e) {
        EntityLivingBase b = e.getExplosion().getExplosivePlacedBy();
        if (isFriend(b)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (++tick % 10 != 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        final IntegratedServer srv = mc.getIntegratedServer();
        if (srv == null || mc.player == null) return;
        final String playerName = mc.player.getName();
        final Set<UUID> ids = MemoryStore.activeIds();
        if (ids.isEmpty()) return;
        srv.addScheduledTask(() -> apply(srv, playerName, ids));
    }

    private void apply(IntegratedServer srv, String playerName, Set<UUID> ids) {
        EntityPlayerMP player = srv.getPlayerList().getPlayerByUsername(playerName);
        if (player == null) return;
        for (UUID id : ids) {
            Entity ent = null;
            for (WorldServer w : DimensionManager.getWorlds()) {
                ent = w.getEntityFromUuid(id);
                if (ent != null) break;
            }
            if (!(ent instanceof EntityLiving) || ent.isDead) continue;
            EntityLiving mob = (EntityLiving) ent;
            MemoryStore.Mem mem = MemoryStore.peek(id);
            if (mem == null) continue;

            if (mem.pendingReset) {
                if (mob.getAttackTarget() instanceof EntityPlayer) mob.setAttackTarget(null);
                mem.pendingReset = false;
            }

            double dist = mob.getDistance(player);

            if ("hostil".equals(mem.mood)) {
                if (dist < 24 && !player.isCreative() && !player.isSpectator()) makeHostile(mob, player);
            } else if ("amigo".equals(mem.mood)) {
                if (mob.getAttackTarget() instanceof EntityPlayer) mob.setAttackTarget(null);
                if (mob instanceof EntityCreeper) ((EntityCreeper) mob).setCreeperState(-1);
            }

            if (mem.follow && !"hostil".equals(mem.mood)) {
                if (dist > 3.5 && dist < 40) {
                    mob.getNavigator().tryMoveToEntityLiving(player, 1.1D);
                } else if (dist <= 3.5) {
                    mob.getNavigator().clearPath();
                }
            }
        }
    }

    private void makeHostile(EntityLiving mob, EntityPlayer p) {
        if (mob instanceof EntityCreature && !(mob instanceof IMob) && !meleeAdded.contains(mob.getUniqueID())) {
            if (mob.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE) == null) {
                mob.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0D);
            }
            mob.tasks.addTask(2, new EntityAIAttackMelee((EntityCreature) mob, 1.2D, false));
            meleeAdded.add(mob.getUniqueID());
        }
        if (mob.getAttackTarget() != p) mob.setAttackTarget(p);
    }
}
