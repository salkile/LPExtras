# 7. Efeitos e movimentos

> **1.1.0:** o sistema de partículas foi **removido**. Todos os efeitos agora usam entidades de
> exibição nativas (Item/Block/Text Display). Elas ficam presas ao jogador como a tag, e não dependem
> da opção "Partículas" do cliente. Configs antigas são convertidas sozinhas (veja
> [Migração](#migração-de-configs-antigas-10x)).

## Tipos de efeito

| Tipo | Entidade | Exemplos | Observações |
|---|---|---|---|
| **Item** (`ITEM`) | Item Display | Espadas, `NETHER_STAR`, `TOTEM_OF_UNDYING`, cabeças (`PLAYER_HEAD` com `%owner%`), `CREEPER_HEAD` | Aceita glow, rotação e inclinação |
| **Bloco** (`BLOCK`) | Block Display | `AMETHYST_CLUSTER`, `BEACON`, `DIAMOND_BLOCK`, `SEA_LANTERN` | Bloco em miniatura, com o mesmo comportamento do Item |
| **Símbolo** (`TEXT`) | Text Display | `★` `✦` `✧` `◆` `❄` `❀` `♛` `⚡` `❤` | A cor segue o gradiente (se sincronizado). Aceita fade (transparência) |

> Dica: para o visual de **neve/pétalas caindo**, use um **Símbolo** (`❄`, `❀`, `✿`) com o
> movimento **`FALL`** e de 3 a 6 cópias.

## Os 13 movimentos

| Movimento | Descrição | Uso típico |
|---|---|---|
| `STATIC` | Parado na posição configurada (use altura/distância para posicionar) | Coroa fixa sobre a tag |
| `HORIZONTAL` | Atravessa a tag de um lado ao outro (vai e volta) | Estrela deslizando |
| `VERTICAL` | Sobe e desce | Seta indicando |
| `ORBITAL` | Circula a cabeça (passa na frente e atrás) | Orbes, estrelas, "anéis" |
| `PULSE` | Aumenta e diminui suavemente | Coração pulsando |
| `ROTATE` | Gira no próprio eixo | Item girando acima da tag |
| `FLOAT` | Sobe e desce com leve balanço | Cabeça flutuante |
| `SWEEP` | Percorre a tag e desaparece no fim (como um corte) | **Sword Sweep** |
| `BOUNCE` | Percorre a tag quicando | Slime/bola quicando |
| `CIRCULAR` | Circula a tag no plano da tela (sempre visível de frente) | Estrelinhas contornando a tag |
| `FADE` | Aparece e desaparece gradualmente | Símbolo "respirando" |
| `SPIRAL` | Espiral subindo ao redor da cabeça | Aura |
| `FALL` *(novo)* | Cai suavemente da tag até o peito, balançando, e some nas pontas | Neve `❄`, pétalas `❀` |

Outros plugins podem registrar movimentos extras pela [API](12-api.md). Eles aparecem sozinhos na
lista do editor.

### Parâmetros que mais importam

- **Distância/raio = 0** calcula a amplitude pela largura da tag (tags longas têm movimento mais
  largo).
- **Ciclo** e **Velocidade** se multiplicam: ciclo de 3 s com velocidade 2 dá 1,5 s por volta.
- **Quantidade de cópias** espalha N cópias por igual ao longo do ciclo (3 estrelas em `ORBITAL`
  ficam a 120° uma da outra).
- **Altura** sobe ou desce o efeito em relação ao centro da tag.
- **Inclinação** + **Rotação contínua** no eixo `Z` fazem uma espada "rodopiar" de frente. No
  eixo `Y`, o item gira como um troféu.

## Combinações prontas

| Ideia | Configuração |
|---|---|
| Espada cortando | Item `NETHERITE_SWORD`, `SWEEP`, ciclo 2,6, escala 0,5, inclinação −45, glow, sync |
| Coroa flutuando | Item `GOLDEN_HELMET`, `FLOAT`, altura 0,35, escala 0,45, rotação 60°/s no eixo Y |
| Anel de estrelas | Símbolo `✦`, `CIRCULAR`, ciclo 3, 2 cópias, escala 0,55, sync |
| Orbe do vazio | Item `ENDER_EYE`, `ORBITAL`, 2 cópias |
| Coração | Símbolo `❤`, `PULSE`, altura 0,3, sync |
| Aura subindo | Símbolo `✧`, `SPIRAL`, ciclo 4, 2 cópias, escala 0,6 |
| Neve | Símbolo `❄`, `FALL`, ciclo 3,2, 5 cópias, escala 0,6, cor `#FFFFFF` |
| Pétalas | Símbolo `❀`, `FALL`, ciclo 3,6, 3 cópias, escala 0,45, cor `#FFB7D5` |

## Como a tag e os efeitos seguem o jogador (seguimento rígido)

Desde a 1.1.0 a tag e os efeitos ficam **presos à cabeça** como um nametag vanilla, sem atraso,
balanço ou oscilação, mesmo voando de elytra, correndo ou com o servidor lento.

**Como funciona:** para cada jogador que está olhando, o LPExtras manda ao cliente dele um pacote
de "passageiros" dizendo que as entidades da tag estão montadas no jogador. A partir daí é o
**próprio jogo do cliente** que as desenha junto com o modelo do jogador, a cada frame, igual ao
nome vanilla. O servidor não precisa mais teleportar nada a cada tick.

- **No servidor, as entidades não são passageiros de verdade.** Teleportes entre mundos, portais,
  `/tp`, `/spawn`, `/home` de outros plugins, montarias e mortes funcionam como antes. O Paper
  recusa teleportar entre mundos um jogador com passageiros reais; aqui esse problema não existe.
- As posições dos efeitos (órbita, sweep, queda...) vão como *keyframes* de transformação a cada
  `transform-interval` ticks. O cliente interpola entre eles, então a animação fica fluida a 60+ FPS.
- Efeitos `STATIC` sem rotação recebem **uma única** transformação e depois não geram mais nenhum
  pacote.
- A tag acompanha a pose: agachado ela desce um pouco e nadando/planando fica mais baixa, como o
  nome vanilla.
- Funciona da 1.21 até a 26.x, e com clientes de outras versões via ViaVersion. Se uma versão futura
  do servidor mudar algo interno, o plugin avisa no console e volta sozinho ao modo antigo (seguir
  por teleporte). Você pode forçar esse modo com `visual.client-mount: false`.

Ao trocar de mundo, morrer, ficar invisível, entrar em espectador ou sair do servidor, os efeitos
são escondidos ou removidos sozinhos. Agachado, a tag some (se `hide-when-sneaking`).

### Sem "piscadas" (1.1.1)

O servidor manda de tempos em tempos a posição real das entidades (a cada ~3 s, mesmo paradas, e
quando o plugin as reposiciona enquanto o jogador anda). Na 1.1.0 isso fazia a tag **piscar/saltar**
por um frame: com interpolação de teleporte 0, o cliente "pulava" a entidade para a posição do
servidor antes de recolocá-la na cabeça. Na 1.1.1:

- as entidades montadas usam interpolação de teleporte 3. O cliente só interpola, e a montagem
  recoloca tudo na cabeça no mesmo tick, então não há salto;
- no servidor, as entidades ficam exatamente no ponto de montagem (pés + altura da hitbox). Quando o
  jogador para, um último reposicionamento deixa as duas posições idênticas.

Teste com um cliente que reproduz essa regra do jogo: 1.1.0 = 98 saltos em 30 s; 1.1.1 = 0 (26.3 e 1.21.1).

### Única limitação (discreta)

A altura extra da tag (`above-offset`) e as posições dos efeitos são aplicadas no espaço da câmera,
porque a tag está sempre virada para quem olha (billboard). Olhando de muito cima ou de muito
baixo, a tag fica uns poucos centímetros mais para frente ou para trás em profundidade. Na tela ela
continua exatamente acima da cabeça. Na prática não se percebe. Isso é do próprio Minecraft e não
tem como ser diferente sem resource pack ou mod.

## Migração de configs antigas (1.0.x)

Na primeira inicialização da 1.1.0, sem você precisar fazer nada:

| Antes | Depois |
|---|---|
| Efeito `PARTICLE` | Removido (o resto do visual do grupo continua igual) |
| Efeito `SNOWFALL` | Vira um **Símbolo `❄`** com movimento **`FALL`** (cópias = densidade × 2, de 3 a 6) |
| Campos `particle`, `density`, `wind` | Ignorados e apagados no próximo salvamento |
| Presets embutidos que usavam partículas (`snowfall`, `aurora`, `void`, `membro_verde`, `membro_leve`...) | Trocados pela versão nova, só com símbolos |
| `config.yml`: `particle-interval`, `force-particles`, `own-particles` | Removidos; as novas opções entram com o valor padrão (os comentários são mantidos) |

Antes de alterar, o plugin guarda uma cópia em `visuals-backup-1.0.yml` e `presets-backup-1.0.yml`.
