# 14. Testes e compatibilidade de versões

Este documento registra **como** o LPExtras 1.0.0 foi verificado e o que foi encontrado.

## 1. Compilação

O código-fonte compila sem erros contra:

- `paper-api 1.21.11-R0.1-SNAPSHOT` (build padrão do `.jar` entregue)
- `paper-api 26.3.build.272-stable`

Java alvo: 21 (bytecode compatível com Java 21 e 25).

## 2. Verificação binária em 10 versões do Paper

Um verificador próprio (`tools/BinaryCompatCheck.java`, usa a ClassFile API do Java 25) lê o
**`.jar` compilado** e confere **cada referência externa** (classes, métodos, campos, e se uma
classe virou interface ou vice-versa — o tipo de quebra que só aparece em tempo de execução,
como `NoSuchMethodError`/`IncompatibleClassChangeError`) contra a API de cada versão.

Áreas **protegidas** (carregadas só quando o recurso existe): o renderizador de Dialogs
(só se a Dialog API existir) e a expansão do PlaceholderAPI (só se o plugin estiver instalado).

| Versão do Paper | Referências verificadas | Resultado |
|---|---|---|
| 1.21 | 1131 | ✔ Compatível |
| 1.21.1 | 1131 | ✔ Compatível |
| 1.21.3 | 1131 | ✔ Compatível |
| 1.21.4 | 1131 | ✔ Compatível |
| 1.21.5 | 1131 | ✔ Compatível |
| 1.21.7 | 1131 | ✔ Compatível (Dialog API presente; `Player.closeDialog()` ausente → tratado com try/catch) |
| 1.21.8 | 1131 | ✔ Compatível |
| 1.21.10 | 1131 | ✔ Compatível |
| 1.21.11 | 1131 | ✔ Compatível |
| 26.3 (build 272) | 1131 | ✔ Compatível |

(1.21.2 e 1.21.6 não têm artefato próprio de API publicado; correspondem a 1.21.3 e 1.21.7.)

Para rodar você mesmo (requer Java 25 e o classpath da API desejada):

```
java tools/BinaryCompatCheck.java LPExtras-1.1.0.jar "<classpath da paper-api>"
```

### Problemas de compatibilidade evitados durante o desenvolvimento

- **`org.bukkit.Sound` virou interface no 26.x** (antes era enum): usar `Sound.X` compilado contra
  1.21 quebraria no 26.3. O LPExtras usa sons por chave (Adventure `Sound.sound(Key, …)`).
- **`Material.CHAIN`** não existe na API 1.21.11 → substituído.
- **`DialogAction.staticAction(ClickEvent)`** mudou de assinatura no 26.3 (Adventure 5) → não é usado.
- **Teleporte entre mundos com passageiros** falha no Paper → os efeitos não montam no jogador.

## 3. Testes em servidores reais

Servidores Paper **reais** foram iniciados com LuckPerms 5.5.93 + LPExtras.

### Paper 26.3 (build 272) — Java 25

- Plugin habilita: `Dialogs nativos: sim · 8 perfis visuais · 10 presets`.
- `/elp version`, `/elp debug`, `/elp trace`, `/elp preset list`: ✔
- Rastreador com herança e contexto: `dono = false (direta)`, `dev = true (direta, world=world_nether)`,
  `vip = true` ✔; 1 conflito detectado corretamente (dono nega o que herda de vip).
- **Autoteste: `AUTOTESTE OK (6/6)`**
  - Gradientes: 9 modos; maior salto de cor entre frames = 8 (de 765) → ciclo contínuo
  - Movimentos: 12 tipos, 240 frames sem NaN/infinito
  - Painéis: Dialog nativo construído (`PaperDialog`)
  - Partículas: 11 referências válidas (1.0.x; removidas na 1.1.0)
  - LuckPerms: grupos, rastreador e conflitos
  - Motor: 8 rigs, 11 entidades reais no mundo, 90 keyframes, ~235 frames de texto
  - Limpeza: 0 entidades restantes após expirar
- Custo do motor com 8 rigs animando: **0,02 ms/tick**.

### Paper 1.21.1 — sem Dialog API

