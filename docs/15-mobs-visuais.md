# 15 — Mobs visuais

> Adiciona **mobs de verdade** (entidades Vanilla do jogo) às tags animadas do LPExtras.
> O mob aparece ao lado da tag acima da cabeça do jogador, sincronizado com o mesmo relógio da
> animação, e pode seguir a tag, orbitar, flutuar ou girar — tudo **sem AI, sem colisão e sem
> mods no cliente**.

A categoria **Mob** é um efeito como os de item/bloco/símbolo, mas em vez de um Display entity
ela usa uma **entidade Vanilla real** enviada ao cliente por **pacotes NMS de spawn**. Isso
permite que o mob seja exibido com o modelo, textura, variação (raça/bebê/cor) e animação
própria do jogo, como um mob normal que existe no mundo — só que **virtual** (os movimentos são
controlados pelo plugin, não pelo motor de IA do Minecraft).

## Como funciona

- O plugin **cria uma entidade virtual** (via `World#createEntity`) em memória, **fora do mundo
  físico**: ela não aparece na contagem de entidades, não tem AI, não sofre colisão, não cai nem
  interage com o mundo. É um "modelo móvel" puramente visual.
- Essa entidade é **spawned para o cliente** que vê o jogador usando os **pacotes de spawn
  Vanilla** (`ClientboundAddEntityPacket` + `SetEntityDataPacket` + `UpdateAttributesPacket`),
  que o Minecraft já entende — não há nenhum mod no cliente.
- A **posição da entidade é atualizada continuamente** para acompanhar a tag: a posição-alvo
  calculada a cada tick é **aplicada à entidade** (`setPosRaw`) e o plugin envia pacotes de
  **movimento/rotação/teleportação** a cada quadro em que há alterações, usando os pacotes Vanilla
  (`MoveEntity`, `RotateHead`, `EntityPositionSyncPacket`/`TeleportEntityPacket`). O pacote de
  posição é construído **a partir da entidade**, por isso a posição-alvo precisa ser aplicada
  antes do sincronismo.
- A entidade é **escondida do mundo** (nenhum jogador "de verdade" a vê na contagem) e só é
  **visível para os observadores configurados**. Quando ninguém vê o jogador, o mob é
  **desaparecido** (removido via `RemoveEntitiesPacket`) para economizar recursos.

## Requisitos

- **Paper** (requer a camada de pacotes NMS — o plugin detecta automaticamente e usa os pacotes
  corretos da versão).
- **LuckPerms** (dependência obrigatória do plugin).
- O **Mob Packets** precisa estar **habilitado** (veja `config.yml` abaixo).

> A categoria **Mob** só é renderizada se os **pacotes de mob** estiverem disponíveis na
> versão do Paper. O LPExtras verifica isso na inicialização e, se não estiver, **desliga a
> categoria com um aviso** no console — o restante do plugin continua funcionando normal.

## Configuração (`config.yml`)

Dentro da seção de efeitos:

```yaml
effects:
  mobs:
    enabled: true        # Liga/desliga a categoria de mobs visuais
    packets: true        # Usa pacotes NMS para renderizar (requer Paper; mantenha true)
    max-per-player: 4    # Número máximo de mobs visuais por jogador (proteção de desempenho)
```

- **`enabled`**: desligue para esconder a categoria **Mob** do editor sem removê-la dos efeitos
  existentes.
- **`packets`**: se `false`, a categoria Mob não é renderizada (os efeitos ficam inativos).
- **`max-per-player`**: limite de mobs visuais **por jogador observado**, evitando sobrecarga
  em grupos com muitos efeitos.

## Usando a categoria Mob

A categoria **Mob** aparece no **Editor visual** como um efeito do tipo Mob, exatamente como
item/bloco/símbolo. Para adicionar um mob a uma tag:

1. Abra **`/elp` → Visual** → selecione o grupo → **Efeitos**.
2. Adicione um efeito do tipo **Mob**.
3. No **catálogo de mobs**, escolha uma categoria (Animais, Passivas especiais, Criaturas
   neutras, Criaturas hostis, Criaturas especiais), use a **busca** (nome ou ID) para
   filtrar e navegue pelas **páginas** até encontrar o mob.
4. Selecione o mob — ele pode estar em qualquer página ou categoria.
5. Ajuste as opções do editor (veja abaixo) e **Salvar**.

O mob aparecerá ao lado da tag, sincronizado com a animação.

## Catálogo de mobs

O LPExtras inclui um **catálogo com 82 mobs (1.21.1) / 90 mobs (26.3)** spawneáveis, divididos
em **5 categorias**:

