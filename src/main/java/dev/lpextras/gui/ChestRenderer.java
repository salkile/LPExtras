package dev.lpextras.gui;

import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Renderiza um {@link Panel} como menu de baú. Campos de texto são preenchidos pelo chat,
 * booleanos alternam com clique, números com clique esquerdo/direito (shift = x10) e opções em ciclo.
 */
final class ChestRenderer implements Listener {

    private final ChatPrompt prompt;

    ChestRenderer(ChatPrompt prompt) {
        this.prompt = prompt;
    }

    static final class Menu implements InventoryHolder {
        final Panel panel;
        final PanelValues values;
        final Consumer<Runnable> onAction;
        final Map<Integer, Consumer<ClickType>> clicks = new HashMap<>();
        int page;
        Inventory inventory;

        Menu(Panel panel, PanelValues values, Consumer<Runnable> onAction) {
            this.panel = panel;
            this.values = values;
            this.onAction = onAction;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    void open(Player p, Panel panel, Consumer<Runnable> onAction) {
        open(p, new Menu(panel, PanelValues.defaults(panel), onAction));
    }

    private void open(Player p, Menu m) {
        int contentCount = m.panel.inputs.size() + m.panel.buttons.size();
        int perPage = 45;
        int pages = Math.max(1, (contentCount + perPage - 1) / perPage);
        if (m.page >= pages) m.page = pages - 1;
        int onPage = Math.min(perPage, contentCount - m.page * perPage);
        int contentRows = Math.max(1, (onPage + 8) / 9);
        int size = (contentRows + 1) * 9;

        Component title = m.panel.title;
        if (pages > 1) title = title.append(Text.mm(" <dark_gray>(" + (m.page + 1) + "/" + pages + ")"));
        m.inventory = Bukkit.createInventory(m, size, title);
        m.clicks.clear();

        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, Component.text(" "), null);
        for (int i = size - 9; i < size; i++) m.inventory.setItem(i, filler);

        int start = m.page * perPage;
        for (int i = 0; i < onPage; i++) {
            int idx = start + i;
            int slot = i;
            if (idx < m.panel.inputs.size()) {
                Panel.Input in = m.panel.inputs.get(idx);
                m.inventory.setItem(slot, inputItem(in, m.values));
                m.clicks.put(slot, click -> handleInput(p, m, in, click));
            } else {
                Panel.Button b = m.panel.buttons.get(idx - m.panel.inputs.size());
                m.inventory.setItem(slot, item(b.icon() == null ? Material.PAPER : b.icon(), b.label(), b.tooltip() == null ? null : List.of(b.tooltip())));
                m.clicks.put(slot, click -> runAction(p, m, b));
            }
        }

        int bottom = size - 9;
        if (!m.panel.body.isEmpty()) {
            m.inventory.setItem(bottom + 4, item(m.panel.bodyIcon, Text.mm("<gold>Informações"), m.panel.body));
        }
        if (m.panel.exit != null) {
            Panel.Button ex = m.panel.exit;
            m.inventory.setItem(bottom, item(ex.icon() == null ? Material.ARROW : ex.icon(), ex.label(), ex.tooltip() == null ? null : List.of(ex.tooltip())));
            m.clicks.put(bottom, click -> runAction(p, m, ex));
        } else {
            m.inventory.setItem(bottom, item(Material.BARRIER, Text.mm("<red>Fechar"), null));
            m.clicks.put(bottom, click -> p.closeInventory());
        }
        if (m.page > 0) {
            m.inventory.setItem(bottom + 3, item(Material.SPECTRAL_ARROW, Text.mm("<yellow>Página anterior"), null));
            m.clicks.put(bottom + 3, click -> {
                m.page--;
                open(p, m);
            });
        }
        if (m.page < pages - 1) {
            m.inventory.setItem(bottom + 5, item(Material.SPECTRAL_ARROW, Text.mm("<yellow>Próxima página"), null));
            m.clicks.put(bottom + 5, click -> {
                m.page++;
                open(p, m);
            });
        }
        p.openInventory(m.inventory);
    }

    private void runAction(Player p, Menu m, Panel.Button b) {
        if (b.action() == null) return;
        p.closeInventory();
        m.onAction.accept(() -> b.action().run(p, m.values));
    }