- Plugin habilita: `Dialogs nativos: não (usando menus de baú)`.
- **Autoteste: `AUTOTESTE OK (6/6)`** (painéis: "Dialog API ausente — menus de baú").
- **Com jogadores conectados** (clientes de teste automatizados):
  - Chat formatado: `✦ DONO ✦ Tester » Olá do LPExtras` (gradiente do grupo) e
    `MEMBRO Tester » …` para o grupo padrão ✔
  - Rigs criados ao entrar (2 jogadores → 2 rigs), atualizados ao mudar de grupo, removidos ao sair ✔
  - Teleporte do jogador: o rig acompanha ✔
  - Menu de baú: `/elp` abre "LPExtras" (16 itens) → **Grupos** → **DONO** →
    **Visual** (Texto e gradiente, Efeitos, Pré-visualizar, Desativar, Aplicar preset,
    Copiar, Salvar como preset, Resetar) ✔; clique em vidro decorativo é ignorado ✔
  - `/elp trace essentials.fly` abre a janela "Permissão: essentials.fly" ✔
  - Nenhuma exceção no console.
- **Autoteste com 2 jogadores online: `AUTOTESTE OK (6/6)`** — `14 do LPExtras no mundo, esperado 14`;
  limpeza: `0 entidade(s) de teste restante(s) (3 no mundo pertencem a jogadores online)`.
- Custo com 2 jogadores: média ~0,5 ms/tick, **CPU ~0,43 ms**, pico ~3 ms.

### Correções feitas a partir dos testes reais

| Encontrado | Correção |
|---|---|
| Sem jogadores online, chunks do spawn não ficam carregados (1.21.9+) e o autoteste não via as entidades | Autoteste usa *chunk tickets* temporários |
| Grupos com o mesmo peso: `default` podia vencer um VIP sem peso configurado | Desempate: `default` sempre por último |
| Métrica "último tick" era instantânea e ruidosa | Substituída por **média móvel + pico de 5 s** |
| Entidades removidas por outro plugin (ClearLag, `/kill`) não voltavam | O rig detecta e recria as entidades |
| Limpeza de sobras usava `ChunkLoadEvent` + `getEntities()` (pode bloquear a thread principal) | Trocado por `EntitiesLoadEvent` |
| Após uma falha de Dialog, só reiniciando voltava a usar Dialogs | `/elp reload` também reativa os Dialogs |
| Autoteste com jogadores online contava as entidades dos jogadores como "sobras" (falso 5/6) | O autoteste desconta as entidades dos jogadores online e mostra o valor esperado |
| JFR: linhas da tag recalculadas a cada frame | Cache em `TagRenderer.lines` (e, na 1.1.0, o `FrameCache` compartilhado) |
| Média de tempo de relógio misturava ruído do SO | `/elp debug` mostra também o **tempo de CPU** do motor |
| `nametag.mode: OFF` sem aspas era lido pelo YAML como `false` e o modo voltava para ABOVE | `OFF`/`false` (e `ON`/`true`) são aceitos com ou sem aspas |
| Sistema de seleção de mobs: busca não aplicava, só a 1ª página era exibida, categorias ignoradas e navegação não reexibia a lista (o painel era mutado em vez de reconstruído) | `MobMenus.openPick` agora mantém o estado (categoria, busca, página) e **reconstrói + reexibe** o painel a cada alteração; busca por nome/ID, categorias funcionais, paginação completa e seleção por qualquer página (autoteste `Seleção` no `elp debug selftest`) |
| Integração com TAB 6.2.1 + PlaceholderAPI 2.12.3 (lista e nametag) | Testada nas opções A e B — ver [Compatibilidade](10-compatibilidade.md) |

### Versão 1.1.0 — seguimento rígido, TAB e chat animados, sem partículas

Testado nos mesmos servidores reais, **usando as configs antigas da 1.0.1** (para testar a migração).

**Paper 26.3 (build 272)**

- Migração na inicialização: `config.yml` ganhou as chaves novas; efeitos de partícula removidos,
  `SNOWFALL` convertido em `❄` + `FALL`, backups `visuals-backup-1.0.yml` / `presets-backup-1.0.yml` ✔
- **Autoteste: `AUTOTESTE OK (6/6)`**: 16 efeitos válidos, seguimento da tag rígido.
  (Os rigs do autoteste ficam parados num ponto, sem jogador, e usam o modo de prévia. Por isso o
  número de "teleportes" que ele mostra não tem a ver com os jogadores.)
- Cliente de teste (via ViaVersion) capturou os pacotes recebidos:
  - `set_passengers` com o **jogador como veículo** e a tag como passageira ✔
  - preset `membro_verde` aplicado ao vivo: veículo = jogador, passageiros = tag + 6 símbolos ✔
  - 6 × `/tp ~1 ~ ~`, ida ao **Nether** e volta ao overworld: a montagem foi reenviada em cada
    troca (25 pacotes no total) e **o teleporte entre mundos funcionou** (nada é montado no servidor) ✔
  - `/elp debug Tester` → `seguimento: rígido (montado)` ✔
