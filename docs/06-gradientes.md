# 6. Gradientes animados

## Como funciona (e por que não "pisca")

O LPExtras usa um **relógio global** para as cores: a fase do gradiente é calculada a partir do
horário do servidor, não de um contador por jogador. Consequências:

- **Contínuo:** as cores formam um anel (a última cor transiciona suavemente de volta para a
  primeira). O gradiente nunca "reinicia" nem dá salto no fim de cada ciclo.
- **Sincronizado:** todos os jogadores do mesmo grupo mostram exatamente a mesma cor no mesmo
  instante — na cabeça, na TAB e no chat.
- **Efeitos sincronizados:** efeitos com **Cor sincronizada** usam a cor atual da tag
  (o glow da espada e a cor dos símbolos mudam junto com o texto, e o chat e a lista TAB usam o
  mesmo relógio).
- **Interpolação suave** (smoothstep) entre as cores, sem degraus visíveis.

O autoteste (`/elp debug selftest`) mede o **maior salto de cor entre dois frames consecutivos**
para verificar essa continuidade.

## Os 9 modos

| Modo | Nome no painel | Efeito |
|---|---|---|
| `STATIC` | Estático | Gradiente fixo, sem movimento |
| `HORIZONTAL` | Horizontal | A cor percorre a tag da esquerda para a direita (ou ao contrário, com `direction: LEFT`) |
| `VERTICAL` | Vertical | Transição entre **linhas** — use `\n` no texto para várias linhas |
| `DIAGONAL` | Diagonal | Combina horizontal + vertical |
| `PULSE` | Pulsante | O texto inteiro varia de intensidade |
| `REVERSE` | Reverso | A animação vai e volta ao ponto de origem (ping-pong) |
| `CYCLIC` | Cíclico | O texto inteiro passa por uma sequência contínua de cores (todas as letras com a mesma cor) |
| `STEPS` | Por etapas | Cada cor permanece um tempo e depois transiciona (`step-transition` controla a suavidade) |
| `SHINE` | Brilho | Um brilho (`shine-color`) percorre o texto sobre o gradiente base |

## Parâmetros

| Parâmetro | Faixa | Efeito |
|---|---|---|
| **Cores** | 1 ou mais | Lista de cores hex. Não há limite prático: gradientes "personalizados multicor" são só listas maiores |
| **Ciclo** | 0,5 – 20 s | Tempo para uma volta completa das cores. Menor = mais rápido |
| **Espalhamento** | 0,1 – 3 | Quantas voltas do gradiente cabem no texto. `1` = todas as cores visíveis ao mesmo tempo; `0.3` = poucas cores por vez (efeito "onda larga"); `2` = arco-íris repetido |
| **Direção** | → / ← | Sentido do movimento (HORIZONTAL, DIAGONAL, SHINE) |
| **loop** (arquivo) | true/false | `true` = ciclo contínuo; `false` = vai e volta |
| **Transição entre etapas** | 0 – 1 | Só `STEPS`. `0` = troca seca, `1` = transição durante toda a etapa |
| **Cor do brilho** | hex | Só `SHINE` |
| **Gradiente também no nome** | sim/não | Aplica o mesmo gradiente ao nome do jogador (contínuo com a tag) |
| **Cor do nome** | hex | Cor do nome quando o gradiente não é aplicado a ele |

## Receitas

**Arco-íris contínuo**

```yaml
colors: ["#FF0000", "#FF8800", "#FFFF00", "#00FF00", "#00FFFF", "#0000FF", "#FF00FF"]
mode: HORIZONTAL
cycle: 4.0
spread: 1.0
```

**Fogo**

```yaml
colors: ["#FF2200", "#FF8800", "#FFD000", "#FF8800"]
mode: HORIZONTAL
cycle: 1.8
spread: 0.8
direction: LEFT
```

**Ouro com brilho**

```yaml
colors: ["#FFB000", "#FFE066"]
mode: SHINE
shine-color: "#FFFFFF"
cycle: 2.5
```

**Semáforo por etapas**

```yaml
colors: ["#FF0000", "#FFFF00", "#00FF00"]
mode: STEPS
cycle: 3.0
step-transition: 0.15
```

**Duas linhas com gradiente vertical**

```yaml
text: "★ LENDA ★\\nTemporada 3"
colors: ["#FFFFFF", "#88CCFF", "#3366FF"]
mode: VERTICAL
```

## Dicas de legibilidade

- Evite cores muito escuras sem fundo: com `background: "00000000"` (transparente),
  `#0A0A0A` some à noite. Use `background: "40000000"` ou clareie a cor.
- Ciclos abaixo de 1,5 s em textos longos podem cansar a vista. 2,5–4 s é um bom padrão.
- `spread` entre 0,6 e 1,2 costuma ficar mais bonito em tags curtas (3–8 letras).
