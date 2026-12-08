# 8. Presets

Um **preset** é um modelo de visual (gradiente + efeitos) que você aplica a qualquer grupo.
Ao aplicar, o **texto da tag do grupo é mantido** — só o estilo muda
(a menos que o preset tenha `keep-text: false`).

## Presets incluídos

O `presets.yml` já vem com **24 presets prontos**. Veja todos com prévia colorida no chat:
**`/elp preset list`**.

### Temas visuais

| ID | Nome | Gradiente | Efeito |
|---|---|---|---|
| `sword_sweep` | **Sword Sweep** | Horizontal vermelho → preto, 3 s | Espada de netherite atravessando a tag (`SWEEP`), glow com cor sincronizada |
| `snowfall` | **Snowfall** | Horizontal branco → azul-gelo, 4 s | Flocos `❄` caindo ao redor da tag (`FALL`) |
| `aurora` | **Aurora** | Diagonal verde/ciano/violeta, 5 s | Estrelinhas `✦` em espiral (`SPIRAL`) com a cor do gradiente |
| `neon` | **Neon** | Pulsante rosa/ciano, 1,6 s | Símbolo circulando a tag (`CIRCULAR`) |
| `eclipse` | **Eclipse** | Brilho preto/dourado, 3 s | Orbe orbitando (`ORBITAL`) |
| `fire_trail` | **Fire Trail** | Horizontal fogo, 2 s | Pó de blaze atravessando a tag |
| `void` | **Void** | Cíclico roxo escuro, 4 s | Fragmentos roxos `✧` orbitando |
| `pulse` | **Pulse** | Pulsante, cor única, 2 s | — (discreto, só o texto) |
| `rainbow` | **Rainbow** | Horizontal 7 cores, 3 s | — (arco-íris contínuo) |
| `golden_orbit` | **Golden Orbit** | Brilho dourado, 2,5 s | Maçã dourada orbitando a tag |

### Membro

| ID | Nome | Visual |
|---|---|---|
| `membro_verde` | **Membro verde** | Tag verde com brilho, estrelinhas `✦` circulando, brilho orbitando e folhinhas caindo (Text Display, o mais leve) |
| `membro_leve` | **Membro leve** | Tag verde com brilho e só duas estrelinhas circulando |

### Cargos (staff)

| ID | Nome | Visual |
|---|---|---|
| `staff_dono` | **Dono** | Sombra negra indo e voltando no vermelho, espada erguida com contorno rubro, obsidianas orbitando e brasas caindo |
| `staff_dev` | **Dev** | Verde por etapas estilo monitor, chuva de 1 e 0 estilo Matrix, debug stick circulando e bloco de comando saltando |
| `staff_admin` | **Admin** | Corrente amarela oscilando, mace pulsando, raios cruzando e glowstone subindo em espiral |
| `staff_moderador` | **Moderador** | Onda azul calma, escudos orbitando, sentinelas patrulhando e sirene azul piscando |
| `staff_helper` | **Helper** | Tons de pôr do sol, lanterna flutuando, corações circulando e bússola orbitando |

### Ranks

| ID | Nome | Visual |
|---|---|---|
| `rank_supremo` | **Supremo** | Chamas correndo pela tag em itálico, tornado de brasas, cargas de fogo orbitando e núcleo de magma girando |
| `rank_master` | **Master** | Ouro metálico com reflexo branco, totem coroando a tag e chuva de blocos de ouro |
| `rank_plus` | **Plus** | Ametista em diagonal, cristal girando acima da tag, fragmentos em halo e rastro mágico |
| `rank_vip_guloso` | **VIP Guloso** | Listras de bala de menta, fatias de melancia saltitando, bolo orbitando e açúcar caindo |
| `rank_allow` | **Allow** | Ciano cristalino, farol girando, diamantes subindo e halo de cristais |
| `rank_midia` | **Mídia** | Roxo/azul trocando como canais, disco de vinil girando, holofotes orbitando e notas musicais |
| `rank_booster` | **Booster** | Rosa pulsando, foguete atravessando, gema rosa pulsando e brilhos caindo |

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
