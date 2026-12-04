package dev.lpextras.util;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Agendamento: garante a execução na thread principal do servidor. */
public final class Sched {

    private static Plugin plugin;

    private Sched() {}

    public static void init(Plugin p) {
        plugin = p;
    }

    public static void sync(Runnable r) {
        if (plugin == null || !plugin.isEnabled()) return;
        if (Bukkit.isPrimaryThread()) {
            safe(r);
        } else {
            Bukkit.getScheduler().runTask(plugin, () -> safe(r));
        }
    }

    public static void later(long ticks, Runnable r) {
        if (plugin == null || !plugin.isEnabled()) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> safe(r), ticks);
    }

    public static void async(Runnable r) {
        if (plugin == null || !plugin.isEnabled()) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> safe(r));
    }

    /** Executa o callback na thread principal quando o future terminar (erros são registrados). */
    public static <T> void then(CompletableFuture<T> future, Consumer<T> ok, Consumer<Throwable> err) {
        future.whenComplete((v, ex) -> sync(() -> {
            if (ex != null) {
                plugin.getLogger().log(Level.WARNING, "Operação assíncrona falhou", ex);
                if (err != null) err.accept(ex);
            } else if (ok != null) {
                ok.accept(v);
            }
        }));
    }

    private static void safe(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            plugin.getLogger().log(Level.SEVERE, "Erro em tarefa do LPExtras", t);
        }
    }
}