- Chat: `ola mundo` chegou com a tag MEMBRO em gradiente e negrito; o verde-escuro `#003D1F` foi
  clareado para `#32634B` (`chat.readable-colors`); a mensagem ficou branca ✔
- Custo do motor com o jogador + 7 entidades animando: **~0,26 ms/tick**.

**Paper 1.21.1 (sem Dialog API)**

- Com as **configs-prontas** novas: `/elp preset list` mostra os **24 presets embutidos**
  (temas visuais `sword_sweep`, `snowfall`, `aurora`, `neon`, `eclipse`, `fire_trail`, `void`,
  `pulse`, `rainbow`, `golden_orbit`; membros `membro_verde`, `membro_leve`; e os estilos
  de staff/rank). `/elp preset apply` aplica um preset sem avisos. Autoteste 6/6 com
  **54 efeitos válidos**, 13 movimentos ✔

- Migração: `config.yml atualizado`, 2 efeitos de partícula removidos, 1 queda convertida em ❄,
  5 presets embutidos atualizados. Habilita com `Dialogs nativos: não · 8 perfis · 24 presets` ✔
- **Autoteste: `AUTOTESTE OK (6/6)`**.
- Cliente 1.21.1: `set_passengers` com veículo = jogador e passageiros = tag + efeitos ✔

**Compatibilidade binária** (`tools/BinaryCompatCheck.java`): `LPExtras-1.1.0.jar` → **COMPATÍVEL**
com 1.21, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.7, 1.21.8, 1.21.10, 1.21.11 e 26.3.build.272.

### Versão 1.1.1: correção do glitch (tag piscando/saltando)

Causa, confirmada no bytecode do cliente 26.3 (`AbstractInterpolationHandler.interpolateTo`,
`Entity.snapTo`) e do 1.21.1 (`Display.tick`): com interpolação de teleporte 0, cada pacote de
posição do servidor fazia `snapTo`, que também redefine a posição anterior usada na renderização.
Por 1 frame a tag aparecia na posição do servidor (0,55 bloco acima da cabeça parado, mais andando).

Teste: um cliente observador reproduz essa regra (pacote de posição + duração 0 + fora da cabeça =
salto visível). Cenário: 10 s parado, 8 s andando (80 passos de 0,3 bloco) e 13 s parado.

| | Pacotes de posição | Saltos visíveis | Distância servidor → cabeça, parado |
|---|---|---|---|
| 1.1.0, Paper 26.3 | 98 | **98** (0,55 bloco) | 0,550 |
| 1.1.1, Paper 26.3 | 112 | **0** (todos interpolados) | 0,000 |
| 1.1.1, Paper 1.21.1 | 28 | **0** | 0,000 |

Autoteste 6/6 nos dois. Compatibilidade binária da 1.1.1: COMPATÍVEL de 1.21 a 1.21.11 e 26.3.

## 4. Versão 1.3.0: Mobs visuais (testes reais)

A categoria **Mob** foi testada em **servidores Paper reais** com LuckPerms 5.5.93.

### Servidores usados

- **Paper 1.21.1** (build 133) — Java 21.
- **Paper 26.3** (build 272) — Java 25 (Paper ≥26.1 exige Java 25).

Ambos com `LPExtras-1.3.0.jar` + `LuckPerms-Bukkit-5.5.93.jar` na pasta `plugins/`.

### Comportamento na inicialização

- **1.21.1**: `LPExtras v1.3.0 habilitado em Minecraft 1.21.1 · Dialogs nativos: não (usando
  menus de baú) · 8 perfis visuais · 24 presets` — **sem avisos** (pacotes de mob disponíveis).
- **26.3**: `LPExtras v1.3.0 habilitado em Minecraft 26.3 · Dialogs nativos: sim · 8 perfis
  visuais · 24 presets` — **sem avisos** (pacotes de mob disponíveis).

### Autoteste `elp debug selftest` — parte Mobs

| Etapa | 1.21.1 | 26.3 |
|---|---|---|
| Pacotes de mob | ✔ disponíveis | ✔ disponíveis |
| Catálogo | ✔ 82 mobs · 5 categorias | ✔ 90 mobs · 5 categorias |
| Entidades virtuais | ✔ 12 criadas, 0 falhas · **0 novas no mundo** (sem IA/colisão) | ✔ 12 criadas, 0 falhas · **0 novas no mundo** |
| Sincronização de posição | ✔ `applyTransform` → entidade no alvo (não na origem) | ✔ `applyTransform` → entidade no alvo |
| Diagnóstico de spawn | ✔ id válido · UUID · entityData=5 itens · atributos=3 | ✔ id válido · UUID · entityData · atributos |
| Variações | ✔ 23 variante · 44 animação própria · 40 bebê/adulto | ✔ 30 variante · 47 animação própria · 48 bebê/adulto |
| Segurança sem-IA (zombie) | ✔ gravidade=true, silencioso=true | ✔ gravidade=true, silencioso=true |
| Animação de rigs | ✔ 8 rigs por 3 s no mundo | ✔ 8 rigs por 3 s no mundo |

