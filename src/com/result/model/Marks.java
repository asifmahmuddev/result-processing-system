package com.result.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class Marks {

    public static final Marks NONE = new Marks(Collections.emptyMap());

    private final Map<MarkItem, BigDecimal> marksByItem;

    private Marks(Map<MarkItem, BigDecimal> marksByItem) {
        this.marksByItem = Collections.unmodifiableMap(new HashMap<>(marksByItem));
    }

    public Optional<BigDecimal> getMark(MarkItem item) {
        return Optional.ofNullable(marksByItem.get(item));
    }

    /**
     * Returns a copy with one mark set, or cleared when the mark is null.
     */
    public Marks withMark(MarkItem item, BigDecimal mark) {
        Map<MarkItem, BigDecimal> copy = new HashMap<>(marksByItem);
        if (mark == null) {
            copy.remove(item);
        } else {
            copy.put(item, mark);
        }

        return new Marks(copy);
    }

    public Set<MarkItem> getMarkedItems() {
        return marksByItem.keySet();
    }
}
