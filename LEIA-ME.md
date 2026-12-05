# MobChat (Minecraft 1.12.2 + Forge)

Converse com qualquer mob: olhe para ele, aperte **G** e escreva.
Blocklings (mod Blocklings 1.12.2) agem como crianças bobinhas.
Cada mob lembra de você e das conversas (salvo em `config/mobchat/memorias.json`).
É um mod só de cliente: funciona em mundo solo e em servidores (só você precisa dele).

## Humor e ordens (só em mundo solo)
- Se você for gentil, o mob vira **amigo**: não ataca você e creeper não explode.
- Se for rude, ele fica **bravo** e ataca você.
- Peça "me segue" e ele segue; peça "pare" ou "fique aqui" e ele para.
- O humor e o "seguir" ficam salvos junto com a memória dele.
- Em servidor de outra pessoa isso não funciona (só a conversa).

## 1. Gerar o .jar (sem instalar nada)
1. Crie um repositório novo no GitHub.
2. Envie TODOS os arquivos desta pasta, mantendo as pastas (inclusive `.github`).
3. Aba **Actions** → espere o "Build" ficar verde → baixe o artifact **mobchat-jar**.
4. Dentro do zip baixado está o `mobchat-1.0.0.jar`. Coloque na pasta `mods` do Forge 1.12.2.

Se o Build ficar vermelho, abra o log e me mande o texto do erro.

## 2. Chave da IA (grátis)
1. Entre em https://aistudio.google.com/apikey e crie uma chave do Gemini.
2. No jogo, abra o chat e digite: `/mobchat key SUA_CHAVE`
3. Olhe para um mob de perto, aperte **G**, escreva e aperte Enter.

## Comandos
- `/mobchat key <chave>`  `/mobchat model <modelo>`  `/mobchat url <url>`  `/mobchat idioma <idioma>`
- `/mobchat esquecer` (olhando para o mob)  `/mobchat status`

Se der erro "model not found", veja o nome atual do modelo no Google AI Studio e use `/mobchat model NOME`.
Serve também qualquer API compatível com OpenAI (OpenRouter, Groq etc.) trocando `url`, `key` e `model`.

## Se der erro de certificado (PKIX / SSL)
O Java 8 antigo que vem no launcher pode não confiar no site da API. Use um Java 8 mais novo
(Temurin 8) nas configurações do launcher.