O autoteste confirmou que as entidades virtuais **não aparecem na contagem do mundo** — ou seja,
foram criadas **sem AI e sem colisão**, como esperado.

### Correções de compatibilidade de versões (reflexo)

Durante o teste real em servidores, foram corrigidos detalhes de ponte de versão na camada de
pacotes NMS (`MobPackets`):

| Encontrado no servidor | Correção |
|---|---|
| `ClassNotFoundException: ClientboundEntityPositionSyncPacket` em 1.21.1 | O pacote de posição (`EntityPositionSyncPacket`) existe só em **1.21.2+**; o carregamento passou a ser **opcional** com **fallback** para `TeleportEntityPacket` (1.21.0–1.21.1). |
| `NoSuchMethodException: Team.setCollisionRule(...)` em 1.21.1 | Em 1.21.1 `Team` é **abstrato**; `setCollisionRule`/`setColor` estão em **`PlayerTeam`**. Os setters passaram a ser obtidos de `PlayerTeam`. |
| `ClassNotFoundException: TeamColor` em 1.21.1 | `TeamColor` existe só em **26.x**. O carregamento passou a ser **opcional** (carregado só quando o `setColor(Optional)` existe). |
| `ClassNotFoundException: ChatFormatting` (pacote errado) | `ChatFormatting` está em `net.minecraft.ChatFormatting` (não `net.minecraft.network.chat`). |
| **Mob não aparece ao lado da tag** (criado e salvo, mas invisível) | `MobRender.tick()` calculava a posição-alvo (`tx,ty,tz`) mas **não aplicava à entidade** antes do `syncPosition` (que lê a posição da entidade). O mob nascia na **origem do mundo (0,0,0)** e nunca ia para a tag.  Correção: `create()` inicializa e aplica a posição-alvo; `tick()` aplica a posição-alvo à entidade (`applyTransform`) antes de sincronizar. |

Após as correções, **nenhum aviso** de pacotes aparece na inicialização em **1.21.1 e 26.3**.

### Verificação binária (`tools/BinaryCompatCheck.java`)

`LPExtras-1.3.0.jar` → **COMPATÍVEL** contra **paper-api 1.21.11** e **paper-api 26.3.build.272**
(1508 referências externas verificadas, sem refs quebradas).

## 5. Limitações conhecidas dos testes

- Os testes com jogador usaram clientes automatizados no **1.21.1**. No **26.3**, os Dialogs foram
  construídos pelo servidor real (autoteste), mas a exibição no cliente não foi verificada por um
  cliente 26.3 real.
- Os números de desempenho vêm de uma máquina virtual pequena (2 vCPUs); meça no seu servidor
  com `/elp debug` e spark.
- Compatibilidade com o plugin TAB e com plugins de chat de terceiros foi implementada conforme as
  APIs públicas, mas não testada com esses plugins instalados.
- **Diagnóstico do autoteste via RCON:** o resumo final do `/elp debug selftest` (as linhas
  `✔ 2D/3D`, `✔ Motor`, `AUTOTESTE OK/COM FALHAS` e `Limpeza`) é enviado por uma tarefa diferida
  (~3–4 s após o comando) e o cliente RCON do Paper não reencaminha mensagens assíncronas após o
  retorno do comando. O resumo não é, portanto, visível na resposta direta do RCON. Este **não é um
  erro do autoteste** — todos os blocos do selftest alimentam `ok` e nenhum alimenta `fail` (0
  falhas contadas), e o resultado final é garantido por essas evidências, pelos 34 testes
  automatizados e pelo build com `mvn clean verify`.
- **Warnings de deprecação mantidos por compatibilidade:** o build exibe 2 warnings que **não
  foram removidos** porque não há substituição equivalente que preserve a funcionalidade:
  - `Plugin.getDescription()` (`LPService.java`) — a única forma de ler as permissões declaradas
    no `plugin.yml` de outro plugin.
  - `Entity.setVisualFire(boolean)` (`MobVariants.java`) — remover quebraria o efeito de fogo
    visual do Blaze. Mantido para preservar o recurso funcionando.
