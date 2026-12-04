# 9. Inspetor de permissões

`/elp` → **Permissões** (permissão `lpextras.permissions`).
Tudo é **somente leitura** até você clicar num grupo/jogador para editar.

## Pesquisa

Digite no campo **Permissão / prefixo / plugin** e escolha o **modo**:

| Modo | Exemplo | Resultado |
|---|---|---|
| **Permissão exata** | `essentials.fly` | Rastreamento completo (abaixo) |
| **Prefixo de permissão** | `essentials.` | Todas as permissões que começam com o prefixo, por grupo (✔ true / ✖ false), e quantos jogadores têm nós individuais nele |
| **Nome do plugin** | `Essentials` | Quantas permissões o plugin declara e quais delas cada grupo define |

Atalho por comando: **`/elp trace <permissão>`** (funciona também no console, em texto).

## Rastreamento: "de onde vem essa permissão?"

Para uma permissão exata, o painel mostra:

**Grupos** — para cada grupo, o **valor efetivo** considerando heranças:

```
✔ vip      true  · direta
✔ dono     true  · herdada de vip
✖ banido   false · direta
✔ dev      true  · direta [world=world_nether] ⌚6d 23h
```

- **direta** = o nó está no próprio grupo.
- **herdada de X** = o valor vem do grupo X pela cadeia de heranças.
- `[contexto]` = só vale naquele contexto (mundo, servidor…).
- `⌚` = nó temporário, com tempo restante.

**Jogadores com nó individual** — quem tem essa permissão definida diretamente
(até 20 listados, com contexto e expiração). A busca consulta o banco do LuckPerms, então
inclui jogadores **offline**.

**Registrada por plugin** — se algum plugin declara essa permissão e qual o padrão dela
(`op`, `true`, `false`). "Não" costuma indicar erro de digitação ou plugin removido.

Cada grupo e jogador listado vira um **botão** que abre direto a tela de edição
(as permissões do grupo já filtradas por essa permissão).

Para um **jogador específico**, use `/elp player <nome>` → **⌕ Verificar permissão**:
mostra o valor final para ele e a origem exata (nó próprio ou qual grupo).

## Diagnósticos automáticos

| Botão | O que encontra | Por que importa |
|---|---|---|
| **⚠ Permissões conflitantes** | A mesma permissão como `true` e `false` no mesmo grupo (em contextos diferentes), e grupos que sobrescrevem com valor oposto o que herdam (ex.: `sobrescreve vip (true → false)`) | Resultado depende de prioridade/contexto e confunde quem administra |
| **⎘ Permissões duplicadas** | Permissões definidas num grupo com o **mesmo valor e contexto** que ele já herda (nós temporários não contam) | Redundância: dá trabalho dobrado ao alterar |
| **✖ Permissões negadas** | Todos os nós `false` dos grupos | Revisar negações esquecidas ("por que o mod não consegue X?") |
| **? Possivelmente sem uso** | Permissões em grupos que **nenhum plugin instalado registra** | Restos de plugins removidos ou erros de digitação. *Atenção:* alguns plugins checam permissões sem registrá-las — confirme antes de apagar |

## Tutorial: limpando permissões após remover um plugin

1. `/elp` → **Permissões** → **? Possivelmente sem uso**.
2. Anote as permissões do plugin removido (ex.: `oldplugin.*`).
3. Pesquise o prefixo `oldplugin.` no modo **Prefixo de permissão** para ver todos os grupos
   e jogadores afetados.
4. Clique em cada grupo → permissão → **Unset (remover)**.

## Tutorial: "o moderador não consegue usar /kick"

1. `/elp trace essentials.kick`.
2. Se aparecer `✖ mod false · herdada de ajudante`, a negação vem do grupo **ajudante**.
3. Clique em **ajudante** → permissão → **Unset**. Ou, se a negação for intencional para
   ajudantes, defina `true` diretamente no grupo **mod** (o nó direto vence o herdado).
