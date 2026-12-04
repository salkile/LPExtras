# 12. API para desenvolvedores

O LPExtras expõe uma API simples para outros plugins: registrar **movimentos personalizados**,
ler/alterar **perfis visuais** e **renderizar** a tag de um jogador.

## Dependência

O jar do LPExtras não é publicado em repositório Maven. Adicione-o como dependência local
(`provided`/`compileOnly`):

**Maven**

```xml
<dependency>
  <groupId>dev.lpextras</groupId>
  <artifactId>LPExtras</artifactId>
  <version>1.1.1</version>
  <scope>system</scope>
  <systemPath>${project.basedir}/libs/LPExtras-1.1.1.jar</systemPath>
</dependency>
```

**Gradle**

```kotlin
dependencies {
    compileOnly(files("libs/LPExtras-1.1.1.jar"))
}
```

No `plugin.yml` do seu plugin:

```yaml
softdepend: [LPExtras]   # ou depend
```

## Obtendo a API

```java
import dev.lpextras.api.LPExtrasAPI;

LPExtrasAPI api = LPExtrasAPI.get();   // IllegalStateException se o LPExtras não estiver habilitado
```

ou pelo ServicesManager do Bukkit:

```java
RegisteredServiceProvider<LPExtrasAPI> rsp =
        Bukkit.getServicesManager().getRegistration(LPExtrasAPI.class);
if (rsp != null) {
    LPExtrasAPI api = rsp.getProvider();
}
```

## Métodos

| Método | Descrição |
|---|---|
| `registerMovement(String id, MovementFunction fn)` | Registra um movimento; aparece no editor e pode ser usado em `visuals.yml` |
| `unregisterMovement(String id)` | Remove um movimento registrado |
| `List<String> movements()` | IDs de todos os movimentos (embutidos + registrados) |
| `VisualProfile getProfile(String group)` | Perfil visual do grupo (ou `null`) |
| `VisualProfile getOrCreateProfile(String group)` | Perfil do grupo, criando se não existir |
| `Collection<VisualProfile> getProfiles()` | Todos os perfis |
| `void save()` | Salva o `visuals.yml` e reaplica as animações |
| `String getActiveGroup(Player)` | Grupo cujo visual está ativo no jogador (ou `null`) |
| `Component renderTag(Player)` | Frame atual da tag (Adventure `Component`, gradiente no instante atual) |
| `void refresh(Player)` / `void refreshAll()` | Recalcula o visual de um jogador / de todos |
| `void preview(Player, String group)` | Mostra a pré-visualização de um grupo ao jogador |
| `void openPanel(Player)` | Abre o `/elp` (respeitando as permissões do jogador) |

Todos os métodos devem ser chamados na **thread principal** do servidor.

## Movimento personalizado

```java
import dev.lpextras.api.LPExtrasAPI;
import dev.lpextras.visual.MovementFrame;

public final class MeuPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        if (getServer().getPluginManager().isPluginEnabled("LPExtras")) {
            LPExtrasAPI.get().registerMovement("ZIGZAG", (phase, distance, f) -> {
                // phase: 0..1 contínuo ao longo do ciclo do efeito
                // distance: amplitude configurada (ou automática pela largura da tag)
                f.sx = distance * (2 * phase - 1);                               // esquerda → direita
                f.sy = 0.1 * Math.signum(Math.sin(phase * Math.PI * 8));         // degraus
            });
        }
    }

    @Override
    public void onDisable() {
        if (getServer().getPluginManager().isPluginEnabled("LPExtras")) {
            LPExtrasAPI.get().unregisterMovement("ZIGZAG");
        }
    }
}
```

Depois, em `visuals.yml` (ou no editor): `movement: ZIGZAG`.

### Campos do `MovementFrame`

O frame chega zerado (`reset()`) a cada chamada. Preencha o que precisar:

| Campo | Unidade | Significado |
|---|---|---|
| `sx`, `sy`, `sz` | blocos | Deslocamento **relativo à tela** (x = direita, y = cima, z = em direção a quem olha) |
| `wx`, `wy`, `wz` | blocos | Deslocamento **no mundo** (ex.: órbita 3D) |
| `spin` | radianos | Rotação extra (somada à rotação contínua configurada) |
| `scale` | multiplicador | `1` = normal, `0` = invisível |
| `alpha` | 0..1 | Opacidade (aplicada a símbolos; itens/blocos usam `scale`) |
| `jump` | boolean | `true` = teleporte sem interpolação neste frame (ex.: voltar ao início) |

A função é chamada com frequência (a cada keyframe, para cada cópia do efeito) — mantenha-a
**leve e sem alocações**.

## Alterando um perfil por código

```java
LPExtrasAPI api = LPExtrasAPI.get();
VisualProfile vp = api.getOrCreateProfile("vip");
vp.tag.text = "✦ VIP ✦";
vp.tag.mode = GradientMode.CYCLIC;
vp.tag.cycle = 4.0;
vp.tag.colors = new ArrayList<>(List.of(TextColor.fromHexString("#00FF88"), TextColor.fromHexString("#0088FF")));

EffectSpec star = new EffectSpec();
star.type = EffectType.TEXT;
star.text = "★";
star.movement = "ORBITAL";
star.count = 2;
vp.effects.add(star);

api.save();   // grava visuals.yml e reaplica
```

## Usando a tag em outro plugin

```java
Component tag = LPExtrasAPI.get().renderTag(player);
player.sendActionBar(tag.append(Component.text(" Bem-vindo!")));
```

Como o gradiente é calculado por um relógio global, chamar `renderTag` repetidamente
(ex.: a cada 2 ticks numa scoreboard) produz a mesma animação contínua e sincronizada do
resto do servidor.
