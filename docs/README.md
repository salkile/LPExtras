# LPExtras 1.4.0 — Documentação

> Extensão **visual e administrativa** para o LuckPerms em servidores Paper.
> Tags animadas por grupo, gradientes contínuos, efeitos com itens, blocos e símbolos presos ao jogador,
> **mobs visuais** (entidades Vanilla virtais) e um painel `/elp` nativo (Dialogs do Paper) para
> gerenciar grupos, jogadores e permissões.

O LPExtras **não substitui o LuckPerms**: toda operação de grupo, permissão, herança, prefixo ou
peso é feita pela API oficial do LuckPerms. Não existe um "segundo sistema de permissões".
Se você remover o LPExtras, seus dados do LuckPerms continuam exatamente iguais.

**Sem resource pack. Sem mods no cliente.** Tudo é feito com recursos vanilla:
Text/Item/Block Display entities, pacotes vanilla de passageiros (montagem só no cliente), componentes Adventure e a Dialog API do Paper.

> **Documentação em inglês:** a **Wiki** principal do projeto está em [`wiki/`](../wiki/) (getting
> started, features, configuration, commands, developers, troubleshooting). Estes guias em
> português (01–15) são a documentação detalhada em PT-BR.

---

## Índice

| # | Documento | Conteúdo |
|---|-----------|----------|
| 1 | [Instalação](01-instalacao.md) | Requisitos, instalação, primeiro uso, atualização |
| 2 | [Configuração](02-configuracao.md) | Referência completa do `config.yml`, `visuals.yml` e `presets.yml` |
| 3 | [Comandos e permissões](03-comandos-permissoes.md) | Todos os comandos, permissões e cargos sugeridos (inclui staff "só visual") |
| 4 | [Painel /elp](04-painel.md) | Grupos, Jogadores, Heranças, Configurações — tutorial passo a passo |
| 5 | [Editor visual (Tag Studio)](05-editor-visual.md) | Criar uma tag animada do zero, pré-visualizar, copiar e resetar |
| 6 | [Gradientes](06-gradientes.md) | Os 9 modos de gradiente, cores, ciclo, espalhamento e sincronização |
| 7 | [Efeitos e movimentos](07-efeitos-movimentos.md) | Item, Bloco, Símbolo; os 13 movimentos; seguimento rígido |
| 8 | [Presets](08-presets.md) | Os presets incluídos (12 embutidos + Natal/MAGNATA), aplicar, criar, exportar e importar |
| 9 | [Inspetor de permissões](09-inspetor-permissoes.md) | "De onde vem essa permissão?", conflitos, duplicadas, negadas |
| 10 | [Compatibilidade](10-compatibilidade.md) | TAB, PlaceholderAPI, plugins de chat, nametags, ViaVersion |
| 11 | [Desempenho](11-desempenho.md) | Como o motor economiza recursos e como ajustar |
| 12 | [API para desenvolvedores](12-api.md) | Movimentos personalizados, perfis, renderização |
| 13 | [Solução de problemas](13-solucao-de-problemas.md) | Erros comuns e como resolver |
| 14 | [Testes e compatibilidade de versões](14-testes.md) | O que foi testado e como (Paper 1.21 → 26.3) |
| 15 | [Mobs visuais](15-mobs-visuais.md) | Entidades Vanilla virtuais na tag: catálogo, editor, pacotes e compatibilidade |

---

## Início rápido (5 minutos)

1. Coloque `LuckPerms` e `LPExtras-1.4.0.jar` na pasta `plugins/` e reinicie o servidor.
2. Entre no jogo como OP e digite **`/elp`**.
3. Clique em **Visual** → escolha um grupo → **★ Aplicar preset** → escolha **Sword Sweep**.
4. Clique em **◉ Pré-visualizar** — a tag animada aparece na sua frente por 15 segundos.
5. Pronto: todos os jogadores daquele grupo agora têm a tag animada acima da cabeça,
   no chat e na lista TAB.

