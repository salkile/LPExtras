# 13. Solução de problemas

Primeiro passo, sempre: **`/elp debug selftest`** no console e **`/elp debug <jogador>`**.

## O plugin não habilita

| Mensagem no console | Causa / solução |
|---|---|
| `Unknown dependency LuckPerms` / `LuckPerms não encontrado` | Instale o LuckPerms (Bukkit) na pasta `plugins/` |
| `UnsupportedClassVersionError` | Java antigo. Use Java 21+ (Paper 26.x exige Java 25) |
| `NoClassDefFoundError: io/papermc/...` ou `net/kyori/...` | Servidor Spigot/CraftBukkit. Use **Paper** |
| Erro ao ler `visuals.yml`/`presets.yml` | YAML inválido (tabulação, aspas). Valide num verificador de YAML; o console indica a linha |

## A tag não aparece acima da cabeça

1. `/elp debug <jogador>` — veja `perfil` e `rig`:
   - **sem perfil**: o grupo do jogador não tem visual ativo, ou outro grupo de **maior peso**
     está sem visual e `group-selection` é `PRIMARY`. Defina pesos no LuckPerms ou crie o visual.
   - **rig: não**: motor desativado (`visual.enabled`), `nametag.mode: OFF`, ou o jogador está
     invisível/espectador/morto.
2. Lembre-se: **por padrão o próprio jogador não vê a própria tag** (`show-own: false`).
   Teste com outra conta ou use `/elp preview <grupo>`.
3. O jogador pode ter desligado os efeitos com `/elp effects` (só afeta o que **ele** vê).
4. Distância: só quem está a até `view-distance` blocos vê.
5. Agachado: a tag some se `hide-when-sneaking: true`.

## O nome vanilla aparece duplicado / some

- Modo `ABOVE`: o nome vanilla continua (por design) e a tag fica acima dele.
- Modo `REPLACE` e o nome vanilla aparece: outro plugin colocou o jogador num time de scoreboard
  (TAB, NametagEdit, clãs). Use `ABOVE`.
- O nome sumiu depois de remover o LPExtras: o time `lpx_hide` ficou no scoreboard após um crash.
  Rode `/team remove lpx_hide`.

## A tag mostra a cor errada / o grupo errado

- Com `HIGHEST_WEIGHT`, vence o grupo de **maior peso** que tem visual **ativo**. Confira os pesos:
  `/lp group <grupo> info`. Em empate, `default` sempre perde.
- Grupos herdados contam: se `dono` herda `vip`, um dono tem os dois grupos; vence o de maior peso.
- Alterou o LuckPerms por comando? O LPExtras escuta os eventos do LP e atualiza em ~0,1 s.
  Se usa outro servidor/proxy para alterar, confirme que o messaging service do LP está configurado.

## O painel abre como baú e não como Dialog

- Servidor 1.21–1.21.5: esperado (Dialog API não existe). `/elp version` mostra `Dialogs: não (baú)`.
- `interface.mode: CHEST` no config ou `/elp menu chest` naquele jogador → use `/elp menu auto`.
- Se o servidor falhou ao montar/enviar um Dialog, o console mostra
  `Falha ao abrir Dialog nativo — usando menus de baú a partir de agora.` com o erro; o plugin usa
  baú para todos até `/elp reload`/reinício.
- **Cliente antigo via ViaVersion** (anterior à 1.21.6): o Dialog simplesmente não abre no cliente
  (não há erro no servidor). Esse jogador deve usar `/elp menu chest`, ou configure
  `interface.mode: CHEST`.

## No menu de baú, o campo de texto "não faz nada"

Ao clicar num campo de texto, o menu fecha e o chat pede o valor. Digite e envie.
`cancelar` volta ao menu sem alterar; `-` deixa o campo vazio.

## Um efeito "sumiu" depois de atualizar para a 1.1.0

O sistema de partículas foi removido na 1.1.0. Na primeira inicialização, efeitos `PARTICLE` são
descartados e efeitos `SNOWFALL` viram símbolos `❄` caindo (movimento `FALL`). O console mostra um
resumo (`Visuais: N efeito(s) de partícula removido(s)...`), e o arquivo original fica salvo em
`visuals-backup-1.0.yml`. Para repor o visual, adicione um **Símbolo** (`✦`, `✧`, `●`, `❄`) com o
mesmo movimento em `/elp` › Grupos › (grupo) › Visual › Efeitos, ou aplique um preset
(`/elp preset apply membro_verde default`).

