# 3. Comandos e permissões

Comando principal: **`/elp`** (atalhos: `/lpextras`, `/lpx`). Todos os subcomandos têm autocompletar com TAB. Aliases em português: `versao`, `rastrear`, `jogador`, `grupo`, `efeitos`, `bau`.

## Comandos

| Comando | Permissão | Descrição |
|---|---|---|
| `/elp` | `lpextras.use` | Abre o painel principal (as seções visíveis dependem das outras permissões) |
| `/elp reload` | `lpextras.reload` | Relê `config.yml`, `visuals.yml` e `presets.yml` e reaplica tudo |
| `/elp preview <grupo>` | `lpextras.preview` | Mostra a tag + efeitos do grupo na sua frente por `preview-seconds` |
| `/elp debug` | `lpextras.debug` | Estado do motor: rigs, entidades, custo por tick, tipo de seguimento (rígido/teleporte), cache de quadros, trocas na lista TAB, Dialogs, TAB, **mobs visuais** (disponibilidade, pacotes, permissões). No jogo também mostra o diagnóstico da **sua** tag |
| `/elp debug <jogador>` | `lpextras.debug` | Grupo/perfil do jogador, efeitos e entidades, quantos o veem e se a tag está montada (seguimento rígido) |
| `/elp debug selftest` | `lpextras.debug` | Autoteste completo (pode rodar pelo console) |
| `/elp version` | — | Versões do plugin, servidor, API do LuckPerms e suporte a Dialogs |
| `/elp trace <permissão>` | `lpextras.permissions` | Abre o rastreador: quais grupos definem a permissão e com qual valor/contexto |
| `/elp player [nome\|uuid]` | `lpextras.players` | Abre o painel de um jogador (sem argumento: pesquisa) |
| `/elp group [grupo]` | `lpextras.groups` ou `lpextras.visual` | Abre o painel de um grupo (sem argumento: lista) |
| `/elp preset list` | `lpextras.presets` | Lista os presets com prévia colorida no chat |
| `/elp preset apply <preset> <grupo>` | `lpextras.presets` | Aplica um preset a um grupo |
| `/elp preset export <id>` | `lpextras.presets` | Exporta para `presets/export/<id>.yml` |
| `/elp preset import` | `lpextras.presets` | Importa todos os `.yml` de `presets/import/` |
| `/elp menu <auto\|dialog\|chest>` | — | Escolhe o tipo de interface só para você |
| `/elp effects` | `lpextras.toggle` | Liga/desliga **ver** os efeitos dos outros jogadores (salvo no jogador) |
| `/elp help` | — | Ajuda |

> O console pode usar `reload`, `debug`, `debug selftest`, `version`, `trace` (resultado em texto),
> `preset list/apply/export/import`. Painéis exigem um jogador.

## Permissões

| Permissão | Padrão | Concede |
|---|---|---|
| `lpextras.admin` | op | **Tudo** abaixo (exceto `toggle`, que já é de todos) |
| `lpextras.use` | op | Abrir o `/elp` |
| `lpextras.groups` | op | Criar, editar (prefixo, sufixo, peso, contexto), excluir grupos e gerenciar membros |
| `lpextras.inheritance` | op | Gerenciar heranças entre grupos |
| `lpextras.permissions` | op | Permissões de grupos (true/false/unset) e o Inspetor de permissões |
| `lpextras.visual` | op | Editor visual (Tag Studio): tags, gradientes e efeitos |
| `lpextras.mobs` | op | Usar e configurar mobs visuais (categoria Mobs do Minecraft) |
| `lpextras.mobs.see` | op | Ver os mobs visuais de outros jogadores (quando a visibilidade do mob é \"Com permissão\") |
| `lpextras.players` | op | Gerenciar jogadores (grupos, permissões individuais/temporárias) |
| `lpextras.preview` | op | Pré-visualizar |
| `lpextras.presets` | op | Aplicar, criar, exportar e importar presets |
| `lpextras.settings` | op | Seção Configurações do painel |
| `lpextras.reload` | op | `/elp reload` |
| `lpextras.debug` | op | `/elp debug` e autoteste |
| `lpextras.toggle` | **todos** | `/elp effects` |

### Cargos sugeridos

**Designer / staff "só visual"** — edita tags e animações, mas **não** mexe em permissões nem grupos:

```
/lp group designer permission set lpextras.use true
/lp group designer permission set lpextras.visual true
/lp group designer permission set lpextras.preview true
/lp group designer permission set lpextras.presets true
```

No painel, ele verá apenas **Visual** (e Presets). Ao abrir um grupo, vai direto ao editor visual —
botões de prefixo, permissões, heranças, membros e excluir não aparecem.

**Moderador** — gerencia jogadores e consulta permissões:

```
/lp group mod permission set lpextras.use true
/lp group mod permission set lpextras.players true
/lp group mod permission set lpextras.permissions true
```

**Administrador** — tudo:

```
/lp group admin permission set lpextras.admin true
```

> **Importante:** as permissões do LPExtras controlam o acesso **ao painel**. Quem tem
> `lpextras.groups`/`lpextras.players`/`lpextras.permissions` pode alterar o LuckPerms pelo painel
> com o mesmo efeito de usar `/lp`. Conceda com o mesmo cuidado que você concede `luckperms.*`.
>
> Toda alteração feita pelo painel passa pela API oficial do LuckPerms: aparece em
> `/lp log`, é sincronizada com outros servidores (se você usa MySQL + messaging service)
> e dispara os eventos normais do LuckPerms.
