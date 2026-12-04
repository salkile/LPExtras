# 2. Configuração

Três arquivos em `plugins/LPExtras/`. Depois de editar à mão, use **`/elp reload`**.
Quase tudo também pode ser editado dentro do jogo pelo `/elp` (não precisa mexer em arquivo).

Todas as cores e textos aceitam **MiniMessage** (`<red>`, `<#FF00AA>`, `<b>`, `<gradient:...>`).
Também são aceitos os códigos legados do LuckPerms (`&c`, `&l`, `&#FF00AA`) nos prefixos lidos do LP.

---

## config.yml

### Prefixo

```yaml
prefix: "<gradient:#7F5AF0:#2CB67D><b>LPExtras</b></gradient> <dark_gray>»</dark_gray> "
```

### interface

| Chave | Padrão | Descrição |
|---|---|---|
| `mode` | `AUTO` | `AUTO` = Dialogs quando disponíveis, senão baú · `DIALOG` = força Dialogs (cai para baú se não suportado) · `CHEST` = sempre baú |
| `page-size` | `24` | Itens por página nas listas (grupos, permissões, membros) |
| `click-sound` | `ui.button.click` | Som vanilla ao clicar. Vazio = sem som |

### visual

| Chave | Padrão | Descrição |
|---|---|---|
| `enabled` | `true` | Liga/desliga todo o motor visual |
| `group-selection` | `HIGHEST_WEIGHT` | `HIGHEST_WEIGHT` = grupo de maior peso que tenha visual ativo · `PRIMARY` = só o grupo primário do LP |
| `view-distance` | `48` | Distância (blocos) em que outros veem as animações. Sem ninguém por perto, a animação pausa |
| `transform-interval` | `2` | Ticks entre keyframes de movimento dos itens (o cliente interpola entre eles) |
| `text-interval` | `2` | Ticks entre atualizações do gradiente da tag |
| `client-mount` | `true` | **Seguimento rígido**: a tag e os efeitos ficam presos à cabeça como um nametag vanilla, sem atraso nem balanço (montados só no cliente de quem olha; no servidor nada muda, então teleportes entre mundos e portais funcionam normalmente). Veja [07](07-efeitos-movimentos.md#como-a-tag-e-os-efeitos-seguem-o-jogador-seguimento-rígido) |
| `follow-smoothing` | `2` | Só vale com `client-mount: false`: suavização (ticks, 0–59) do seguimento por teleporte |
| `max-entities-per-player` | `12` | Limite de entidades de exibição por jogador |
| `fullbright` | `true` | Entidades sempre iluminadas (não escurecem à noite/cavernas) |
| `preview-seconds` | `15` | Duração da pré-visualização |

> **Empate de peso:** em `HIGHEST_WEIGHT`, se dois grupos têm o mesmo peso, o grupo `default`
> sempre perde. Mesmo assim, recomendamos definir pesos no LuckPerms
> (`/lp group vip setweight 20`) para deixar a ordem explícita.

#### visual.nametag

| Chave | Padrão | Descrição |
|---|---|---|
| `mode` | `ABOVE` | `ABOVE` = tag animada **acima** do nome vanilla (mais compatível) · `REPLACE` = esconde o nome vanilla e mostra `tag + nome` animados · `OFF` = sem tag na cabeça (efeitos continuam) |
| `above-offset` | `0.55` | Altura extra no modo ABOVE |
| `replace-offset` | `0.28` | Altura extra no modo REPLACE |
| `show-own` | `false` | O jogador vê a própria tag/efeitos (em 3ª pessoa) |
| `hide-when-sneaking` | `true` | Esconde a tag quando o jogador agacha (como o nome vanilla) |
| `format` | `<tag> <name>` | Formato no modo REPLACE |
| `background` | `00000000` | Fundo da tag (ARGB hex). `00000000` = transparente, `40000000` = sombra leve |
| `shadow` | `true` | Sombra no texto |
| `see-through` | `false` | Visível através de blocos |

### chat

```yaml
chat:
  enabled: true
  format: "<tag> <name><dark_gray> » </dark_gray><white><message>"
  readable-colors: true
```

Placeholders: `<tag>` (tag do grupo com **o mesmo gradiente, modo e negrito da tag acima da
cabeça**, congelada no quadro da animação daquele instante, do mesmo relógio da tag e do TAB),
`<name>` (nome com a cor/gradiente do grupo) e `<message>`. A mensagem em si nunca é colorida.

`readable-colors: true` clareia **só o necessário** as cores muito escuras da tag (ex.: preto e
roxo-escuro de um gradiente "eclipse"), para que não sumam no fundo escuro do chat. O tom do
gradiente é mantido, e cores normais não são alteradas.

Se você já usa outro plugin de chat (EssentialsChat, LPC, VentureChat, ChatControl…), desative
`enabled` e use `%lpextras_tag_chat%` no formato dele.

### tablist

```yaml
tablist:
  enabled: true
  interval: 2                  # a cada quantos ticks verifica se o quadro mudou
  format: "<tag> <name>"
  frames-per-cycle: 20         # quadros por ciclo de cores (máx. 10 quadros/s)
  max-packets-per-second: 2000 # teto de pacotes de lista/s (servidores cheios)
  readable-colors: true        # clareia cores muito escuras no fundo da lista
```

A lista TAB mostra a **mesma animação** da tag (Sweep, Brilho, Horizontal...) numa linha só. Tags
de várias linhas viram uma linha, unidas por espaço. O ciclo de cores é dividido em
`frames-per-cycle` quadros, e um pacote só é enviado quando o quadro **muda** de verdade. Assim a
animação fica suave, sem piscar e sem atualizações desnecessárias (gradientes `STATIC` não geram
nenhuma). Com o plugin TAB instalado, veja [10-compatibilidade.md](10-compatibilidade.md).

### compatibility

| Chave | Padrão | Descrição |
|---|---|---|
| `disable-tablist-with-tab-plugin` | `true` | Com o plugin TAB instalado, o LPExtras não mexe na tablist |
| `force-above-with-tab-plugin` | `true` | Com TAB instalado e nametag em REPLACE, volta para ABOVE (evita briga de times de scoreboard) |
| `placeholderapi` | `true` | Registra os placeholders `%lpextras_*%` |

### debug

`debug: true` exibe mais detalhes no console (erros de renderização, fallback de Dialog etc.).

---

## visuals.yml

Um perfil por grupo. A chave é o **nome do grupo no LuckPerms** (minúsculo).

```yaml
groups:
  dono:
    enabled: true
    tag:
      text: "✦ DONO ✦"           # vazio = usa o prefixo do LuckPerms (sem códigos de cor)
      colors: ["#FF1E1E", "#B00000", "#3A0000", "#0A0A0A", "#3A0000", "#B00000"]
      mode: HORIZONTAL            # veja 06-gradientes.md
      cycle: 3.0                  # segundos para uma volta completa de cores
      spread: 1.0                 # quantas "voltas" do gradiente cabem no texto
      direction: RIGHT            # RIGHT ou LEFT
      bold: true
      italic: false
      loop: true                  # true = ciclo contínuo; false = vai e volta
      name-gradient: false        # aplica o gradiente também ao nome do jogador
      name-color: "#FFD6D6"       # cor do nome quando name-gradient = false
      shine-color: "#FFFFFF"      # só modo SHINE
      step-transition: 0.25       # só modo STEPS (0 = troca seca, 1 = transição total)
      scale: 1.0                  # tamanho da tag acima da cabeça
    effects:
      - type: ITEM                # ITEM, BLOCK ou TEXT
        material: NETHERITE_SWORD
        movement: SWEEP           # veja 07-efeitos-movimentos.md
        cycle: 2.6
        scale: 0.5
        tilt: -45
        glow: true
        sync-color: true
```

Campos completos de um efeito:

| Campo | Padrão | Descrição |
|---|---|---|
| `type` | `ITEM` | `ITEM`, `BLOCK`, `TEXT` (configs antigas: `PARTICLE` é ignorado e `SNOWFALL` vira símbolo `❄` com `FALL`) |
| `material` | `NETHERITE_SWORD` | Item ou bloco (nome do Material do Bukkit) |
| `head-owner` | `%owner%` | Para `PLAYER_HEAD`: nome do dono da cabeça (`%owner%` = o próprio jogador) |
| `text` | `★` | Para `TEXT`: símbolo/texto exibido |
| `movement` | `HORIZONTAL` | Movimento (13 embutidos + registrados via API) |
| `cycle` | `3.0` | Segundos por ciclo de movimento |
| `speed` | `1.0` | Multiplicador de velocidade |
| `height` | `0.0` | Altura relativa ao centro da tag (−1.5 a 1.5) |
| `distance` | `0.0` | Amplitude/raio (0 = automático pela largura da tag) |
| `scale` | `0.4` | Tamanho |
| `tilt` | `0.0` | Inclinação fixa em graus |
| `spin` | `0.0` | Rotação contínua (graus/segundo) |
| `spin-axis` | `Z` | Eixo da rotação: `Z` (plano da tela), `Y` (vertical), `X` |
| `count` | `1` | Cópias distribuídas no ciclo (ex.: 3 estrelas orbitando) |
| `glow` | `false` | Contorno brilhante |
| `sync-color` | `true` | Cor do glow/símbolo acompanha o gradiente da tag |
| `color` | — | Cor fixa quando `sync-color: false` |
| `enabled` | `true` | Liga/desliga o efeito sem apagá-lo |

---

## presets.yml

Mesmo formato de um perfil, com `description` e opcionalmente `keep-text`:

```yaml
presets:
  meu_preset:
    description: "Minha animação"
    keep-text: true      # ao aplicar, mantém o texto da tag do grupo de destino
    tag: { colors: ["#FF0000", "#0000FF"], mode: CYCLIC, cycle: 4.0 }
    effects:
      - { type: TEXT, text: "✦", movement: ORBITAL, cycle: 3.0, count: 2, scale: 0.6 }
```

Veja [08-presets.md](08-presets.md).
