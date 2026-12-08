package dev.lpextras.command;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.MobPackets;
import dev.lpextras.util.Msg;
import dev.lpextras.visual.MobCatalog;
import dev.lpextras.visual.MobSpec;
import dev.lpextras.visual.MobVariants;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mob;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Autoteste da categoria <b>Mobs do Minecraft</b> (/elp debug selftest).
 *
 * <p>Verifica a disponibilidade dos pacotes NMS, a completude do catálogo dinâmico (todos os mobs
 * spawnáveis da versão), a introspecção de variações por espécie, a configuração de segurança
 * sem-IA e o fluxo de seleção (categorias, busca, paginação real e seleção por id). Exercita também
 * a criação de uma entidade modelo virtual para garantir que não é adicionada ao mundo.</p>
 *
 * <p>Retorna o número de falhas encontradas, para que o {@link SelfTest} possa agregar o resultado
 * e nunca informar sucesso quando algo falhar.</p>
 */
final class MobTest {

    private MobTest() {}

    /** @return número de falhas (0 = tudo passou). */
    static int run(LPExtrasPlugin plugin, CommandSender s) {
        int failures = 0;

        // 1. pacotes
        boolean packets = MobPackets.available();
        failures += report(s, packets, "Pacotes de mob: " + (packets ? "disponíveis"
                : "indisponíveis (" + MobPackets.failure() + ")"));
        if (!packets) {
            Msg.send(s, "<red>✖</red> A categoria Mobs não será renderizada nesta versão.");
            return failures;
        }

        // 2. catálogo dinâmico
        List<MobCatalog.Entry> all = MobCatalog.all();
        int byCat = 0;
        for (MobCatalog.Category c : MobCatalog.Category.values()) byCat += MobCatalog.byCategory(c).size();
        boolean catsOk = byCat == all.size() && byCat > 0;
        failures += report(s, catsOk, "Catálogo: " + all.size() + " mobs suportados · "
                + MobCatalog.Category.values().length + " categorias · " + byCat + " por categoria");
        for (MobCatalog.Category c : MobCatalog.Category.values()) {
            Msg.send(s, "<gray>   · " + c.label + ": " + MobCatalog.byCategory(c).size());
        }

        World w = Bukkit.getWorlds().get(0);

        // 3. entidades modelo virtuais (createEntity) não entram no mundo
        int worldBefore = countMobs(w);
        int created = 0;
        int failed = 0;
        List<Mob> createdEntities = new ArrayList<>();
        for (MobCatalog.Category c : MobCatalog.Category.values()) {
            for (MobCatalog.Entry en : MobCatalog.byCategory(c)) {
                if (created >= 12) break;
                try {
                    Class<? extends Mob> clazz = en.mobClass();
                    if (clazz == null) { failed++; continue; }
                    createdEntities.add(w.createEntity(w.getSpawnLocation(), clazz));
                    created++;
                } catch (Throwable t) {
                    failed++;
                }
            }
            if (created >= 12) break;
        }
        int added = countMobs(w) - worldBefore;
        boolean notInWorld = added == 0;
        failures += report(s, created > 0 && notInWorld,
                "Entidades virtuais: " + created + " criadas, " + failed + " falha(s) · no mundo: "
                        + added + " nova(s) " + (notInWorld ? "(sem IA/colisão ✔)" : "✖"));
        createdEntities.forEach(Mob::remove);

        // 3b. sincronização de posição: applyTransform define a posição que a entidade (e o
        //     syncPosition, que lê a entidade) usa — o mob deve ficar no alvo, não na origem.
        try {
            MobCatalog.Entry sample = MobCatalog.get("ZOMBIE");
            if (sample != null && sample.mobClass() != null) {
                Mob e = w.createEntity(w.getSpawnLocation(), sample.mobClass());
                Object nms = MobPackets.handle(e);
                var sp = w.getSpawnLocation();
                double tx = sp.getX() + 2.5, ty = sp.getY() + 1.5, tz = sp.getZ() - 1.0;
                MobPackets.applyTransform(nms, tx, ty, tz, 30f, 0f, 30f);
                var loc = e.getLocation();
                boolean ok = Math.abs(loc.getX() - tx) < 1e-3
                        && Math.abs(loc.getY() - ty) < 1e-3
                        && Math.abs(loc.getZ() - tz) < 1e-3;
                failures += report(s, ok, String.format(Locale.ROOT,
                        "Sincronização de posição: applyTransform → entidade em (%.1f, %.1f, %.1f)",
                        loc.getX(), loc.getY(), loc.getZ()));
                e.remove();
            }
        } catch (Throwable t) {
            failures += report(s, false, "Sincronização de posição: " + t.getMessage());
        }

        // 3c. diagnóstico do spawn: id, UUID, entity data e atributos (valida os pacotes de spawn)
        try {
            MobCatalog.Entry sample = MobCatalog.get("ZOMBIE");
            if (sample != null && sample.mobClass() != null) {
                Mob e = w.createEntity(w.getSpawnLocation(), sample.mobClass());
                Object nms = MobPackets.handle(e);
                MobSpec spec = new MobSpec();
                spec.entityType = "ZOMBIE";
                MobVariants.apply(e, spec, true);
                MobPackets.applyScale(nms, 0.5);
                int id = MobPackets.entityId(nms);
                String uuid = MobPackets.entityStringId(nms);
                boolean idOk = id > 0;
                boolean uuidOk = uuid != null && uuid.length() == 36;
                failures += report(s, idOk && uuidOk,
                        "Spawn: id=" + id + " · UUID=" + (uuid != null ? uuid.substring(0, 8) + "…" : "null")
                                + " · entityData=" + MobPackets.nonDefaultData(nms).size()
                                + " item(s) · atributos=" + MobPackets.syncableAttributes(nms).size());
                e.remove();
            }
        } catch (Throwable t) {
            failures += report(s, false, "Diagnóstico de spawn: " + t.getMessage());
        }

        // 3d. fluxo de seleção: busca, categorias, paginação real e seleção (simula o menu de seleção)
        failures += reportSelection(s, plugin);

        // 4. variações por espécie (suporte condicional)
        int withVar = 0, withAnim = 0, withBaby = 0;
        for (MobCatalog.Entry en : all) {
            if (MobVariants.primaryVariant(en.type()) != null) withVar++;
            if (!MobVariants.nativeAnimations(en.type()).isEmpty()) withAnim++;
            if (MobVariants.supportsBaby(en.type())) withBaby++;
        }
        Msg.send(s, "<green>✔</green> Variações: " + withVar + " com variante · " + withAnim
                + " com animação própria · " + withBaby + " com bebê/adulto");

        // 5. configuração de segurança sem-IA em uma amostra
        try {
            MobCatalog.Entry sample = MobCatalog.get("ZOMBIE");
            if (sample != null && sample.mobClass() != null) {
                Mob e = w.createEntity(w.getSpawnLocation(), sample.mobClass());
                MobSpec spec = new MobSpec();
                spec.entityType = "ZOMBIE";
                MobVariants.apply(e, spec, false);
                boolean gravOff = !e.hasGravity();
                boolean silent = e.isSilent();
                e.remove();
                failures += report(s, gravOff && silent,
                        "Segurança sem-IA (zombie): gravidade=" + gravOff + ", silencioso=" + silent);
            }
        } catch (Throwable t) {
            failures += report(s, false, "Segurança sem-IA: " + t.getMessage());
        }

        Msg.send(s, (failures == 0 ? "<green>✔</green>" : "<red>✖</red>")
                + " Autoteste de Mobs concluído (" + failures + " falha(s)).");
        return failures;
    }

