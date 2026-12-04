# LPExtras

> **Extensão visual e administrativa do LuckPerms para servidores Paper** — tags animadas por
> grupo, gradientes contínuos, efeitos com itens/blocos/símbolos, **mobs visuais** e um painel
> nativo (Dialogs do Paper), tudo **sem resource pack e sem mods no cliente**.

Desenvolvido por **tybakk (salkile)**.

O LPExtras **não substitui o LuckPerms**: toda operação de grupo, permissão, herança, prefixo ou
peso é feita pela API oficial do LuckPerms. Não existe um "segundo sistema de permissões".
Se você remover o LPExtras, seus dados do LuckPerms continuam exatamente iguais.

---

## Recursos

- **Tags animadas por grupo** do LuckPerms: acima da cabeça, no chat e na lista TAB, com a
  **mesma animação** e **o mesmo relógio**, então as três ficam sincronizadas.
- **Seguimento rígido**: a tag e os efeitos ficam presos à cabeça como um nametag vanilla, sem
  atraso, balanço ou oscilação, mesmo voando ou correndo.
- **Gradientes animados contínuos**: 9 modos (horizontal, vertical, diagonal, pulsante, reverso,
  cíclico, por etapas, brilho e estático) com quantas cores quiser e ciclo contínuo.
- **Efeitos com entidades de exibição**: itens reais, blocos em miniatura e símbolos (★ ✦ ❄ $ ⚡).
- **13 movimentos**: estático, horizontal, vertical, orbital, pulsante, rotação, flutuante,
  varredura (sweep), quique (bounce), circular, fade, espiral e queda (fall) — e você pode
  registrar novos pela API.
- **Mobs visuais**: entidades **Vanilla** (vacas, creepers, axolotes, Ender Dragon…) virtais
  criadas via pacotes NMS — **sem AI, sem colisão e sem mods no cliente**. Catálogo de
  82 (1.21.1) / 90 (26.3) mobs em 5 categorias, com comportamento, orientação, visibilidade,
  variações (bebê/raça/cores) e animação própria.
- **Painel `/elp`** com Dialogs nativos do Paper (formulários com campos, sliders, caixas de
  seleção) e **fallback automático para menus de baú** em versões sem Dialog.
- **Gerenciamento completo do LuckPerms**: grupos, jogadores, heranças, permissões, contextos.
- **Inspetor de permissões**: de onde vem cada permissão, conflitos, duplicadas, negadas.
- **12 presets** prontos + pacotes Natal e MAGNATA, com exportação/importação.
- **Motor de desempenho**: relógio único com cache de quadros compartilhado, só anima o que
  alguém está vendo e pausa sem observadores.
- **Compatibilidade**: TAB (NEZNAMY), PlaceholderAPI, plugins de chat.
- **Paper 1.21 até 26.3** com um único `.jar` (ponte de versão por reflexo).

## Requisitos

- **Paper** (1.21 até 26.3).
- **LuckPerms** (dependência obrigatória).
- **Java 21+** (o Paper ≥26.1 exige Java 25).
- **PlaceholderAPI** (opcional — habilita os placeholders `%lpextras_*%`).
- **TAB** (opcional — integração com a lista TAB).

## Instalação

1. Coloque `LuckPerms` e `LPExtras-1.3.0.jar` na pasta `plugins/`.
2. Reinicie o servidor (não use `/reload` na primeira instalação).
3. Entre no jogo como OP e abra **`/elp`**.

## Início rápido (5 minutos)

1. Abra **`/elp` → Visual** → escolha um grupo → **★ Aplicar preset** → escolha **Sword Sweep**.
2. Clique em **◉ Pré-visualizar** — a tag animada aparece na sua frente por 15 segundos.
3. Pronto: todos os jogadores daquele grupo agora têm a tag animada acima da cabeça, no chat e
   na lista TAB.

Para conferir se está tudo certo, rode pelo console:

```
elp debug selftest
```

## Comandos

