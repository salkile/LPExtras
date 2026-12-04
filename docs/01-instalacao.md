# 1. Instalação

## Requisitos

| Item | Versão |
|------|--------|
| Servidor | **Paper** (ou fork compatível, ex.: Purpur) **1.21 – 1.21.11** ou **26.3** |
| Java | 21 ou superior (Paper 26.x exige Java 25 — o LPExtras roda em ambos) |
| LuckPerms | 5.4 ou superior (testado com 5.5.93) — **obrigatório** |
| PlaceholderAPI | opcional (2.11+) |
| TAB (NEZNAMY) | opcional |

> **Spigot/CraftBukkit puro não é suportado.** O plugin usa Adventure, Display entities e a
> Dialog API, que são recursos do Paper.
>
> **Folia não é suportado** (o motor de animação usa o agendador global).

### Interface por versão

| Versão do servidor | Painel `/elp` |
|---|---|
| Paper 1.21.7 ou mais novo (inclui 26.3) | **Dialogs nativos** (formulários com campos, sliders e botões) |
| Paper 1.21 – 1.21.5 | **Menus de baú** (mesmas funções; campos de texto pelo chat) |

A detecção é automática. Nenhuma configuração é necessária.

## Instalando

1. Pare o servidor.
2. Copie para `plugins/`:
   - `LuckPerms-Bukkit-x.x.x.jar` (se ainda não tiver)
   - `LPExtras-1.1.1.jar`
3. Inicie o servidor. No console deve aparecer algo como:

   ```
   [LPExtras] LPExtras v1.1.1 habilitado · Minecraft 26.3 · Dialogs nativos: sim · 8 perfis visuais · 12 presets
   ```

4. Os arquivos `config.yml`, `visuals.yml` e `presets.yml` são criados em `plugins/LPExtras/`.

## Primeiro uso

O `visuals.yml` padrão já vem com perfis para os grupos
`dono`, `dev`, `master`, `ego_supremo`, `admin`, `mod`, `vip` e `default`.
Perfis de grupos que **não existem** no seu LuckPerms são ignorados — nada é criado no LP.

Se seus grupos têm outros nomes, você tem duas opções:

- **Pelo jogo (recomendado):** `/elp` → **Visual** → escolha o grupo → aplique um preset ou edite.
- **Pelo arquivo:** renomeie as chaves em `visuals.yml` para os nomes dos seus grupos e rode `/elp reload`.

### Verificando a instalação

No console:

```
elp version
elp debug
elp debug selftest
```

- `version` mostra versão do servidor, da API do LuckPerms e se os Dialogs estão disponíveis.
- `debug` mostra o estado do motor (rigs ativos, entidades, custo por tick).
- `debug selftest` roda o autoteste completo. Resultado esperado: **`AUTOTESTE OK (6/6)`**.

## Atualizando

1. Pare o servidor, **apague o `.jar` antigo**, coloque o novo e inicie. Dois jars do LPExtras na
   pasta dão `Ambiguous plugin name`.
2. Seus arquivos `visuals.yml` e `presets.yml` são preservados.
3. Novas opções do `config.yml` são adicionadas sozinhas, com o valor padrão (seus valores e
   comentários são mantidos).
4. **Da 1.0.x para a 1.1.0:** efeitos de partícula são removidos e a "queda" vira símbolos `❄`.
   Antes de alterar, o plugin salva cópias em `visuals-backup-1.0.yml` e `presets-backup-1.0.yml`.
   Veja [Migração](07-efeitos-movimentos.md#migração-de-configs-antigas-10x).

## Desinstalando

Basta remover o `.jar`. O LPExtras nunca grava dados próprios no LuckPerms, então suas
permissões e grupos ficam intactos. As entidades de exibição são temporárias e marcadas;
se sobrar alguma após um crash, o plugin remove na próxima inicialização (ou ao carregar o chunk).

## Usando com ViaVersion (clientes antigos)

Clientes anteriores à 1.21.6 não entendem Dialogs. Se seu servidor aceita clientes antigos via
ViaVersion, coloque no `config.yml`:

```yaml
interface:
  mode: CHEST
```

ou deixe cada admin com cliente antigo escolher `/elp menu chest`.

Se o **servidor** falhar ao montar/enviar um Dialog (erro interno), o plugin registra o erro no
console e passa a usar menus de baú para todos até o próximo reinício/`/elp reload`.