Depois de trocar o `.jar`, **reinicie** o servidor (o `/elp reload` não carrega código novo). Se
aparecer `Ambiguous plugin name 'LPExtras'`, há dois jars do LPExtras na pasta: deixe só o novo.

## A tag ou os efeitos não aparecem num grupo

- Rode `/elp debug <jogador>`. Ele mostra o grupo, o perfil, quantos efeitos e entidades o perfil
  tem, quantos jogadores estão vendo e o tipo de seguimento.
- **O grupo `default` (MEMBRO) vem só com a tag, sem efeitos.** Para ter efeitos, rode
  `/elp preset apply membro_verde default` (ou `membro_leve`).
- `max-entities-per-player` (padrão 12) limita tag + efeitos. Efeitos além do limite não são criados.
- Agachado, a tag some (`hide-when-sneaking: true`). Com `show-own: false`, você não vê a própria tag:
  use **F5** com `show-own: true`, `/elp preview <grupo>` ou peça para alguém olhar.

## A tag "pisca", dá glitch ou salta (parado ou andando)

Era um problema da **1.1.0**, corrigido na **1.1.1**. A tag pulava por 1 frame para a posição
que o servidor tinha da entidade, a cada ~3 s parado e a cada poucos blocos andando. Atualize o jar
(apague o 1.1.0) e **reinicie** o servidor. Detalhes em [07](07-efeitos-movimentos.md#sem-piscadas-111).

## A tag fica atrasada, balança ou "flutua" atrás do jogador

Isso acontecia até a 1.0.x (a tag seguia o jogador por teleporte). Desde a 1.1.0 ela fica **presa
à cabeça** como um nametag vanilla (veja [07](07-efeitos-movimentos.md#como-a-tag-e-os-efeitos-seguem-o-jogador-seguimento-rígido)).

- `/elp debug` deve mostrar **`Seguimento da tag: rígido`**. Se mostrar **`por teleporte`**, o
  motivo vem entre parênteses:
  - `desativado no config` → coloque `visual.client-mount: true` e rode `/elp reload`;
  - outro erro → a versão do servidor mudou algo interno. O plugin continua funcionando no modo
    antigo; mande o texto do erro ao relatar o problema. Enquanto isso, `follow-smoothing: 1`
    deixa o modo antigo mais firme.
- Plugins que reescrevem pacotes de passageiros (raro: alguns "anti-cheats" de montaria ou plugins
  de hologramas por pacotes) podem atrapalhar. Teste desativando-os.

## Chat duplicado ou com formato errado

Dois plugins formatando o chat. Desative um: `chat.enabled: false` no LPExtras e use
`%lpextras_tag_chat%` no seu plugin de chat (ver [Compatibilidade](10-compatibilidade.md)).

## A TAB não anima

- O plugin TAB está instalado → o LPExtras não mexe na lista (`disable-tablist-with-tab-plugin`).
  Use `%lpextras_tag%` / `%lpextras_name%` no TAB, com `100` ms em `placeholder-refresh-intervals`
  (veja [10](10-compatibilidade.md)).
- `tablist.enabled: false`.
- O grupo usa o modo `STATIC` → não há animação, por isso a lista não muda (de propósito).
- A animação parece "em degraus" → aumente `tablist.frames-per-cycle` (ex.: 30). Ela é limitada a
  10 quadros por segundo para não gerar pacotes demais.

## Entidades "fantasmas" (tag parada no ar)

Não deve acontecer: as entidades não são persistentes e são removidas em `onDisable`, ao iniciar
e quando entidades antigas são carregadas do disco. Se ver alguma (ex.: após `kill -9` no processo), reinicie
ou rode `/elp reload`. Para remover manualmente:
`/kill @e[type=text_display,nbt={PersistentDataContainer:{"lpextras:rig":1b}}]` (repita para
`item_display` e `block_display`).

Se algum plugin (ClearLag, `/kill @e`) remover as entidades de um jogador ativo, o motor
detecta e as **recria** em poucos segundos (≈1,5 s nos testes).

## Lag

Veja [Desempenho](11-desempenho.md). Resumo: `/elp debug` mostra o custo do motor; se a média
passar de ~1 ms/tick, reduza `view-distance`, aumente os intervalos e diminua efeitos do grupo
com mais jogadores.

## Relatando um problema

Inclua: saída de `/elp version`, `/elp debug`, `/elp debug selftest`, o trecho do console com o
erro e o `visuals.yml` do grupo envolvido.