| Categoria | Exemplos | 1.21.1 | 26.3 |
|-----------|----------|:------:|:----:|
| **Animais** | vaca, porco, galinha, cavalo, ovelha... | 21 | 21 |
| **Passivas especiais** | Allay, Sniffer, tartaruga, axolote, papagaio, golfinho... | 12 | 15 |
| **Criaturas neutras** | aranha, caveiro, endermita, golem de ferro... | 13 | 13 |
| **Criaturas hostis** | zombie, creeper, esqueleto, bruxa, wither skeleton... | 31 | 36 |
| **Criaturas especiais** | Ender Dragon, Wither, criaturas boss... | 5 | 5 |

O catálogo só inclui **entidades spawneáveis** — aquelas que o Minecraft permite criar via
`World#createEntity`, garantindo que o mob virtual seja criado sem erro.

No menu de seleção, o catálogo conta com **busca por nome ou ID**, separação por **categorias**
e **paginação** completa — todos os mobs da categoria (e da busca) são acessíveis, não apenas
os da primeira página. A busca, as categorias e a paginação funcionam juntos e a seleção pode
ser feita em qualquer página.

## Editor do mob (opções)

No editor da categoria Mob você ajusta:

- **Comportamento** — como o mob se move em relação à tag:
  - **Estático** — parado na posição configurada, preso à tag.
  - **Flutuando suavemente** — oscilação vertical suave e natural.
  - **Acompanhando a tag** — posicionado ao lado da tag (largura automática) com flutuação sutil.
  - **Girando** — gira continuamente no próprio eixo horizontal.
  - **Órbita suave** — circula suavemente ao redor da tag.
  - **Travessia horizontal** — percorre suavemente a largura da tag.

- **Orientação** — direção do corpo/cabeça:
  - **Acompanhar jogador**, **Olhar para quem vê**, **Ângulo fixo**, **Direção do movimento**.

- **Visibilidade** — quem vê o mob:
  - **Padrão do servidor**, **Apenas outros jogadores**, **Apenas o próprio jogador**,
    **Com permissão** (`lpextras.mobs.see`).

- **Deslocamentos 3D**: **Deslocamento horizontal (ox)**, **Distância frontal (oz)**,
  **Altura relativa à tag**, **Escala**.

- **Animação própria**: liga/desliga a animação do mob (quando o mob possui animação própria
  no jogo) e seleciona a **animação**.

- **Variações** — quando o mob suporta:
  - **Bebê/adulto**.
  - **Variante principal** (ex.: raça do cavalo, tipo de minecraft:...).
  - **Variante secundária**.
  - **Cor principal / Cor secundária** (para mobs tintidos, como axolotes).

- **Contorno brilhante (glow)** e **Ativo** (liga/desliga o efeito).

## Compatibilidade de versões

A camada de pacotes é **por versão**, e o LPExtras detecta e usa o pacote correto:

- **`EntityPositionSyncPacket`** (`ClientboundEntityPositionSyncPacket.of`) em **1.21.2+**.
- **`TeleportEntityPacket`** (`ClientboundTeleportEntityPacket`) em **1.21.0–1.21.1**.
- **`PlayerTeam.setColor`**: `Optional<TeamColor>` em **26.x** / `ChatFormatting` em **1.21.x**.

Tudo isso é resolvido **por reflexo na inicialização**, com fallbacks automáticos — um único
`.jar` funciona do **Paper 1.21 até 26.3**.

## Desempenho e segurança

- **Sem AI, sem colisão, sem gravidade indesejada**: o mob virtual é criado com
  `NoAI`, `NoGravity`, `Silent`, `Invulnerable`. Não há impacto no mundo nem em desempenho
  de AI.
- **Sem mods no cliente**: usa apenas **pacotes Vanilla** que o Minecraft já entende.
- **Renderizado somente para observadores**: o mob só existe (e é spawned) para quem está vendo
  o jogador; sem observadores, o mob é **desaparecido**.
- **Limite por jogador** (`max-per-player`) protege servidores com muitos efeitos.

## Verificando o funcionamento

Rode pelo console:

```
elp debug selftest
```

A parte **Mobs** do autoteste verifica:

- Se os **pacotes de mob** estão disponíveis na versão.
- O **catálogo** (total de mobs e categorias).
- Cria **entidades virtuais** e confirma que **nenhuma aparece no mundo** (sem AI/colisão).
- Contagem de **variações/animações/bebês**.
- A **segurança sem-IA** (gravidade e silencioso) em um mob de exemplo.

Resultado esperado: todas as linhas com **✔** e `Pacotes de mob: disponíveis`.

## Notas

- O **PlaceholderAPI** é **opcional** — os placeholders `%lpextras_*%` continuam disponíveis
  quando ele está instalado.
- A categoria **Mob** depende dos **pacotes NMS**; em versões do Paper em que os pacotes não
  estão disponíveis, o plugin **desliga a categoria com aviso**, sem afetar o resto.
