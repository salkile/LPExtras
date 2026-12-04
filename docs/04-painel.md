# 4. Painel `/elp`

O painel é a forma principal de usar o LPExtras. Digite **`/elp`**.

## Dialog nativo × menu de baú

| | Dialog nativo (Paper 1.21.7+ / 26.3) | Menu de baú (Paper 1.21 – 1.21.5) |
|---|---|---|
| Campos de texto | Digitados direto no formulário | Clique no item → digite no chat (`cancelar` volta, `-` deixa vazio) |
| Números | Slider | Clique esquerdo **+**, direito **−**, Shift **×10** |
| Opções | Lista de seleção | Clique esquerdo/direito alterna entre as opções |
| Sim/não | Caixa de seleção | Clique alterna |
| Botões | Botões do formulário | Itens no baú |

As funções são **idênticas** nos dois modos. Para alternar só para você: botão
**Interface** no painel principal ou `/elp menu dialog` / `/elp menu chest` / `/elp menu auto`.

Os campos aceitam:

- **Duração** (permissões/heranças/membros temporários): `30m`, `12h`, `1d12h`, `2w`, `1mo`.
  Vazio, `0`, `-` ou `perm` = permanente.
- **Contexto**: `chave=valor`, separados por vírgula ou espaço — ex.: `world=world_nether`,
  `server=lobby, world=spawn`. Vazio = global.
- **Cores**: hex (`#FF00AA`) separadas por vírgula.

## Seções do painel principal

Cada botão só aparece se o jogador tiver a permissão correspondente
(ver [Comandos e permissões](03-comandos-permissoes.md)).

| Seção | Permissão | O que faz |
|---|---|---|
| **Grupos** | `lpextras.groups` | Criar, editar e excluir grupos do LuckPerms |
| **Visual** | `lpextras.visual` | Tag Studio — tags, gradientes e efeitos ([guia](05-editor-visual.md)) |
| **Permissões** | `lpextras.permissions` | Inspetor de permissões ([guia](09-inspetor-permissoes.md)) |
| **Jogadores** | `lpextras.players` | Grupos, permissões individuais e temporárias de cada jogador |
| **Heranças** | `lpextras.inheritance` | Hierarquia entre grupos |
| **Presets** | `lpextras.presets` | Modelos de tag/animação ([guia](08-presets.md)) |
| **Configurações** | `lpextras.settings` | Motor visual, desempenho e integração, sem editar arquivo |

---

## Grupos

### Tutorial: criar um grupo VIP com tag animada

1. `/elp` → **Grupos** → **✚ Criar grupo**.
2. Preencha:
   - **Nome do grupo:** `vip`
   - **Peso:** `20`
   - **Prefixo (opcional):** `&a[VIP] ` (vai para o LuckPerms como prefixo normal)
   - **Herdar de:** `default`
   - **Preset visual inicial:** `neon` (ou nenhum)
3. Clique **✔ Criar**. O grupo é criado no LuckPerms (equivale a `/lp creategroup vip`,
   `/lp group vip setweight 20`, `/lp group vip meta setprefix 20 "&a[VIP] "` e
   `/lp group vip parent add default`).
4. Você cai na tela do grupo. Use **◉ Pré-visualizar** para ver a tag.

### Tela do grupo

| Botão | Função |
|---|---|
| **✎ Prefixo, sufixo e peso** | Prefixo, sufixo, peso, prioridade do prefixo/sufixo e nome de exibição (display name) |
| **⚷ Permissões** | Lista paginada com filtro. Clique numa permissão → **true / false / unset**. **✚ Adicionar permissão** com valor, contexto e duração opcional |
| **⇪ Heranças** | Grupos herdados; clique para remover; adicione com contexto e duração opcionais |
| **☺ Membros** | Jogadores do grupo (busca no banco do LuckPerms, inclui offline); adicionar por nome/UUID com duração opcional; clique para remover |
| **✦ Visual** | Abre o editor visual deste grupo |
| **◉ Pré-visualizar** | Mostra a tag + efeitos na sua frente |
| **✖ Excluir grupo** | Remove o grupo do LuckPerms (pede confirmação) |

> **Permissão true/false/unset:** *true* concede, *false* nega explicitamente
> (vence heranças de menor prioridade), *unset* remove o nó — o valor volta a vir das heranças.

### Tutorial: permissão temporária só no Nether

`/elp group vip` → **⚷ Permissões** → **✚ Adicionar permissão**:

- Permissão: `essentials.fly`
- Valor (true): ✔
- Contexto: `world=world_nether`
- Duração: `7d`

Resultado no LuckPerms: `essentials.fly = true` em `world=world_nether`, expirando em 7 dias.

---

## Jogadores

`/elp` → **Jogadores** (ou `/elp player Steve`).

- **Pesquisar** por **nome** ou **UUID** — funciona com jogadores offline que já entraram no servidor.
- A lista inicial mostra os jogadores online.

### Tela do jogador

O cabeçalho mostra grupo principal, grupos (com contexto e expiração) e quantidade de
permissões individuais.

| Botão | Função |
|---|---|
| **✚ Adicionar grupo** | Adiciona um grupo, com contexto e duração opcionais (ex.: VIP por 30 dias: `30d`) |
| **✖ Remover grupo** | Lista os grupos do jogador; clique para remover |
| **★ Definir grupo principal** | Altera o grupo primário no LuckPerms |
| **⚷ Permissões individuais** | Lista de nós do próprio jogador (inclui temporários, com tempo restante). Clique → true/false/unset |
| **✚ Adicionar permissão** | Permanente ou temporária, com contexto opcional |
| **⌕ Verificar permissão** | Mostra o valor final da permissão **e de onde ela vem** (nó direto ou grupo herdado, com contexto) |
| **☰ Histórico** | Últimas 40 ações do log do LuckPerms para esse jogador (quem fez, o quê, quando) |
| **⚠ Limpar permissões individuais** | Remove todos os nós de permissão diretos (grupos não são afetados). Pede confirmação |

### Tutorial: "por que o Steve consegue voar?"

1. `/elp player Steve` → **⌕ Verificar permissão** → `essentials.fly` → **⌕ Verificar**.
2. O resultado mostra, por exemplo: `true — herdada do grupo vip (global)`.
3. Para ver todos os grupos que mexem nessa permissão, use `/elp trace essentials.fly`
   (ver [Inspetor](09-inspetor-permissoes.md)).

---

## Heranças

`/elp` → **Heranças** lista todos os grupos com o que cada um herda (ordenados por peso).
Clique num grupo para gerenciar as heranças dele (mesma tela da seção Grupos).

Dica: mantenha uma escada simples — `default ← vip ← mod ← admin ← dono` — e use pesos crescentes.

---

## Configurações

Altera o `config.yml` sem sair do jogo: interface, motor visual ligado/desligado, modo da tag
(ABOVE/REPLACE/OFF), seleção de perfil, ver a própria tag, esconder ao agachar, distância de
visualização, intervalos de animação/texto, quadros por ciclo da lista TAB, máximo de entidades, chat, tablist e debug.
Ao salvar, o arquivo é gravado e o motor é reaplicado. **↻ Recarregar arquivos** relê os três arquivos.
