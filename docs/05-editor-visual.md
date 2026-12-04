# 5. Editor visual (Tag Studio)

Acesse por `/elp` → **Visual** → escolha um grupo, ou `/elp group <grupo>` → **✦ Visual**.
Permissão: `lpextras.visual` (pré-visualizar: `lpextras.preview`; presets: `lpextras.presets`).

Um **perfil visual** pertence a um grupo do LuckPerms e tem duas partes:

1. **Tag** — o texto com gradiente animado (acima da cabeça, no chat e na TAB).
2. **Efeitos** — até `max-entities-per-player` elementos animados: itens, blocos e símbolos, presos ao jogador como a tag.

## Tela "Visual de GRUPO"

| Botão | Função |
|---|---|
| **✎ Texto e gradiente** | Texto, cores, modo, ciclo, espalhamento, direção, negrito/itálico, cor/gradiente do nome, cor do brilho, transição de etapas, escala |
| **✦ Efeitos (N)** | Lista de efeitos; clique para editar; **✚ Novo efeito** |
| **◉ Pré-visualizar** | Mostra a animação na sua frente (só você vê) por `preview-seconds` |
| **⏸ Desativar / ▶ Ativar visual** | Liga/desliga o perfil sem apagá-lo |
| **★ Aplicar preset** | Usa um modelo pronto (mantém o texto da tag) |
| **⎘ Copiar de outro grupo** | Duplica gradiente e efeitos de outro grupo (mantém o texto) |
| **✔ Salvar como preset** | Transforma este visual num preset reutilizável |
| **↺ Resetar visual** | Remove o perfil deste grupo (pede confirmação) |

Toda alteração é salva no `visuals.yml` e aplicada **imediatamente** a todos os jogadores do grupo.

---

## Tutorial 1 — Tag animada do zero

Objetivo: tag `⚔ GUERREIRO ⚔` com gradiente vermelho→laranja→dourado andando para a direita.

1. `/elp group guerreiro` → **✦ Visual** → **✎ Texto e gradiente**.
2. Preencha:
   - **Texto da tag:** `⚔ GUERREIRO ⚔`
   - **Cores:** `#FF2200, #FF8800, #FFD700, #FF8800`
     > Repetir a primeira cor no final não é necessário: o gradiente já fecha o ciclo de forma
     > contínua. Repetir uma cor intermediária (como `#FF8800`) deixa a volta mais suave.
   - **Tipo de gradiente:** `Horizontal`
   - **Ciclo (segundos):** `3`
   - **Espalhamento:** `1.0`
   - **Direção:** `→ Direita`
   - **Negrito:** ✔
   - **Cor do nome:** `#FFE0C0`
3. Clique **✔ Salvar e pré-visualizar**.

## Tutorial 2 — Adicionar uma espada atravessando a tag (estilo Sword Sweep)

1. Na tela Visual do grupo → **✦ Efeitos** → **✚ Novo efeito** → **Item**.
2. Configure:
   - **Material:** `DIAMOND_SWORD`
   - **Movimento:** `SWEEP` (atravessa a tag e some)
   - **Ciclo:** `2.5`
   - **Escala:** `0.5`
   - **Inclinação:** `-45` (deixa a espada "deitada" apontando para a frente)
   - **Contorno brilhante (glow):** ✔
   - **Cor sincronizada com o gradiente:** ✔ — o brilho da espada muda de cor junto com a tag
3. **✔ Salvar e pré-visualizar**.

## Tutorial 3 — Três estrelas orbitando a cabeça

**✚ Novo efeito** → **Símbolo**:

- **Símbolo:** `★`
- **Movimento:** `ORBITAL`
- **Quantidade de cópias:** `3` (as cópias são distribuídas igualmente no ciclo)
- **Ciclo:** `4`
- **Escala:** `0.6`
- **Cor sincronizada:** ✔

## Tutorial 4 — Neve caindo

**✚ Novo efeito** → **Símbolo**:

- **Símbolo:** `❄` (ou `❀` / `✿` para pétalas)
- **Movimento:** `FALL`
- **Quantidade de cópias:** `5`
- **Ciclo:** `3.2`
- **Distância/raio:** `0.6`
- **Escala:** `0.6`
- **Cor sincronizada:** ✖ · **Cor fixa:** `#FFFFFF`

## Tutorial 5 — A cabeça do próprio jogador girando

**✚ Novo efeito** → **Item**:

- **Material:** `PLAYER_HEAD`
- **Dono da cabeça:** `%owner%` (cada jogador mostra a própria cabeça)
- **Movimento:** `FLOAT`
- **Rotação contínua:** `90` graus/s, **Eixo:** `Y`

---

## Editando um efeito

| Campo | Descrição |
|---|---|
| Tipo | Item, Bloco ou Símbolo |
| Material | Item/bloco (ex.: `NETHERITE_SWORD`, `NETHER_STAR`, `CREEPER_HEAD`, `AMETHYST_CLUSTER`) |
| Movimento | Um dos 13 movimentos (ver [Efeitos e movimentos](07-efeitos-movimentos.md)) |
| Ciclo | Segundos por ciclo de movimento |
| Velocidade | Multiplicador do ciclo |
| Altura | Deslocamento vertical relativo ao centro da tag |
| Distância / raio | Amplitude do movimento (0 = automático pela largura da tag) |
| Escala | Tamanho |
| Inclinação | Rotação fixa (graus) |
| Rotação contínua | Graus por segundo; eixo Z (plano da tela), Y (vertical) ou X |
| Glow | Contorno brilhante colorido |
| Quantidade de cópias | 1–8 cópias distribuídas no ciclo |
| Cor sincronizada | Glow/símbolo acompanham a cor atual do gradiente |
| Cor fixa | Usada quando não sincronizada |
| Ativo | Desliga o efeito sem apagar |

Botões extras: **⎘ Duplicar**, **▲ Mover para cima** (ordem de desenho) e **✖ Remover efeito**.

## Copiar, resetar e pré-visualizar

- **Copiar de outro grupo**: o grupo atual recebe gradiente + efeitos do outro, **mantendo o
  próprio texto da tag**. Útil para criar variações: copie o visual do `vip` para o `vip_plus`
  e mude só as cores.
- **Resetar**: apaga o perfil. O grupo passa a não ter visual; jogadores dele usam o próximo
  grupo (por peso) que tenha visual — ou nenhum.
- **Pré-visualizar** (`/elp preview <grupo>`): cria a animação ~2,5 blocos à sua frente, visível
  **só para você**, e remove sozinha depois de `preview-seconds`. Funciona mesmo que o perfil
  esteja desativado — ótimo para testar antes de ligar.

## Onde a tag aparece

| Local | Como |
|---|---|
| Acima da cabeça | Text Display animado (modo `ABOVE` ou `REPLACE`) |
| Chat | Se `chat.enabled`: `<tag>` com o gradiente congelado no instante da mensagem |
| Lista TAB | Se `tablist.enabled` (e o plugin TAB não estiver instalado): atualizada a cada `tablist.interval` ticks |
| Outros plugins | Placeholders do PlaceholderAPI (`%lpextras_tag%` etc.) |

Se o **texto da tag** ficar vazio, o LPExtras usa o **prefixo do LuckPerms** do grupo
(sem os códigos de cor) — assim você pode manter o prefixo como fonte única do texto.
