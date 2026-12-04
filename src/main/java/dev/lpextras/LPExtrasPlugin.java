package dev.lpextras;

import dev.lpextras.api.LPExtrasAPI;
import dev.lpextras.command.ElpCommand;
import dev.lpextras.engine.AnimationEngine;
import dev.lpextras.engine.ClientMount;
import dev.lpextras.engine.MobPackets;
import dev.lpextras.gui.PanelService;
import dev.lpextras.listener.PlayerListener;
import dev.lpextras.lp.LPService;
import dev.lpextras.menu.Menus;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Sched;
import dev.lpextras.visual.PresetStore;
import dev.lpextras.visual.ProfileStore;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.group.GroupDataRecalculateEvent;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * LPExtras — extensão visual e administrativa do LuckPerms.
 * O LuckPerms continua responsável por toda a estrutura de permissões; o LPExtras adiciona
 * painéis nativos (Dialog API), tags animadas, gradientes, efeitos e um rastreador de permissões.
 */
public final class LPExtrasPlugin extends JavaPlugin {

    private final Settings settings = new Settings();
    private LPService lp;
    private ProfileStore profiles;
    private PresetStore presets;
    private PanelService panels;
    private AnimationEngine engine;
    private Menus menus;
    private final List<EventSubscription<?>> subscriptions = new ArrayList<>();
    private final Set<UUID> pendingRefresh = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean pendingAll = new AtomicBoolean();

    @Override
    public void onEnable() {
        RegisteredServiceProvider<LuckPerms> rsp = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (rsp == null) {
            getLogger().severe("LuckPerms não encontrado! O LPExtras depende do LuckPerms. Desabilitando.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        Sched.init(this);
        saveDefaultConfig();
        migrateConfig();
        settings.load(getConfig());
        Msg.configure(settings.prefix, settings.clickSound);
        ClientMount.init(getLogger(), settings.clientMount);
        MobPackets.init(getLogger(), settings.mobsEnabled && settings.mobsPackets);

        lp = new LPService(rsp.getProvider());
        profiles = new ProfileStore(this);
        profiles.load();
        presets = new PresetStore(this);
        presets.load();
        panels = new PanelService(this);
        panels.register(Bukkit.getPluginManager());
        engine = new AnimationEngine(this);
        menus = new Menus(this);

        PluginCommand cmd = getCommand("elp");
        if (cmd != null) {
            ElpCommand exec = new ElpCommand(this);
            cmd.setExecutor(exec);
            cmd.setTabCompleter(exec);
        }
        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
        subscribeLuckPerms();

        LPExtrasAPI api = new LPExtrasAPI(this);
        Bukkit.getServicesManager().register(LPExtrasAPI.class, api, this, ServicePriority.Normal);

        engine.start();
        hookPlaceholderApi();

        getLogger().info("LPExtras v" + getPluginMeta().getVersion() + " habilitado · Minecraft " + Bukkit.getMinecraftVersion()
                + " · Dialogs nativos: " + (panels.dialogsSupported() ? "sim" : "não (usando menus de baú)")
                + " · " + profiles.all().size() + " perfis visuais · " + presets.all().size() + " presets");
        warnDuplicateJars();
    }

    /** Avisa quando há mais de um jar do LPExtras em plugins/ (o servidor pode estar carregando o antigo). */
    private void warnDuplicateJars() {
        try {
            java.io.File own = getFile();
            java.io.File dir = own.getParentFile();
            java.io.File[] jars = dir == null ? null : dir.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).contains("lpextras") && n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
            if (jars == null || jars.length < 2) return;
            java.util.List<String> names = new java.util.ArrayList<>();
            for (java.io.File f : jars) names.add(f.getName());
            getLogger().warning("ATENÇÃO: há " + jars.length + " jars do LPExtras em plugins/: " + String.join(", ", names));
            getLogger().warning("O servidor carregou só um deles: " + own.getName() + " (v" + getPluginMeta().getVersion() + ")."
                    + " Pare o servidor, apague os outros e deixe apenas o jar mais novo.");
        } catch (Exception ignored) {
            // só um aviso
        }
    }

    @Override
    public void onDisable() {
        for (EventSubscription<?> s : subscriptions) {
            try {
                s.close();
            } catch (Exception ignored) {
                // ignora
            }
        }
        subscriptions.clear();
        if (engine != null) engine.stop();
        LPExtrasAPI.clear();
        Bukkit.getServicesManager().unregisterAll(this);
    }

    private void subscribeLuckPerms() {
        var bus = lp.api().getEventBus();
        // Alterações de grupos/usuários (por qualquer meio: comandos do LP, web editor, LPExtras) refletem nas tags.
        subscriptions.add(bus.subscribe(this, UserDataRecalculateEvent.class, e -> {
            UUID id = e.getUser().getUniqueId();
            if (pendingRefresh.add(id)) {
                Sched.later(2L, () -> {
                    pendingRefresh.remove(id);
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) engine.refresh(p);
                });
            }
        }));
        subscriptions.add(bus.subscribe(this, GroupDataRecalculateEvent.class, e -> {
            if (pendingAll.compareAndSet(false, true)) {
                Sched.later(5L, () -> {
                    pendingAll.set(false);
                    engine.refreshAll(true);
                });
            }
        }));
    }

