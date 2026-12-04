# 8. Presets

Um **preset** é um modelo de visual (gradiente + efeitos) que você aplica a qualquer grupo.
Ao aplicar, o **texto da tag do grupo é mantido** — só o estilo muda
(a menos que o preset tenha `keep-text: false`).

## Presets incluídos

| ID | Nome | Gradiente | Efeito |
|---|---|---|---|
| `sword_sweep` | **Sword Sweep** | Horizontal vermelho → preto, 3 s | Espada de netherite atravessando a tag (`SWEEP`), glow com cor sincronizada |
| `snowfall` | **Snowfall** | Horizontal branco → azul-gelo, 4 s | Flocos `❄` caindo ao redor da tag (`FALL`) |
| `aurora` | **Aurora** | Diagonal verde/ciano/violeta, 5 s | Estrelinhas `✦` em espiral (`SPIRAL`) com a cor do gradiente |
| `neon` | **Neon** | Pulsante rosa/ciano, 1,6 s | Símbolo circulando a tag (`CIRCULAR`) |
| `eclipse` | **Eclipse** | Brilho preto/dourado, 3 s | Olho do Ender orbitando (`ORBITAL`) |
| `fire_trail` | **Fire Trail** | Horizontal fogo, 2 s | Pó de blaze atravessando a tag |
| `void` | **Void** | Cíclico roxo escuro, 4 s | Fragmentos roxos `✧` orbitando |
| `pulse` | **Pulse** | Pulsante, cor única, 2 s | — (discreto, só o texto) |
| `rainbow` | **Rainbow** | Horizontal 7 cores, 3 s | — (arco-íris contínuo) |
| `golden_orbit` | **Golden Orbit** | Brilho dourado, 2,5 s | Maçã dourada orbitando a tag |

Veja todos com prévia colorida no chat: **`/elp preset list`**.

## Aplicando

**Pelo painel:** `/elp` → **Presets** → clique no preset → escolha o **Grupo de destino** →
**✔ Aplicar ao grupo**. Ou: Visual do grupo → **★ Aplicar preset**.

**Por comando:**

```
/elp preset apply sword_sweep dono
```

## Criando um preset

### A partir de um grupo (recomendado)

1. Monte o visual num grupo pelo editor (ver [Editor visual](05-editor-visual.md)).
2. Visual do grupo → **✔ Salvar como preset**.
3. Informe **ID** (até 32 caracteres: `a-z`, `0-9`, `_`, `-`), **descrição** e se, ao aplicar, deve **manter o texto** do
   grupo de destino.

### Do zero, no arquivo

Edite `presets.yml` e rode `/elp reload`:

```yaml
presets:
  gelo_eterno:
    description: "Cristais de gelo orbitando"
    tag:
      colors: ["#E0FFFF", "#7FDBFF", "#0074D9"]
      mode: HORIZONTAL
      cycle: 3.5
      bold: true
    effects:
      - type: BLOCK
        material: BLUE_ICE
        movement: ORBITAL
        count: 2
        cycle: 4.0
        scale: 0.18
        spin: 90
        spin-axis: Y
      - type: TEXT
        text: "❄"
        movement: FALL
        count: 4
        cycle: 3.2
        scale: 0.55
        sync-color: false
        color: "#E0FFFF"
```

## Exportar e importar (compartilhar entre servidores)

```
/elp preset export gelo_eterno     → plugins/LPExtras/presets/export/gelo_eterno.yml
```

Copie o arquivo para `plugins/LPExtras/presets/import/` do outro servidor e rode:

```
/elp preset import
```

Ou pelo painel: **Presets** → **⇩ Importar presets** → clique no arquivo.
Um arquivo pode conter vários presets (sob a chave `presets:`) ou um único preset solto na raiz
(com `tag:` no topo — o ID será o nome do arquivo).
Se já existir um preset com o mesmo ID, ele é substituído.

## Excluindo

Painel → **Presets** → preset → **✖ Excluir preset**. Grupos que usaram o preset **não** são
afetados: aplicar um preset copia os valores para o perfil do grupo.

