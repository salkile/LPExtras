package dev.lpextras.gui;

import java.util.HashMap;
import java.util.Map;

/** Valores preenchidos pelo jogador nos campos de um painel. */
public final class PanelValues {

    private final Map<String, Object> values = new HashMap<>();

    public static PanelValues defaults(Panel panel) {
        PanelValues v = new PanelValues();
        for (Panel.Input in : panel.inputs) {
            switch (in) {
                case Panel.TextInput t -> v.put(t.key(), t.initial());
                case Panel.BoolInput b -> v.put(b.key(), b.initial());
                case Panel.NumberInput n -> v.put(n.key(), n.initial());
                case Panel.OptionInput o -> v.put(o.key(), o.initial());
            }
        }
        return v;
    }

    public void put(String key, Object value) {
        values.put(key, value);
    }

    public Object raw(String key) {
        return values.get(key);
    }

    public String text(String key) {
        Object o = values.get(key);
        return o == null ? "" : String.valueOf(o).trim();
    }

    public boolean bool(String key) {
        Object o = values.get(key);
        return o instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(o));
    }

    public double number(String key) {
        Object o = values.get(key);
        if (o instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(o).replace(',', '.'));
        } catch (Exception e) {
            return 0;
        }
    }

    public int integer(String key) {
        return (int) Math.round(number(key));
    }

    public String option(String key) {
        return text(key);
    }
}