    private volatile boolean papiHooked;

    /** PlaceholderAPI ativo (o chat.format aceita %placeholders% de outros plugins). */
    public boolean papiHooked() {
        return papiHooked;
    }

    private void hookPlaceholderApi() {
        if (!settings.compatPapi || Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) return;
        try {
            new dev.lpextras.hook.PapiExpansion(this).register();
            papiHooked = true;
            getLogger().info("PlaceholderAPI detectado: placeholders %lpextras_*% registrados.");
        } catch (Throwable t) {
            getLogger().warning("Falha ao registrar placeholders: " + t.getMessage());
        }
    }

    /**
     * Atualiza um config.yml de versão anterior: remove as opções de partículas (o sistema de
     * partículas foi removido na 1.1.0) e acrescenta as novas opções com o valor padrão.
     * Os comentários e os demais valores do arquivo são preservados.
     */
    private void migrateConfig() {
        org.bukkit.configuration.file.FileConfiguration c = getConfig();
        boolean changed = false;
        for (String old : new String[]{"visual.particle-interval", "visual.force-particles", "visual.own-particles"}) {
            if (c.isSet(old)) {
                c.set(old, null);
                changed = true;
            }
        }
        String[][] added = {
                {"visual.client-mount", "true"},
                {"chat.readable-colors", "true"},
                {"tablist.frames-per-cycle", "20"},
                {"tablist.max-packets-per-second", "2000"},
                {"tablist.readable-colors", "true"},
                {"visual.mobs.enabled", "true"},
                {"visual.mobs.packets", "true"},
                {"visual.mobs.max-per-player", "4"},
        };
        for (String[] a : added) {
            if (!c.isSet(a[0])) {
                c.set(a[0], a[1].equals("true") ? Boolean.TRUE : a[1].equals("false") ? Boolean.FALSE : (Object) Integer.parseInt(a[1]));
                changed = true;
            }
        }
        if (changed) {
            saveConfig();
            getLogger().info("config.yml atualizado para a versão " + getPluginMeta().getVersion()
                    + " (opções de partículas removidas, novas opções adicionadas).");
        }
    }

    /** Relê config.yml, visuals.yml e presets.yml e reinicia o motor visual. */
    public void reloadAll() {
        reloadConfig();
        settings.load(getConfig());
        Msg.configure(settings.prefix, settings.clickSound);
        ClientMount.init(getLogger(), settings.clientMount);
        MobPackets.init(getLogger(), settings.mobsEnabled && settings.mobsPackets);
        profiles.load();
        presets.load();
        panels.resetFallback();
        engine.stop();
        engine.start();
    }

    /** Salva visuals.yml e recria as animações. */
    public void saveVisuals() {
        profiles.save();
        engine.refreshAll(true);
    }

    public Settings settings() {
        return settings;
    }

    public LPService lp() {
        return lp;
    }

    public ProfileStore profiles() {
        return profiles;
    }

    public PresetStore presets() {
        return presets;
    }

    public PanelService panels() {
        return panels;
    }

    public AnimationEngine engine() {
        return engine;
    }

    public Menus menus() {
        return menus;
    }
}