| Comando | Descrição |
|---|---|
| `/elp` | Painel principal (grupos, jogadores, heranças, visual, configurações) |
| `/elp reload` | Recarregar o plugin |
| `/elp preview` | Pré-visualizar a tag/animação |
| `/elp debug [player]` | Informações de debug e desempenho |
| `/elp trace <perm>` | Rastrear de onde vem uma permissão |
| `/elp effects` | O jogador liga/desliga os efeitos para si |
| `/elp preset list` | Listar presets |

Aliases: `/lpextras`, `/lpx`.

## Permissões principais

| Permissão | Descrição | Padrão |
|---|---|---|
| `lpextras.admin` | Acesso total (agrupa todas as abaixo) | op |
| `lpextras.use` | Abrir o `/elp` | op |
| `lpextras.visual` | Tag Studio / editor visual | op |
| `lpextras.mobs` | Configurar mobs visuais | op |
| `lpextras.mobs.see` | Ver mobs visuais de outros | op |
| `lpextras.toggle` | O jogador liga/desliga efeitos para si | todos |

Veja o [`plugin.yml`](src/main/resources/plugin.yml) para a lista completa.

## Configuração

- `config.yml` — configuração geral (motor, interface, chat, tablist, compatibilidade).
- `visuals.yml` — perfil visual de cada grupo (editado pelo `/elp → Visual`).
- `presets.yml` — presets (modelos) de tag + efeitos.

## Compatibilidade de versões

A camada de pacotes NMS é **por versão**, resolvida por reflexo na inicialização com fallbacks
automáticos:

- **`EntityPositionSyncPacket`** (`ClientboundEntityPositionSyncPacket.of`) em **1.21.2+**.
- **`TeleportEntityPacket`** (`ClientboundTeleportEntityPacket`) em **1.21.0–1.21.1**.
- **`PlayerTeam.setColor`**: `Optional<TeamColor>` em **26.x** / `ChatFormatting` em **1.21.x**.

Um único `.jar` funciona do **Paper 1.21 até 26.3**.

## Construindo

Requer **JDK 21** e **Maven**:

```bash
mvn -DskipTests package
```

O jar gerado fica em `target/LPExtras-1.3.0.jar`.

Para validar a compatibilidade binária contra uma versão do Paper:

```bash
java tools/BinaryCompatCheck.java target/LPExtras-1.3.0.jar "<classpath da paper-api>"
```

## Documentação

A documentação completa está na pasta [`docs/`](docs/) e no arquivo [`LPExtras-docs.zip`](LPExtras-docs.zip):

| # | Documento |
|---|---|
| 1 | Instalação |
| 2 | Configuração |
| 3 | Comandos e permissões |
| 4 | Painel /elp |
| 5 | Editor visual (Tag Studio) |
| 6 | Gradientes |
| 7 | Efeitos e movimentos |
| 8 | Presets |
| 9 | Inspetor de permissões |
| 10 | Compatibilidade |
| 11 | Desempenho |
| 12 | API para desenvolvedores |
| 13 | Solução de problemas |
| 14 | Testes e compatibilidade de versões |
| 15 | Mobs visuais |

## Estrutura do projeto

```
LPExtras/
├── pom.xml                  build Maven
├── README.md
├── LICENSE
├── docs/                    documentação (Markdown)
├── tools/
│   └── BinaryCompatCheck.java   verificador de compatibilidade binária
└── src/main/
    ├── java/dev/lpextras/
    │   ├── LPExtrasPlugin.java  ponto de entrada
    │   ├── engine/              motor de animação, rig, âncoras, pacotes NMS, mobs
    │   ├── visual/              specs de efeito, catálogo/mob, gradientes, movimentos
    │   ├── menu/                menus nativos (Dialog) + editor de mobs
    │   ├── gui/                 painéis, Dialog, render de baú
    │   ├── hook/                hooks PlaceholderAPI
    │   ├── command/             /elp e autotestes
    │   ├── listener/            eventos de jogador
    │   ├── api/                 API pública
    │   └── util/                utilidades
    └── resources/
        ├── plugin.yml
        ├── config.yml
        ├── visuals.yml
        └── presets.yml
```

## Autor

Desenvolvido por **tybakk (salkile)**.

## Licença

Este projeto está distribuído sob a licença MIT — veja o arquivo [`LICENSE`](LICENSE).
