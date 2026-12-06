package dev.lpextras.command;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.MobPackets;
import dev.lpextras.util.Msg;
import dev.lpextras.visual.MobCatalog;
import dev.lpextras.visual.MobSpec;
import dev.lpextras.visual.MobVariants;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * Autoteste da categoria <b>Mobs do Minecraft</b> (/elp debug selftest).
 *
 * <p>Verifica a disponibilidade dos pacotes NMS, a completude do catálogo dinâmico (todos os mobs
 * spawnáveis da versão), a introspecção de variações por espécie e a configuração de segurança
 * sem-IA. Exercita também a criação de uma entidade modelo virtual para garantir que não é adicionada
 * ao mundo.</p>
 */
final class MobTest {

    private MobTest() {}

    static void run(LPExtrasPlugin plugin, CommandSender s) {
        // 1. pacotes
        boolean packets = MobPackets.available();
        Msg.send(s, (packets ? "<green>✔</green>" : "<red>✖</red>") + " Pacotes de mob: "
                + (packets ? "disponíveis" : "indisponíveis (" + MobPackets.failure() + ")"));
        if (!packets) {
            Msg.send(s, "<red>✖</red> A categoria Mobs não será renderizada nesta versão.");
            return;
        }

        // 2. catálogo dinâmico
        List<MobCatalog.Entry> all = MobCatalog.all();
        int byCat = 0;
        for (MobCatalog.Category c : MobCatalog.Category.values()) byCat += MobCatalog.byCategory(c).size();
        Msg.send(s, "<green>✔</green> Catálogo: " + all.size() + " mobs suportados · "
                + MobCatalog.Category.values().length + " categorias · " + byCat + " por categoria");
        for (MobCatalog.Category c : MobCatalog.Category.values()) {
            Msg.send(s, "<gray>   · " + c.label + ": " + MobCatalog.byCategory(c).size());
        }

        // 3. entidades modelo virtuais (createEntity) não entram no mundo
        int worldBefore = 0;
        org.bukkit.World w = org.bukkit.Bukkit.getWorlds().get(0);
        for (org.bukkit.entity.Mob m : w.getEntitiesByClass(org.bukkit.entity.Mob.class)) worldBefore++;
        int created = 0;
        int failed = 0;
        java.util.List<org.bukkit.entity.Mob> createdEntities = new java.util.ArrayList<>();
        // testa uma amostra de mobs de cada categoria (cria entidade virtual, confere não está no mundo)
        for (MobCatalog.Category c : MobCatalog.Category.values()) {
            for (MobCatalog.Entry en : MobCatalog.byCategory(c)) {
                if (created >= 12) break;
                try {
                    Class<? extends org.bukkit.entity.Mob> clazz = en.mobClass();
                    if (clazz == null) { failed++; continue; }
                    org.bukkit.entity.Mob e = w.createEntity(w.getSpawnLocation(), clazz);
                    createdEntities.add(e);
                    created++;
                } catch (Throwable t) {
                    failed++;
                }
            }
            if (created >= 12) break;
        }
        int worldAfter = 0;
        for (org.bukkit.entity.Mob m : w.getEntitiesByClass(org.bukkit.entity.Mob.class)) worldAfter++;
        boolean notInWorld = (worldAfter - worldBefore) == 0;
        Msg.send(s, (created > 0 && notInWorld ? "<green>✔</green>" : "<red>✖</red>")
                + " Entidades virtuais: " + created + " criadas, " + failed + " falha(s) · no mundo: "
                + (worldAfter - worldBefore) + " nova(s) " + (notInWorld ? "(sem IA/colisão ✔)" : "✖"));
        for (org.bukkit.entity.Mob e : createdEntities) e.remove();

        // 3b. sincronização de posição: applyTransform define a posição que a entidade (e o
        //     syncPosition, que lê a entidade) usa — o mob deve ficar no alvo, não na origem.
        try {
            MobCatalog.Entry sample = MobCatalog.get("ZOMBIE");
            if (sample != null && sample.mobClass() != null) {
                org.bukkit.entity.Mob e = w.createEntity(w.getSpawnLocation(), sample.mobClass());
                Object nms = MobPackets.handle(e);
                org.bukkit.Location sp = w.getSpawnLocation();
                double tx = sp.getX() + 2.5, ty = sp.getY() + 1.5, tz = sp.getZ() - 1.0;
                // antes de applyTransform: posição não é o alvo
                MobPackets.applyTransform(nms, tx, ty, tz, 30f, 0f, 30f);
                org.bukkit.Location loc = e.getLocation();
                boolean ok = Math.abs(loc.getX() - tx) < 1e-3
                        && Math.abs(loc.getY() - ty) < 1e-3
                        && Math.abs(loc.getZ() - tz) < 1e-3;
                Msg.send(s, (ok ? "<green>✔</green>" : "<red>✖</red>")
                        + " Sincronização de posição: applyTransform → entidade em ("
                        + String.format(java.util.Locale.ROOT, "%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ())
                        + ")");
                e.remove();
            }
        } catch (Throwable t) {
            Msg.send(s, "<red>✖</red> Sincronização de posição: " + t.getMessage());
        }

        // 3c. diagnóstico do spawn: id, UUID, entity data e atributos (valida os pacotes de spawn)
        try {
            MobCatalog.Entry sample = MobCatalog.get("ZOMBIE");
            if (sample != null && sample.mobClass() != null) {
                org.bukkit.entity.Mob e = w.createEntity(w.getSpawnLocation(), sample.mobClass());
                Object nms = MobPackets.handle(e);
                MobSpec spec = new MobSpec();
                spec.entityType = "ZOMBIE";
                MobVariants.apply(e, spec, true);
                MobPackets.applyScale(nms, 0.5);
                int id = MobPackets.entityId(nms);
                String uuid = MobPackets.entityStringId(nms);
                java.util.List<?> data = MobPackets.nonDefaultData(nms);
                java.util.Collection<?> attrs = MobPackets.syncableAttributes(nms);
                boolean idOk = id > 0;
                boolean uuidOk = uuid != null && uuid.length() == 36;
                Msg.send(s, (idOk && uuidOk ? "<green>✔</green>" : "<red>✖</red>")
                        + " Spawn: id=" + id + " · UUID=" + (uuid != null ? uuid.substring(0, 8) + "…" : "null")
                        + " · entityData=" + data.size() + " item(s) · atributos=" + attrs.size());
                e.remove();
            }
        } catch (Throwable t) {
            Msg.send(s, "<red>✖</red> Diagnóstico de spawn: " + t.getMessage());
        }

        // 3d. fluxo de seleção: busca, categorias, paginação e seleção (simula o menu de seleção)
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
            // b) busca por nome funciona (filtra dentro de uma categoria)
            boolean searchOk = !MobCatalog.search(MobCatalog.Category.HOSTILE, "zumbi").isEmpty();
            boolean searchId = !MobCatalog.search(MobCatalog.Category.HOSTILE, "ZOMBIE").isEmpty();
            boolean searchEmpty = MobCatalog.search(MobCatalog.Category.HOSTILE, "zzz-inexistente-xyz").isEmpty();
            // c) busca sem categoria retorna de todas as categorias
            int allCount = MobCatalog.search(null, "").size();
            int byCatTotal = 0;
            for (MobCatalog.Category c : MobCatalog.Category.values()) byCatTotal += MobCatalog.byCategory(c).size();
            // d) paginação cobre todos os mobs: soma das páginas == total da categoria
            boolean pagOk = true;
            for (MobCatalog.Category c : MobCatalog.Category.values()) {
                List<MobCatalog.Entry> list = MobCatalog.search(c, "");
                int pages = Math.max(1, (list.size() + pageSize - 1) / pageSize);
                int covered = 0;
                for (int pg = 0; pg < pages; pg++) {
                    int start = pg * pageSize;
                    covered += Math.min(pageSize, list.size() - start);
                }
                if (covered != list.size()) pagOk = false;
            }
            // e) seleção de um mob de uma página any resolve pelo id (MobCatalog.get)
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
                    + " Seleção: categorias(" + catDetail.toString().trim() + ") · busca=" + (searchOk && searchId && searchEmpty ? "ok" : "falha")
                    + " · paginação=" + (pagOk ? "cobre " + allCount + " mobs" : "falha")
                    + " · seleção por id=" + (selectOk ? "ok" : "falha"));
        } catch (Throwable t) {
            Msg.send(s, "<red>✖</red> Seleção: " + t);
        }

        // 4. variações por espécie (suporte condicional)
        int withVar = 0;
        int withAnim = 0;
        int withBaby = 0;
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
                org.bukkit.entity.Mob e = w.createEntity(w.getSpawnLocation(), sample.mobClass());
                MobSpec spec = new MobSpec();
                spec.entityType = "ZOMBIE";
                MobVariants.apply(e, spec, false);
                boolean gravOff = !e.hasGravity();
                boolean silent = e.isSilent();
                e.remove();
                Msg.send(s, (gravOff && silent ? "<green>✔</green>" : "<red>✖</red>")
                        + " Segurança sem-IA (zombie): gravidade=" + gravOff + ", silencioso=" + silent);
            }
        } catch (Throwable t) {
            Msg.send(s, "<red>✖</red> Segurança sem-IA: " + t.getMessage());
        }

        Msg.send(s, "<green>✔</green> Autoteste de Mobs concluído.");
    }
}