## Presets de Natal (prontos para importar)

O arquivo `natal.yml` (no pacote de configurações, em `plugins/LPExtras/presets/import/`) traz três presets:

| Preset | Visual |
|---|---|
| `natal_supremo` | O mais completo: gradiente vermelho/branco/dourado na tag **e no nome**, estrela dourada no topo, 2 presentes (caixas vermelhas) orbitando, 2 flocos ❄ girando, estrela cadente dourada, pisca-pisca `●` em espiral e nevasca `❄` |
| `natal` | Gradiente vermelho → branco → verde correndo, neve caindo, estrela dourada flutuando acima da tag e "pisca-pisca" (luzinhas `●` nas cores da tag) girando |
| `natal_bengala` | Listras vermelho/branco trocando por etapas (bengala doce), floco ❄ girando e neve leve |

1. Coloque `natal.yml` em `plugins/LPExtras/presets/import/`.
2. `/elp preset import` → "Importados: natal_supremo, natal, natal_bengala".
3. **Antes de aplicar, guarde o visual atual:** `/elp` → Grupos → (grupo) → Visual → **Salvar como preset**
   (ex.: `dono_normal`). Ou faça uma cópia do `visuals.yml`.
4. `/elp preset apply natal dono` (o texto da tag do grupo é mantido).
5. Depois do Natal: `/elp preset apply dono_normal dono`.

Testado no Paper 1.21.1: todos aplicam sem avisos; `natal_supremo` = 6 efeitos, 7 entidades por jogador
(4 textos + 3 itens), ~0,3 ms/tick de CPU; `natal` = 3 efeitos (2 entidades de texto por jogador),
`natal_bengala` = 2 efeitos.


## Efeitos para o MEMBRO (`membro.yml`)

O perfil `default` vem **sem efeitos**. Há dois presets **embutidos no plugin** (também no arquivo
`membro.yml`) que mantêm o texto da tag (`keep-text: true`) e usam só **símbolos** (Text Display),
o tipo de efeito mais leve.

| Preset | Visual | Entidades por membro |
|---|---|---|
| `membro_verde` | Tag verde com brilho, estrelinhas `✦` circulando, um brilho `✧` orbitando e folhinhas `❀` caindo | 1 tag + 6 símbolos |
| `membro_leve` | Tag verde com brilho e só duas estrelinhas `✦` circulando | 1 tag + 2 símbolos |

```
/elp preset apply membro_verde default
```

Não é preciso importar nada: presets embutidos novos aparecem sozinhos mesmo em instalações
antigas, cujo `presets.yml` não tem esses presets.

## Preset MAGNATA (`magnata.yml`)

O arquivo `magnata.yml` (no pacote de configurações, em `plugins/LPExtras/presets/import/`) traz:

| Preset | Visual |
|---|---|
| `magnata` | **Verde:** tag `♛ MAGNATA ♛` em esmeralda metálica com brilho passando (no nome também), coroa, 3 esmeraldas orbitando, 2 cifrões `$` girando, estrela verde cortando a tag, espiral `✦` e chuva de cifrões |
| `magnata_ouro` | A versão **dourada**: ouro metálico, coroa, barras de ouro, esmeraldas, diamante e gotas de ouro caindo |

Os dois aplicam também o texto da tag (`keep-text: false`). Para usar:
`/elp preset import` e depois `/elp preset apply magnata magnata`.

## Presets dos cargos EgoBank (`egobank.yml`)

Há 14 presets, um por cargo, com **no máximo 2 efeitos** cada, para não poluir a tela. São só
itens e símbolos vanilla, então funcionam sem resource pack. Ids: `ego_dono`,
`ego_permissoes_dono`, `ego_dev`, `ego_admin`, `ego_mod`, `ego_helper`, `ego_egosupremo`,
`ego_streamer`, `ego_master`, `ego_plus`, `ego_vip_guloso`, `ego_allow`, `ego_booster` e
`ego_membro`. Os comandos para aplicar estão no topo do arquivo, por exemplo:
`/elp preset apply ego_dono dono`.
