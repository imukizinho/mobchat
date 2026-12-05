package com.mobchat;

import com.mobchat.MemoryStore.Msg;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatScreen extends GuiScreen {
    private static final int BOX_W = 320;

    private final EntityLivingBase mob;
    private final MemoryStore.Mem mem;
    private GuiTextField input;
    private boolean waiting = false;
    private String status = "";
    private int scroll = 0;
    private List<String> lines = new ArrayList<String>();

    public ChatScreen(EntityLivingBase mob) {
        this.mob = mob;
        this.mem = MemoryStore.get(mob.getUniqueID());
        this.mem.type = mob.getName();
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        input = new GuiTextField(0, fontRenderer, width / 2 - BOX_W / 2, height - 28, BOX_W, 18);
        input.setMaxStringLength(200);
        input.setFocused(true);
        rebuildLines();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        input.updateCursorCounter();
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            send();
            return;
        }
        input.textboxKeyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        input.mouseClicked(x, y, button);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            scroll += d > 0 ? 3 : -3;
            if (scroll < 0) scroll = 0;
        }
    }

    private void rebuildLines() {
        lines = new ArrayList<String>();
        String name = mob.getName();
        for (Msg m : mem.messages) {
            String who = m.role.equals("user") ? "\u00a7bVocê: \u00a7f" : "\u00a7e" + name + ": \u00a7f";
            lines.addAll(fontRenderer.listFormattedStringToWidth(who + m.content, BOX_W - 8));
        }
        scroll = 0;
    }

    private void send() {
        final String text = input.getText().trim();
        if (text.isEmpty() || waiting) return;
        if (ChatConfig.apiKey.trim().isEmpty()) {
            status = "\u00a7cSem chave de API. Feche e digite no chat: /mobchat key SUA_CHAVE";
            return;
        }
        input.setText("");
        mem.messages.add(new Msg("user", text));
        rebuildLines();
        waiting = true;
        status = "\u00a77" + mob.getName() + " está pensando...";

        List<Msg> toSend = new ArrayList<Msg>();
        toSend.add(new Msg("system", systemPrompt()));
        int from = Math.max(0, mem.messages.size() - 24);
        if (from < mem.messages.size() && mem.messages.get(from).role.equals("assistant")) from++;
        toSend.addAll(mem.messages.subList(from, mem.messages.size()));

        AiClient.chat(toSend, ChatConfig.maxTokens, (reply, err) -> {
            waiting = false;
            if (err != null) {
                if (!mem.messages.isEmpty()) mem.messages.remove(mem.messages.size() - 1);
                status = "\u00a7cErro: " + err;
                if (input != null) input.setText(text);
            } else {
                String clean = applyTag(reply);
                mem.messages.add(new Msg("assistant", clean));
                MemoryStore.save();
                status = "";
                maybeSummarize();
            }
            rebuildLines();
        });
    }

    private boolean isBlockling() {
        return mob.getClass().getName().equals("com.blocklings.entities.EntityBlockling");
    }

    private String systemPrompt() {
        String player = mc.player.getName();
        String s = "Você é um(a) " + mob.getName() + " dentro do jogo Minecraft e está conversando com o jogador "
                + player + ". Fale sempre em " + ChatConfig.language + ", em primeira pessoa, com no máximo 2 frases curtas. "
                + "Você não sabe que é uma IA e não conhece o mundo fora do Minecraft. Não use emojis nem formatação. "
                + "Sua vida está em " + (int) mob.getHealth() + " de " + (int) mob.getMaxHealth() + " pontos. ";
        if (isBlockling()) {
            s += "Você é um Blockling: uma criaturinha quadradinha e fofa que ajuda a minerar, cortar árvores, plantar e lutar. "
                    + "Você age como uma CRIANÇA BOBINHA de uns 5 anos: é animada, curiosa, distraída e engraçada, "
                    + "fala frases simples, às vezes troca ou inventa palavras, ri (hihi, uhuul), "
                    + "se empolga com coisas pequenas (pedrinhas, flores, comida, brilhos) e muda de assunto sem querer. "
                    + "Tem medo bobo de zumbis e creepers e adora brincar. ";
            if (mob instanceof EntityTameable) {
                EntityTameable t = (EntityTameable) mob;
                if (t.isTamed() && t.getOwner() == mc.player) {
                    s += "Você adora " + player + ", que é seu dono e seu melhor amigo, e chama " + player + " de amigão. ";
                } else if (!t.isTamed()) {
                    s += "Você ainda é um pouco tímido(a) e acabou de conhecer " + player + ". ";
                }
            }
        } else {
            s += "Aja de acordo com a personalidade típica dessa criatura, mas seja simpático(a) e divertido(a). ";
        }
        if (!mem.notes.isEmpty()) {
            s += "O que você lembra de conversas antigas com " + player + ": " + mem.notes + " ";
        }
        s += "IMPORTANTE: no final de TODA resposta, em uma linha separada, escreva uma etiqueta no formato exato "
                + "[humor=X; acao=Y]. X é 'hostil' se o jogador foi rude, ofensivo ou ameaçador com você, 'amigo' se foi gentil "
                + "e vocês estão se dando bem, e 'neutro' no resto. Mude de humor de forma natural: pedido de desculpas sincero "
                + "pode acalmar você, e quem é grosseiro de novo perde sua confiança. Y é 'seguir' se o jogador pediu para você ir "
                + "junto ou segui-lo (e você aceita), 'parar' se pediu para ficar ou parar de seguir, e 'nenhuma' no resto. "
                + "Seu humor atual é '" + mem.mood + "' e você " + (mem.follow ? "está" : "não está") + " seguindo o jogador.";
        return s;
    }

    private static final Pattern TAG = Pattern.compile("\\[[^\\]]*humor[^\\]]*\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern MOOD = Pattern.compile("humor\\s*[=:]\\s*(amigo|neutro|hostil)");
    private static final Pattern ACT = Pattern.compile("a[cç][aã]o\\s*[=:]\\s*(seguir|parar|nenhuma)");

    /** Le a etiqueta escondida da IA, atualiza humor/acao do mob e devolve o texto limpo. */
    private String applyTag(String reply) {
        String clean = reply;
        Matcher m = TAG.matcher(reply);
        if (m.find()) {
            String tag = m.group().toLowerCase();
            clean = reply.replace(m.group(), "").trim();
            Matcher h = MOOD.matcher(tag);
            if (h.find()) {
                String nm = h.group(1);
                if (!nm.equals(mem.mood)) {
                    if ("hostil".equals(mem.mood)) mem.pendingReset = true;
                    mem.mood = nm;
                }
            }
            Matcher a = ACT.matcher(tag);
            if (a.find()) {
                if (a.group(1).equals("seguir")) mem.follow = true;
                else if (a.group(1).equals("parar")) mem.follow = false;
            }
            if ("hostil".equals(mem.mood)) mem.follow = false;
        }
        return clean.isEmpty() ? "..." : clean;
    }

    private String moodLabel() {
        String s = "amigo".equals(mem.mood) ? " \u00a7a(amigo)" : "hostil".equals(mem.mood) ? " \u00a7c(bravo)" : "";
        if (mem.follow) s += " \u00a7b(seguindo você)";
        if (mc.getIntegratedServer() == null) s += " \u00a78(ações só em mundo solo)";
        return s;
    }

    /** Quando a conversa fica grande, resume as mensagens antigas em "lembranças". */
    private void maybeSummarize() {
        if (mem.messages.size() <= 30 || mem.summarizing) return;
        mem.summarizing = true;
        final int n = 20;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            Msg m = mem.messages.get(i);
            sb.append(m.role.equals("user") ? "Jogador: " : "Criatura: ").append(m.content).append("\n");
        }
        List<Msg> req = new ArrayList<Msg>();
        req.add(new Msg("system", "Você resume conversas. Responda somente com o resumo, sem introdução."));
        req.add(new Msg("user", "Anotações anteriores: " + (mem.notes.isEmpty() ? "(nenhuma)" : mem.notes)
                + "\n\nNova conversa:\n" + sb
                + "\nAtualize as anotações em português, em até 6 frases curtas, guardando fatos importantes sobre o jogador "
                + "(nome, gostos, promessas, o que aconteceu entre vocês)."));
        AiClient.chat(req, Math.max(ChatConfig.maxTokens, 800), (reply, err) -> {
            mem.summarizing = false;
            if (err == null && reply != null && !reply.isEmpty()) {
                mem.notes = reply;
                for (int i = 0; i < n && !mem.messages.isEmpty(); i++) mem.messages.remove(0);
                MemoryStore.save();
                rebuildLines();
            }
        });
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        int left = width / 2 - BOX_W / 2;
        int top = 24;
        int bottom = height - 50;
        drawRect(left - 4, top - 4, left + BOX_W + 4, bottom + 4, 0xB0000000);
        drawCenteredString(fontRenderer, "\u00a7eConversando com " + mob.getName() + moodLabel(), width / 2, 8, 0xFFFFFF);

        int visible = Math.max(1, (bottom - top) / 10);
        int maxScroll = Math.max(0, lines.size() - visible);
        if (scroll > maxScroll) scroll = maxScroll;
        int start = Math.max(0, lines.size() - visible - scroll);
        int y = top;
        for (int i = start; i < lines.size() && i < start + visible; i++) {
            fontRenderer.drawStringWithShadow(lines.get(i), left + 2, y, 0xFFFFFF);
            y += 10;
        }
        if (lines.isEmpty()) {
            drawCenteredString(fontRenderer, "\u00a77Diga olá!", width / 2, top + 4, 0xFFFFFF);
        }
        if (!status.isEmpty()) {
            fontRenderer.drawStringWithShadow(status, left, height - 42, 0xFFFFFF);
        }
        input.drawTextBox();

        if (left > 80) {
            float size = Math.max(mob.height, mob.width);
            int scale = (int) Math.max(8, Math.min(40, 70f / Math.max(0.3f, size)));
            GuiInventory.drawEntityOnScreen(left - 45, top + 110, scale, left - 45 - mx, top + 60 - my, mob);
        }
        super.drawScreen(mx, my, pt);
    }
}
