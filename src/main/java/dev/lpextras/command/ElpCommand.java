package dev.lpextras.command;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.AnimationEngine;
import dev.lpextras.gui.PanelService;
import dev.lpextras.lp.LPService;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.VisualProfile;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.util.Tristate;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /elp [reload|preview|debug|version|trace|player|group|effects|menu|preset|help] */
public final class ElpCommand implements TabExecutor {

    private static final List<String> SUBS = List.of("reload", "preview", "debug", "version", "trace", "player", "group", "effects", "menu", "preset", "help");
    private final LPExtrasPlugin plugin;

    public ElpCommand(LPExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    private static boolean has(CommandSender s, String perm) {
        return s.hasPermission("lpextras.admin") || s.hasPermission(perm);
    }

    private boolean deny(CommandSender s, String perm) {
        if (has(s, perm)) return false;
        Msg.err(s, "Você não tem permissão (" + perm + ").");
        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player p) {
                plugin.menus().openMain(p);
            } else {
                help(sender, label);
            }
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                if (deny(sender, "lpextras.reload")) return true;
                plugin.reloadAll();
                Msg.ok(sender, "Configurações, perfis visuais e presets recarregados.");
            }
            case "version", "versao" -> Msg.send(sender, "<gray>LPExtras <white>v" + plugin.getPluginMeta().getVersion()
                    + "</white> · Servidor <white>" + Bukkit.getMinecraftVersion() + "</white> · " + Bukkit.getName()
                    + " · LuckPerms API <white>" + plugin.lp().api().getPluginMetadata().getApiVersion()
                    + "</white> · Dialogs: " + (plugin.panels().dialogsSupported() ? "<green>sim" : "<red>não (baú)"));
            case "preview" -> {
                if (!(sender instanceof Player p)) {
                    Msg.err(sender, "Apenas jogadores.");
                    return true;
                }
                if (deny(sender, "lpextras.preview")) return true;
                if (args.length < 2) {
                    Msg.err(sender, "Uso: /" + label + " preview <grupo>");
                    return true;
                }
                plugin.menus().visual.preview(p, args[1].toLowerCase(Locale.ROOT));
            }
            case "debug" -> {
                if (deny(sender, "lpextras.debug")) return true;
                debug(sender, args);
            }
            case "trace", "rastrear" -> {
                if (deny(sender, "lpextras.permissions")) return true;
                if (args.length < 2) {
                    Msg.err(sender, "Uso: /" + label + " trace <permissão>");
                    return true;
                }
                if (sender instanceof Player p) {
                    plugin.menus().inspector.trace(p, args[1]);
                } else {
                    for (LPService.Trace t : plugin.lp().traceGroups(args[1])) {
                        if (t.value() == Tristate.UNDEFINED) continue;
                        Msg.send(sender, "<white>" + t.holder() + "</white> = " + t.value().name().toLowerCase() + " <gray>(" + (t.inherited() ? "herdada de " + t.origin() : "direta") + ", " + t.context() + ")");
                    }
                }
            }
            case "player", "jogador" -> {
                if (!(sender instanceof Player p) || deny(sender, "lpextras.players")) return true;
                if (args.length < 2) plugin.menus().players.openSearch(p, 0);
                else plugin.menus().players.search(p, args[1]);
            }
            case "group", "grupo" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 2) {
                    if (has(sender, "lpextras.groups")) plugin.menus().groups.openList(p, 0);
                    else plugin.menus().visual.openGroupList(p, 0);
                } else plugin.menus().groups.openGroup(p, args[1].toLowerCase(Locale.ROOT));
            }
            case "effects", "efeitos" -> {
                if (!(sender instanceof Player p) || deny(sender, "lpextras.toggle")) return true;
                boolean on = plugin.engine().toggleOptOut(p);
                Msg.send(p, on ? "<green>Você voltou a ver os efeitos dos outros jogadores." : "<yellow>Efeitos dos outros jogadores ocultados para você.");
            }
            case "menu" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 2) {
                    Msg.send(p, "<gray>Interface atual: <white>" + (plugin.panels().usesDialogs(p) ? "dialog" : "baú") + "</white>. Uso: /" + label + " menu <auto|dialog|chest>");
                    return true;
                }
                PanelService.Pref pref = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "dialog" -> PanelService.Pref.DIALOG;
                    case "chest", "bau", "baú" -> PanelService.Pref.CHEST;
                    default -> PanelService.Pref.AUTO;
                };
                plugin.panels().setPreference(p, pref);
                Msg.ok(p, "Preferência de interface: " + pref.name().toLowerCase());
            }
            case "preset" -> {
                if (deny(sender, "lpextras.presets")) return true;
                preset(sender, label, args);
            }
            default -> help(sender, label);
        }
        return true;
    }

    private void preset(CommandSender sender, String label, String[] args) {
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        switch (action) {
            case "export" -> {
                if (args.length < 3) {
                    Msg.err(sender, "Uso: /" + label + " preset export <id>");
                    return;
                }
                try {
                    File f = plugin.presets().export(args[2]);
                    Msg.ok(sender, "Exportado: <white>" + f.getPath());
                } catch (Exception e) {
                    Msg.err(sender, e.getMessage());
                }
            }
            case "import" -> {
                List<File> files = plugin.presets().importable();
                if (files.isEmpty()) {
                    Msg.err(sender, "Nenhum arquivo em " + plugin.presets().importDir().getPath());
                    return;
                }
                List<String> all = new ArrayList<>();
                for (File f : files) all.addAll(plugin.presets().importFile(f));
                Msg.ok(sender, "Importados: <white>" + String.join(", ", all));
            }
            case "apply" -> {
                if (args.length < 4) {
                    Msg.err(sender, "Uso: /" + label + " preset apply <preset> <grupo>");
                    return;
                }
                VisualProfile pr = plugin.presets().get(args[2]);
                Group g = plugin.lp().group(args[3]);
                if (pr == null || g == null) {
                    Msg.err(sender, "Preset ou grupo inválido.");
                    return;
                }
                plugin.profiles().getOrCreate(g.getName()).applyPreset(pr);
                plugin.saveVisuals();
                Msg.ok(sender, "Preset " + pr.id + " aplicado em " + g.getName() + ".");
            }
            default -> {
                long now = System.currentTimeMillis();
                Msg.send(sender, "<gray>Presets disponíveis:");
                for (VisualProfile pr : plugin.presets().all()) {
                    sender.sendMessage(Text.mm(" <dark_gray>•</dark_gray> <white>" + Text.esc(pr.id) + "</white> ")
                            .append(TagRenderer.renderInline(pr.tag, pr.tag.text.isBlank() ? pr.id.toUpperCase(Locale.ROOT) : pr.tag.text, now))
                            .append(Text.mm(" <gray>" + Text.esc(pr.description))));
                }
            }
        }
    }

    private void debug(CommandSender sender, String[] args) {
        AnimationEngine e = plugin.engine();
        if (args.length >= 2 && args[1].equalsIgnoreCase("selftest")) {
            SelfTest.run(plugin, sender);
            return;
        }
        if (args.length >= 2) {
            Player t = Bukkit.getPlayerExact(args[1]);
            if (t == null) {
                Msg.err(sender, "Jogador offline.");
                return;
            }
            playerFx(sender, e, t);
            return;
        }
        Msg.send(sender, "<gold>Debug do LPExtras");
        Msg.send(sender, "<gray>Servidor: <white>" + Bukkit.getName() + " " + Bukkit.getVersion());
        Msg.send(sender, "<gray>Minecraft: <white>" + Bukkit.getMinecraftVersion() + "</white> · Java <white>" + System.getProperty("java.version"));
        Msg.send(sender, "<gray>Dialog API: " + (plugin.panels().dialogsSupported() ? "<green>disponível" : "<red>indisponível (menus de baú)"));
        Msg.send(sender, "<gray>Motor visual: " + (plugin.settings().visualEnabled ? "<green>ligado" : "<red>desligado") + " <gray>· modo da tag: <white>" + e.effectiveMode()
                + " <gray>· TAB plugin: <white>" + (Bukkit.getPluginManager().getPlugin("TAB") != null) + " <gray>· tablist: <white>" + (plugin.settings().tablistEnabled && !e.tablistBlocked()));
        Msg.send(sender, "<gray>Rigs: <white>" + e.rigCount() + "</white> (animando: <white>" + e.animatedCount() + "</white>) · prévias: <white>" + e.previewCount()
                + "</white> · entidades: <white>" + e.entityCount());
        Msg.send(sender, String.format(Locale.ROOT, "<gray>Custo do motor por tick: média <white>%.3f ms</white> (CPU <white>%s</white>) · pico (5s) <white>%.3f ms</white> · ticks: <white>%d",
                e.avgTickMillis(), e.avgCpuMillis() < 0 ? "n/d" : String.format(Locale.ROOT, "%.3f ms", e.avgCpuMillis()), e.peakTickMillis(), e.ticks()));
        Msg.send(sender, "<gray>Seguimento da tag: " + (dev.lpextras.engine.ClientMount.available()
                ? "<green>rígido</green> <dark_gray>(montada no cliente, como um nametag vanilla)"
                : "<yellow>por teleporte</yellow> <dark_gray>(" + Text.esc(String.valueOf(dev.lpextras.engine.ClientMount.failure())) + ")")
                + " <gray>· vínculos enviados: <white>" + dev.lpextras.engine.ClientMount.sent());
        Msg.send(sender, "<gray>Mobs visuais: " + (plugin.settings().mobsEnabled
                ? (dev.lpextras.engine.MobPackets.available()
                    ? "<green>disponível</green> <dark_gray>(pacote NMS · max " + plugin.settings().maxMobEntities + "/jogador)"
                    : "<red>indisponível</red> <dark_gray>(" + Text.esc(String.valueOf(dev.lpextras.engine.MobPackets.failure())) + ")")
                : "<red>desligado</red> <dark_gray>(visual.mobs.enabled: false)")
                + " <gray>· pacotes enviados: <white>" + dev.lpextras.engine.MobPackets.sent());
        Msg.send(sender, "<gray>Permissões: <white>lpextras.mobs=" + (sender.hasPermission("lpextras.mobs") ? "<green>sim" : "<red>não")
                + "</white> · <white>lpextras.mobs.see=" + (sender.hasPermission("lpextras.mobs.see") ? "<green>sim" : "<red>não") + "</white>");
        Msg.send(sender, "<gray>Frames: cache <white>" + e.frames().hits() + "</white> reaproveitados / <white>" + e.frames().misses()
                + "</white> calculados · trocas na lista TAB: <white>" + e.tabUpdates() + "</white> · relógio único: <white>" + e.now());
        Msg.send(sender, "<gray>Perfis: <white>" + plugin.profiles().all().size() + "</white> · presets: <white>" + plugin.presets().all().size()
                + "</white> · grupos LP: <white>" + plugin.lp().groups().size());
        chatInfo(sender);
        if (sender instanceof Player self) playerFx(sender, e, self);
    }

    /**
     * Quem mexe no chat: se outro plugin de chat formatar a mensagem depois do LPExtras (ou cancelar e
     * reenviar), é o formato dele que aparece — normalmente com o prefixo do LuckPerms.
     */
    @SuppressWarnings("deprecation")
    private void chatInfo(CommandSender sender) {
        Msg.send(sender, "<gray>Chat do LPExtras: " + (plugin.settings().chatEnabled
                ? "<green>ligado</green> <dark_gray>(formata em prioridade HIGH)" : "<red>desligado</red> <dark_gray>(chat.enabled: false)"));
        java.util.Set<String> others = new java.util.TreeSet<>();
        for (org.bukkit.plugin.RegisteredListener rl : io.papermc.paper.event.player.AsyncChatEvent.getHandlerList().getRegisteredListeners()) {
            if (rl.getPlugin() != plugin) others.add(rl.getPlugin().getName() + " (" + rl.getPriority() + ")");
        }
        for (org.bukkit.plugin.RegisteredListener rl : org.bukkit.event.player.AsyncPlayerChatEvent.getHandlerList().getRegisteredListeners()) {
            if (rl.getPlugin() != plugin) others.add(rl.getPlugin().getName() + " (" + rl.getPriority() + ", legado)");
        }
        if (others.isEmpty()) {
            Msg.send(sender, "<gray>Outros plugins no evento de chat: <green>nenhum");
        } else {
            Msg.send(sender, "<yellow>Outros plugins no evento de chat: <white>" + Text.esc(String.join(", ", others)));
            Msg.send(sender, "<dark_gray>Se um deles é plugin de chat (formata ou reenvia a mensagem), ele passa por cima da tag do ELP:"
                    + " desligue a formatação dele ou use %lpextras_tag_chat% no formato dele.");
        }
    }

    /** Diagnóstico dos efeitos de um jogador (por que "não aparece"). */
    private void playerFx(CommandSender sender, AnimationEngine e, Player t) {
        AnimationEngine.Active a = e.active(t.getUniqueId());
        if (a == null) {
            Msg.send(sender, "<gray>" + t.getName() + ": <red>nenhum perfil visual</red> <gray>(o grupo dele não tem visual em visuals.yml"
                    + " — no chat do LPExtras ele aparece com o prefixo do LuckPerms)");
            return;
        }
        var prof = a.profile();
        int entities = 0;
        for (var spec : prof.effects) if (spec.enabled) entities += spec.count;
        dev.lpextras.engine.Rig rig = e.rigs().get(t.getUniqueId());
        Msg.send(sender, "<gray>" + t.getName() + ": grupo <white>" + a.group() + "</white> · perfil <white>" + prof.id + "</white> (" + prof.tag.mode.label + ")"
                + " · efeitos: <white>" + prof.effects.size() + "</white> (entidades: <white>" + entities + "</white>)");
        // mobs visuais do perfil: visibilidade configurada por efeito
        int mobCount = 0;
        java.util.Set<String> vis = new java.util.TreeSet<>();
        for (var spec : prof.effects) {
            if (spec.type == dev.lpextras.visual.EffectType.MOB && spec.enabled) {
                mobCount++;
                vis.add(spec.mob.visibility.name());
            }
        }
        if (mobCount > 0) {
            Msg.send(sender, "<gray>Mobs visuais: <white>" + mobCount + "</white> · visibilidade: <white>"
                    + String.join(", ", vis) + "</white>" + (t.hasPermission("lpextras.mobs.see") ? " <dark_gray>(você tem lpextras.mobs.see)" : ""));
        }
        if (rig == null) {
            Msg.send(sender, "<red>Sem rig ativo</red> <gray>(motor desligado, modo OFF sem efeitos ou jogador invisível/espectador).");
        } else {
            Msg.send(sender, "<gray>Veem a tag/efeitos: <white>" + rig.viewerCount() + "</white> jogador(es) · entidades: <white>" + rig.entityCount()
                    + "</white> · seguimento: " + (rig.isMounted() ? "<green>rígido (montado)" : "<yellow>por teleporte")
                    + (rig.isDimmed() ? " <gray>· <yellow>escondido (agachado)" : ""));
        }
        if (e.isOptedOut(t.getUniqueId())) {
            Msg.send(sender, "<yellow>⚠ " + t.getName() + " desligou os efeitos dos outros com <white>/elp effects</white>.");
        }
    }

    private void help(CommandSender s, String label) {
        Msg.send(s, "<gold>LPExtras <gray>— comandos:");
        s.sendMessage(Text.mm(" <yellow>/" + label + "</yellow> <gray>abre o painel principal"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " reload</yellow> <gray>recarrega arquivos"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " preview <grupo></yellow> <gray>pré-visualiza a tag de um grupo"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " debug [jogador|selftest]</yellow> <gray>informações do motor / autoteste"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " version</yellow> <gray>versão e compatibilidade"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " trace <permissão></yellow> <gray>rastreia uma permissão"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " player [nome]</yellow> <gray>gerencia um jogador"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " group [grupo]</yellow> <gray>gerencia um grupo"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " preset [list|apply|export|import]</yellow> <gray>presets"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " effects</yellow> <gray>liga/desliga ver efeitos dos outros"));
        s.sendMessage(Text.mm(" <yellow>/" + label + " menu <auto|dialog|chest></yellow> <gray>tipo de interface"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBS) if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String pre = args[1].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "preview", "group", "grupo" -> {
                    for (Group g : plugin.lp().groups()) if (g.getName().startsWith(pre)) out.add(g.getName());
                }
                case "player", "jogador", "debug" -> {
                    if (sub.equals("debug") && "selftest".startsWith(pre)) out.add("selftest");
                    for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase(Locale.ROOT).startsWith(pre)) out.add(p.getName());
                }
                case "menu" -> {
                    for (String s : List.of("auto", "dialog", "chest")) if (s.startsWith(pre)) out.add(s);
                }
                case "preset" -> {
                    for (String s : List.of("list", "apply", "export", "import")) if (s.startsWith(pre)) out.add(s);
                }
                default -> { }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("preset") && (args[1].equalsIgnoreCase("export") || args[1].equalsIgnoreCase("apply"))) {
            for (VisualProfile pr : plugin.presets().all()) if (pr.id.startsWith(args[2].toLowerCase(Locale.ROOT))) out.add(pr.id);
        } else if (args.length == 4 && args[0].equalsIgnoreCase("preset") && args[1].equalsIgnoreCase("apply")) {
            for (Group g : plugin.lp().groups()) if (g.getName().startsWith(args[3].toLowerCase(Locale.ROOT))) out.add(g.getName());
        }
        return out;
    }
}
