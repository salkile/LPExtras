# 10. Compatibilidade

## Modos de nametag (tag acima da cabeça)

| Modo | Como funciona | Quando usar |
|---|---|---|
| `ABOVE` (padrão) | A tag animada fica **acima** do nome vanilla. O nome vanilla não é tocado | Quase sempre. Compatível com TAB, plugins de nametag, times de scoreboard, ViaVersion |
| `REPLACE` | Esconde o nome vanilla (time de scoreboard `lpx_hide` com nametag invisível) e mostra `tag + nome` animados | Visual mais limpo, quando **nenhum** outro plugin mexe em nametags/times |
| `OFF` | Sem tag na cabeça; só os efeitos (itens/blocos/símbolos) | Quando outro plugin já desenha a nametag e você quer apenas os efeitos |

> `REPLACE` usa o scoreboard principal. Plugins que colocam o jogador em outro time
> (TAB com nametags, plugins de clã, minigames) "roubam" o jogador do time `lpx_hide` e o nome
> vanilla reaparece. Nesse caso use `ABOVE`.

## TAB (NEZNAMY)

Detectado automaticamente.

| Opção (`compatibility`) | Padrão | Efeito |
|---|---|---|
| `disable-tablist-with-tab-plugin` | `true` | O LPExtras **não** altera a lista TAB — o TAB continua dono dela |
| `force-above-with-tab-plugin` | `true` | Se o modo estiver em `REPLACE`, usa `ABOVE` (o TAB gerencia times) |

Para mostrar a tag animada do LPExtras **dentro** do TAB, use os placeholders do PlaceholderAPI
(o PlaceholderAPI precisa estar instalado; a expansão `lpextras` já vem no plugin).

> Testado com **TAB 6.2.1 + PlaceholderAPI 2.12.3** no Paper 1.21.1: a lista TAB e a nametag
> mostram o gradiente letra por letra (hex), o negrito e a animação; com `%lpextras_name%` o nome
> sai na cor `name-color` do perfil.

**1) `plugins/TAB/config.yml`** — atualização rápida dos placeholders (valor em ms, múltiplo de 50):

```yaml
placeholder-refresh-intervals:
  default-refresh-interval: 500
  "%lpextras_tag%": 50
  "%lpextras_name%": 50
```

Deixe em `50` (o mínimo do TAB). O LPExtras arredonda cada quadro para múltiplos de 50 ms, então
com 50 cada quadro fica na tela sempre o mesmo tempo; com 100 os quadros alternam entre 100 e 200 ms
e a animação parece travada (medido no TAB 6.2.1). O LPExtras também faz o controle de taxa: o ciclo de cores é dividido em
`tablist.frames-per-cycle` quadros (padrão 20, no máximo 10 por segundo), e o texto do
placeholder **só muda quando o quadro muda**. O TAB só envia pacote quando o texto muda, então
não há atualizações à toa nem "piscadas". Em servidores grandes, diminua `frames-per-cycle`
(ex.: 12) em vez de aumentar o intervalo do TAB, assim a animação continua no ritmo certo.

### Como a animação fica no TAB

- **É a mesma animação da tag** (Sweep/Brilho, Horizontal, Pulsante, Por etapas...), com as mesmas
  cores, negrito e direção, calculada com **o mesmo relógio** da tag acima da cabeça e do chat. As
  três ficam sincronizadas.
- O gradiente vai **letra por letra** em hex. Não há limite de 2 cores como no gradiente nativo do
  TAB.
- Tags de várias linhas (`\n`) viram **uma linha**, unidas por espaço, para caber na lista.
- Cores muito escuras são clareadas só o necessário (`tablist.readable-colors`) para continuarem
  legíveis no fundo escuro da lista.
- Gradientes `STATIC` não geram nenhuma atualização.

**2a) `plugins/TAB/groups.yml` — recomendado:** tag animada acima da cabeça feita pelo LPExtras
(`visual.nametag.mode: ABOVE`, com efeitos) e o TAB cuida só da lista:

```yaml
_DEFAULT_:
  tabprefix: ""
  customtabname: "%lpextras_name%"
  tagprefix: ""
  tagsuffix: ""
```

**2b) Alternativa:** tag na **mesma linha** do nome (nametag do TAB). No LPExtras use
`visual.nametag.mode: "OFF"` (os efeitos de itens/blocos/símbolos continuam) e no TAB:

```yaml
_DEFAULT_:
  tabprefix: ""
  customtabname: "%lpextras_name%"
  tagprefix: "%lpextras_tag% "
  tagsuffix: ""
```

Não use `ABOVE` junto com `tagprefix: "%lpextras_tag%"`: a tag apareceria duas vezes.

Inclua seus grupos do LuckPerms na ordenação do TAB (`scoreboard-teams.sorting-types`), ex.:
`"GROUPS:dono,dev,master,admin,mod,vip,default"`.

