# 11. Desempenho

O motor de animação foi projetado para custar quase nada quando ninguém está olhando e pouco
quando muita gente está.

## O que o motor faz para economizar

| Técnica | Detalhe |
|---|---|
| **Seguimento no cliente** | A tag e os efeitos são montados no jogador **só no cliente** de quem olha. O próprio jogo os posiciona a cada frame, sem atraso. O servidor deixa de teleportar as entidades a cada tick: só reposiciona de vez em quando, quando o jogador se afastou mais de 3 blocos, para manter o rastreio |
| **Animação no cliente** | Os movimentos são enviados como *keyframes* de transformação a cada `transform-interval` ticks, e o cliente interpola entre eles. Efeitos `STATIC` sem giro recebem uma única transformação e depois nada mais |
| **Relógio único + cache de frames** | Um relógio, amostrado uma vez por tick, alimenta a tag, o TAB, o chat e os placeholders, então tudo fica sincronizado. Cada quadro (perfil + texto + instante) é calculado **uma vez** e reaproveitado por todos os jogadores do mesmo grupo e por todas as saídas, inclusive o MiniMessage e o texto legado do PlaceholderAPI |
| **TAB por quadros** | O ciclo de cores na lista é dividido em `tablist.frames-per-cycle` quadros (máx. 10/s), e um pacote só é enviado quando o quadro muda. Há um teto global de pacotes de lista por segundo |
| **Entidades reaproveitadas** | Cada jogador tem um "rig" com suas entidades criadas uma vez. Mudanças de cor/texto/movimento atualizam as mesmas entidades — nada é recriado a cada frame |
| **Só envia o que mudou** | O texto da tag só é reenviado quando o quadro do gradiente muda de fato. A cor dos símbolos e a transparência (fade) idem. Agachado, a animação pausa |
| **Visibilidade por jogador** | As entidades nascem invisíveis por padrão e são mostradas **apenas** a quem está dentro de `view-distance` (com margem para não piscar na borda) e pode ver o dono |
| **Pausa sem observadores** | Sem ninguém por perto, o rig para de animar |
| **Limite por jogador** | `max-entities-per-player` impede que um perfil exagerado crie dezenas de entidades |
| **Não persistentes** | As entidades não são salvas no mundo; sobras de um crash são removidas ao iniciar ou ao carregar o chunk |
| **Debounce de eventos do LuckPerms** | Várias alterações seguidas de permissão/grupo geram uma única atualização visual |

## Medindo no seu servidor

```
/elp debug
```

```
Rigs: 37 (animando: 12) · prévias: 0 · entidades: 61
Custo do motor por tick: média 0.180 ms (CPU 0.150 ms) · pico (5s) 0.900 ms · ticks: 128400
```

- **animando** = rigs com observadores por perto (os demais estão pausados).
- **média** = custo médio por tick (média móvel de ~50 ticks). Um tick tem 50 ms.
- **CPU** = tempo de CPU realmente gasto pela thread principal no motor (não conta esperas do
  sistema operacional). Se a média for bem maior que o CPU, a diferença é ruído da máquina, não o plugin.
- **pico (5s)** = maior tick nos últimos 5 segundos (inclui spawns de entidades em joins).

Para uma análise detalhada, use o **spark** (já vem no Paper): `/spark profiler start`,
espere 1–2 minutos, `/spark profiler stop` e procure por `dev.lpextras`.

### Medições de referência

Feitas no ambiente de testes do desenvolvimento (máquina virtual de **2 vCPUs**, compartilhada
com os bots de teste — um servidor dedicado tende a ser mais rápido):

| Cenário | Paper 26.3 | Paper 1.21.1 |
|---|---|---|
| Sem rigs | 0,001 ms/tick | 0,001 ms/tick |
| 8 rigs animando (autoteste, 11 entidades) | **0,02 ms/tick** | ~0,25 ms/tick |
| 2 jogadores reais (2 rigs) | — | ~0,4–0,5 ms/tick (CPU ~0,43 ms; pico 3–5 ms) |

Na 1.1.0, com 2 jogadores reais no Paper 26.3 (um deles com `membro_verde`: tag + 6 símbolos
animados), o motor ficou em **~0,24 ms/tick de CPU**. O envio de partículas, que era a maior parte
do custo na 1.0.x, deixou de existir, e o teleporte por tick foi trocado pela montagem no cliente.
Em máquinas pequenas a média em tempo de relógio inclui ruído do agendador do SO, por isso o
`/elp debug` mostra também o tempo de CPU.

O `/elp debug` mostra ainda:

```
Seguimento da tag: rígido (montada no cliente, como um nametag vanilla) · vínculos enviados: 58
Frames: cache 205 reaproveitados / 1323 calculados · trocas na lista TAB: 290 · relógio único: ...
```

## Ajustes

| Situação | Ajuste |
|---|---|
| Servidor cheio (150+ jogadores) | `view-distance: 32`, `text-interval: 3`, `tablist.frames-per-cycle: 12` |
| Spawn lotado (todos se vendo) | Reduza efeitos com `count` alto; prefira 1–2 efeitos por grupo |
| Animação "travando" | `transform-interval: 1` (mais keyframes, mais pacotes) |
| Tag atrasada/balançando | Confira `client-mount: true` e se o `/elp debug` mostra "Seguimento: rígido" |
| Muitos efeitos | Diminua `count` ou troque itens/blocos por símbolos (`TEXT`), que são os mais leves |
| Grupos `default`/membro com visual | Desative o visual do grupo padrão — é o grupo com mais jogadores |
| Desligar tudo temporariamente | `/elp` → Configurações → **Motor visual ativo** ✖ (ou `visual.enabled: false`) |

Cada jogador pode desligar a exibição dos efeitos **dos outros** para si com `/elp effects`
(útil para quem tem PC fraco).

## Rede

Por rig visível, cada observador recebe:

- atualizações de texto da tag (no máximo a cada `text-interval`, e só se o quadro mudou);
- keyframes de transformação dos efeitos animados (a cada `transform-interval`);
- um pacote minúsculo de montagem ao começar a ver o jogador, e outro de segurança a cada 2 s;
- uma reposição no servidor só quando o dono se afasta mais de 3 blocos da última (antes era um
  teleporte por tick por entidade).

Com os padrões, a tag sozinha gera ~10 pacotes pequenos por segundo por rig visível; com o jogador
andando são quase **zero pacotes de movimento** (antes eram 20 por segundo por entidade).