    private void handleInput(Player p, Menu m, Panel.Input in, ClickType click) {
        switch (in) {
            case Panel.TextInput t -> prompt.ask(p,
                    "<yellow>" + Text.esc(Text.plain(t.label())) + "</yellow> <gray>(atual: <white>" + Text.esc(m.values.text(t.key())) + "</white>)",
                    value -> {
                        m.values.put(t.key(), value.length() > t.maxLength() ? value.substring(0, t.maxLength()) : value);
                        open(p, m);
                    },
                    () -> open(p, m));
            case Panel.BoolInput b -> {
                m.values.put(b.key(), !m.values.bool(b.key()));
                open(p, m);
            }
            case Panel.NumberInput n -> {
                double step = n.step() > 0 ? n.step() : (n.max() - n.min()) / 20.0;
                if (click.isShiftClick()) step *= 10;
                double v = m.values.number(n.key()) + (click.isRightClick() ? -step : step);
                v = Math.max(n.min(), Math.min(n.max(), v));
                v = Math.round(v * 1000.0) / 1000.0;
                m.values.put(n.key(), (float) v);
                open(p, m);
            }
            case Panel.OptionInput o -> {
                int i = 0;
                for (int k = 0; k < o.options().size(); k++) if (o.options().get(k).id().equals(m.values.option(o.key()))) i = k;
                int n = o.options().size();
                i = click.isRightClick() ? (i - 1 + n) % n : (i + 1) % n;
                m.values.put(o.key(), o.options().get(i).id());
                open(p, m);
            }
        }
        Msg.click(p);
    }

    private ItemStack inputItem(Panel.Input in, PanelValues v) {
        return switch (in) {
            case Panel.TextInput t -> item(Material.NAME_TAG, t.label(), List.of(
                    Text.mm("<gray>Valor: <white>" + Text.esc(Text.truncate(v.text(t.key()), 60))),
                    Text.mm("<yellow>Clique para editar pelo chat")));
            case Panel.BoolInput b -> item(v.bool(b.key()) ? Material.LIME_DYE : Material.GRAY_DYE, b.label(), List.of(
                    Text.mm("<gray>Valor: " + Text.yesNo(v.bool(b.key()))),
                    Text.mm("<yellow>Clique para alternar")));
            case Panel.NumberInput n -> item(Material.REPEATER, n.label(), List.of(
                    Text.mm("<gray>Valor: <white>" + fmt(v.number(n.key())) + " <dark_gray>(" + fmt(n.min()) + " a " + fmt(n.max()) + ")"),
                    Text.mm("<yellow>Esquerdo +  •  Direito −  •  Shift ×10")));
            case Panel.OptionInput o -> {
                List<Component> lore = new ArrayList<>();
                String cur = v.option(o.key());
                for (Panel.Option op : o.options()) {
                    boolean sel = op.id().equals(cur);
                    lore.add(Text.mm(sel ? "<green>▶ </green>" : "<dark_gray>  </dark_gray>").append(op.display()));
                    if (lore.size() > 14) {
                        lore.add(Text.mm("<dark_gray>…"));
                        break;
                    }
                }
                lore.add(Text.mm("<yellow>Esquerdo próxima • Direito anterior"));
                yield item(Material.HOPPER, o.label(), lore);
            }
        };
    }

    private static String fmt(double d) {
        if (Math.abs(d - Math.rint(d)) < 1e-6) return String.valueOf((long) Math.rint(d));
        return String.format(Locale.ROOT, "%.2f", d);
    }

    static ItemStack item(Material mat, Component name, List<Component> lore) {
        ItemStack it = new ItemStack(mat.isItem() && mat != Material.AIR ? mat : Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE)
                    .colorIfAbsent(NamedTextColor.WHITE));
            if (lore != null) {
                List<Component> l = new ArrayList<>();
                for (Component c : lore) l.add(c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE).colorIfAbsent(NamedTextColor.GRAY));
                meta.lore(l);
            }
            meta.addItemFlags(ItemFlag.values());
            it.setItemMeta(meta);
        }
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getInventory()) return;
        Consumer<ClickType> c = m.clicks.get(e.getRawSlot());
        if (c != null && e.getWhoClicked() instanceof Player p) {
            Msg.click(p);
            c.accept(e.getClick());
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }
}