Para conferir se está tudo certo no seu servidor, rode pelo console:

```
elp debug selftest
```

Ele testa gradientes, movimentos, painéis, efeitos e seguimento rígido, a conexão com o LuckPerms e o motor de
animação (cria entidades reais por alguns segundos e as remove). Resultado esperado:
`AUTOTESTE OK (6/6)`.

---

## Recursos

- **Tags animadas por grupo** do LuckPerms: acima da cabeça, no chat e na lista TAB, com a
  **mesma animação** (Sweep, brilho, gradiente...) e **o mesmo relógio**, então as três ficam sincronizadas.
- **Seguimento rígido**: a tag e os efeitos ficam presos à cabeça como um nametag vanilla, sem
  atraso, balanço ou oscilação, mesmo voando ou correndo (1.1.0; glitch de "piscar/saltar" corrigido na 1.1.1).
- **Gradientes animados contínuos**: horizontal, vertical, diagonal, pulsante, reverso, cíclico,
  por etapas, brilho e estático — com quantas cores você quiser. O ciclo de cores é
  **contínuo** (não "reinicia" a cada volta) e todos os jogadores do mesmo grupo ficam **sincronizados**.
- **Efeitos com entidades de exibição**: itens reais (espadas, estrelas, cabeças…), blocos em
  miniatura e símbolos (★ ✦ ❄ $ ⚡).
- **Mobs visuais**: **entidades Vanilla** (vacas, creepers, axolotes, Ender Dragon…) virtais
  criados via pacotes NMS, **sem AI, sem colisão e sem mods no cliente** — acompanham, orbitam,
  flutuam ou giram com a tag. Catálogo de 82 (1.21.1) / 90 (26.3) mobs em 5 categorias.
- **13 movimentos**: estático, horizontal, vertical, orbital, pulsante, rotação, flutuante,
  varredura (sweep), quique (bounce), circular, fade, espiral e queda (fall) — e você pode registrar novos pela API.
- **Painel `/elp`** com Dialogs nativos do Paper (formulários com campos de texto, sliders,
  caixas de seleção) e **fallback automático para menus de baú** em versões sem Dialog.
- **Gerenciamento completo do LuckPerms**: grupos (prefixo, sufixo, peso, permissões true/false/unset,
  contextos, heranças, membros), jogadores (grupos, permissões individuais e temporárias,
  grupo principal, histórico) — tudo pela API oficial.
- **Inspetor de permissões**: de onde vem cada permissão, conflitos, duplicadas, negadas,
  busca por prefixo e por plugin.
- **12 presets** prontos (Sword Sweep, Snowfall, Aurora, Neon, Eclipse, Fire Trail, Void, Pulse,
  Rainbow, Golden Orbit, Membro Verde, Membro Leve), mais os pacotes Natal e MAGNATA, com
  exportação/importação de presets.
- **Motor de desempenho**: relógio único com cache de quadros compartilhado (tag, TAB, chat e
  placeholders), TAB por quadros enviado só quando muda, nenhum teleporte por tick, só anima o que
  alguém está vendo e pausa sem observadores.
- **Compatibilidade**: TAB (NEZNAMY), PlaceholderAPI, plugins de chat.
- **Paper 1.21 até 26.3** com um único `.jar`.

## Arquivos do plugin

```
plugins/LPExtras/
├── config.yml        configuração geral (motor, interface, chat, tablist, compatibilidade)
├── visuals.yml       perfil visual de cada grupo (editado pelo /elp → Visual)
├── presets.yml       presets (modelos) de tag + efeitos
└── presets/
    ├── export/       presets exportados (/elp preset export <id>)
    └── import/       coloque aqui .yml para importar (/elp preset import)
```

A opção "não quero ver efeitos" de cada jogador (`/elp effects`) fica salva **no próprio jogador**
(PersistentDataContainer), sem arquivos extras. A escolha de interface por admin
(`/elp menu auto|dialog|chest`) vale até o próximo reinício; o padrão global fica no `config.yml`.