O que **não** vai para a lista TAB: itens, blocos e símbolos dos efeitos (são entidades no
mundo).

### Sem o plugin TAB (lista nativa)

Com `tablist.enabled: true` e sem o plugin TAB, o próprio LPExtras anima o nome na lista
(`tablist.format`). As regras são as mesmas: um quadro por vez, envio só quando muda, e um teto de
`tablist.max-packets-per-second` (as trocas são distribuídas entre os jogadores quando o servidor
está cheio).

## PlaceholderAPI

Registrado automaticamente quando o PlaceholderAPI está instalado (`compatibility.placeholderapi: true`).
Não é preciso baixar expansão (`/papi ecloud`) — ela vem dentro do plugin.

| Placeholder | Retorno |
|---|---|
| `%lpextras_tag%` | Tag com o gradiente no **quadro atual** da animação, em formato legado com hex (`§x§F§F…`). Feito para TAB/scoreboards: só muda quando o quadro muda |
| `%lpextras_tag_chat%` | A mesma tag no instante exato da mensagem, com `chat.readable-colors`. Use em plugins de chat |
| `%lpextras_tag_mm%` | A mesma tag em **MiniMessage** (para plugins que aceitam MiniMessage) |
| `%lpextras_tag_plain%` | Texto da tag sem cores |
| `%lpextras_name%` | `tag + nome` no formato `tablist.format` (para o `customtabname` do TAB). Sem visual, devolve só o nome |
| `%lpextras_group%` | Grupo cujo visual está ativo |
| `%lpextras_color%` | Cor atual do gradiente em hex (`#FF8800`) — útil para colorir outras coisas em sincronia |
| `%lpextras_mode%` | Nome do modo de gradiente |

Retornam vazio se o jogador não tem visual ativo (exceto `%lpextras_name%`, que devolve o nome).

## Plugins de chat

O chat do LPExtras (`chat.enabled: true`) usa o evento moderno `AsyncChatEvent` do Paper.
Se você já usa **EssentialsChat, LPC, VentureChat, ChatControl, CarbonChat**…:

1. Desative o do LPExtras: `chat.enabled: false`.
2. No formato do outro plugin, use `%lpextras_tag_chat%` (exige PlaceholderAPI).

O `chat.format` do LPExtras aceita placeholders do PlaceholderAPI de outros plugins, por exemplo a
tag do clã: `"<tag> <name> %pclan_tag_color%<dark_gray> » </dark_gray><white><message>"`. Códigos
de cor `&`/`§`/`&#RRGGBB` do valor são respeitados; se o valor vier vazio (jogador sem clã), ele
some junto com o espaço antes dele.

O chat do LPExtras usa **o mesmo estilo da tag** (gradiente, modo, negrito, `name-gradient`),
congelado no quadro da animação do momento da mensagem. Só a tag e o nome recebem cor; o texto da
mensagem continua normal. Cores muito escuras são clareadas (`chat.readable-colors`).

Se o LPExtras e outro plugin de chat estiverem ativos ao mesmo tempo, o que rodar por último
define o formato. Não deixe os dois ligados.

## Sem visual = LuckPerms puro

Jogadores cujo grupo não tem perfil visual ativo não ganham tag animada. No chat do LPExtras,
eles usam o **prefixo do LuckPerms** normalmente.

## Outros plugins de nametag/hologramas

- **DecentHolograms / FancyHolograms / plugins de hologramas:** sem conflito (entidades independentes).
- **Plugins de "nametag" via times de scoreboard** (NametagEdit etc.): use `ABOVE`.
- **Montagem no cliente (seguimento rígido):** usa o pacote padrão de passageiros do Minecraft,
  então ProtocolLib, PacketEvents e ViaVersion o enviam normalmente. Passageiros reais do jogador
  (de outros plugins) são preservados na lista enviada. No servidor nada é montado: teleportes,
  portais, `/tp` e plugins de montaria não são afetados.
- **Plugins de disguise / vanish:** jogadores invisíveis (poção ou vanish que aplica invisibilidade)
  e em espectador têm os efeitos ocultos automaticamente. Para vanish que **não** usa invisibilidade,
  o plugin de vanish esconde o jogador e o LPExtras respeita `canSee` ao escolher quem vê os efeitos.

## ViaVersion / clientes de versões diferentes

- Display entities existem desde a 1.19.4 — clientes 1.19.4+ veem as tags e efeitos.
- Dialogs exigem cliente 1.21.6+. Com clientes mais antigos, use `interface.mode: CHEST`
  (ver [Instalação](01-instalacao.md)).

## Bungee / Velocity / várias instâncias

O LPExtras roda **por servidor Paper**. Use o mesmo `visuals.yml`/`presets.yml` em todos
(copie os arquivos ou exporte/importe presets). Como os dados de permissão ficam no LuckPerms,
as alterações feitas pelo painel são sincronizadas pelo LuckPerms normalmente
(MySQL/MariaDB/PostgreSQL + messaging service).