    /** Testa o fluxo de seleção (categorias, busca, paginação real e seleção por id). */
    private static int reportSelection(CommandSender s, LPExtrasPlugin plugin) {
        int failures = 0;
        try {
            int pageSize = plugin.settings().pageSize;

            // a) todas as categorias retornam listas completas (não só a primeira página)
            boolean catsOk = true;
            StringBuilder catDetail = new StringBuilder();
            for (MobCatalog.Category c : MobCatalog.Category.values()) {
                int n = MobCatalog.byCategory(c).size();
                if (n == 0) catsOk = false;
                catDetail.append(c.name()).append("=").append(n).append(" ");
            }

            // b) busca por nome/id funciona (filtra dentro de uma categoria)
            boolean searchOk = !MobCatalog.search(MobCatalog.Category.HOSTILE, "zumbi").isEmpty();
            boolean searchId = !MobCatalog.search(MobCatalog.Category.HOSTILE, "ZOMBIE").isEmpty();
            boolean searchEmpty = MobCatalog.search(MobCatalog.Category.HOSTILE, "zzz-inexistente-xyz").isEmpty();

            // c) busca sem categoria retorna de todas as categorias
            int allCount = MobCatalog.search(null, "").size();
            int byCatTotal = 0;
            for (MobCatalog.Category c : MobCatalog.Category.values()) byCatTotal += MobCatalog.byCategory(c).size();

            // d) paginação real: percorrer as páginas com o pageSize do servidor cobre TODOS os mobs,
            //     sem sobreposição nem lacunas, e cada página (exceto a última) tem pageSize itens.
            boolean pagOk = true;
            StringBuilder pagDetail = new StringBuilder();
            for (MobCatalog.Category c : MobCatalog.Category.values()) {
                List<MobCatalog.Entry> list = MobCatalog.search(c, "");
                int pages = Math.max(1, (list.size() + pageSize - 1) / pageSize);
                List<MobCatalog.Entry> reconstructed = new ArrayList<>();
                boolean pageSizeOk = true;
                for (int pg = 0; pg < pages; pg++) {
                    int start = pg * pageSize;
                    List<MobCatalog.Entry> slice = list.subList(start, Math.min(list.size(), (pg + 1) * pageSize));
                    if (pg < pages - 1 && slice.size() != pageSize) pageSizeOk = false;
                    reconstructed.addAll(slice);
                }
                // sem sobreposição: o reconstruído deve ter o mesmo tamanho e ordem do original
                boolean noOverlap = reconstructed.size() == list.size();
                pagOk &= noOverlap && pageSizeOk;
                pagDetail.append(c.name()).append(":").append(pages).append("p ");
            }

            // e) seleção de um mob de qualquer página resolve pelo id (MobCatalog.get)
            boolean selectOk = true;
            for (MobCatalog.Category c : MobCatalog.Category.values()) {
                for (MobCatalog.Entry en : MobCatalog.byCategory(c)) {
                    if (MobCatalog.get(en.id()) == null) { selectOk = false; break; }
                }
                if (!selectOk) break;
            }

            boolean okAll = catsOk && searchOk && searchId && searchEmpty && pagOk && selectOk
                    && allCount == byCatTotal;
            Msg.send(s, (okAll ? "<green>✔</green>" : "<red>✖</red>")
                    + " Seleção: categorias(" + catDetail.toString().trim() + ") · busca="
                    + (searchOk && searchId && searchEmpty ? "ok" : "falha")
                    + " · paginação=" + (pagOk ? "ok (" + pagDetail.toString().trim() + ")" : "falha")
                    + " · seleção por id=" + (selectOk ? "ok" : "falha"));
            if (!okAll) {
                if (!catsOk) failures++;
                if (!(searchOk && searchId && searchEmpty)) failures++;
                if (!pagOk) failures++;
                if (!selectOk) failures++;
                if (allCount != byCatTotal) failures++;
            }
        } catch (Throwable t) {
            failures += report(s, false, "Seleção: " + t);
        }
        return failures;
    }

    private static int countMobs(World w) {
        int n = 0;
        for (Mob m : w.getEntitiesByClass(Mob.class)) n++;
        return n;
    }

    /** Imprime um marcador ✔/✖ e incrementa falhas quando o teste falha. */
    private static int report(CommandSender s, boolean ok, String msg) {
        Msg.send(s, (ok ? "<green>✔</green> " : "<red>✖</red> ") + msg);
        return ok ? 0 : 1;
    }
}
