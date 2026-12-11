package org.bakery.favorite.core.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Техкарта (рецептура) изделия: какое сырьё и сколько уходит на одно изделие.
 * Связь с изделием 1:1. Одно сырьё встречается в техкарте не больше одного раза.
 */
public final class TechCard {

    private final Long id;
    private final Product product;
    private final Map<Ingredient, TechCardItem> items = new LinkedHashMap<>();

    /** Новая техкарта, ещё не сохранённая в хранилище: id нет, состав пустой. */
    public TechCard(Product product) {
        this(null, product);
    }

    /** Техкарта, восстановленная из хранилища. Строки добавляются через addItem. */
    public TechCard(Long id, Product product) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Id должен быть положительным: " + id);
        }
        if (product == null) {
            throw new IllegalArgumentException("Изделие не указано");
        }
        this.id = id;
        this.product = product;
    }

    /** Добавить строку состава. Сырьё должно быть сохранено и не должно повторяться. */
    public void addItem(Ingredient ingredient, long quantity) {
        if (ingredient == null) {
            throw new IllegalArgumentException("Сырьё не указано");
        }
        if (ingredient.getId() == null) {
            throw new IllegalArgumentException(
                    "Сырьё «" + ingredient.getName() + "» ещё не сохранено");
        }
        if (items.containsKey(ingredient)) {
            throw new IllegalArgumentException(
                    "Сырьё «" + ingredient.getName() + "» уже есть в техкарте");
        }
        items.put(ingredient, new TechCardItem(ingredient, quantity));
    }

    /**
     * Потребность в сырье на партию: для каждого сырья — расход на одно изделие × количество.
     * Порядок совпадает с порядком строк техкарты.
     */
    public Map<Ingredient, Long> calculateRequirement(long productCount) {
        if (productCount <= 0) {
            throw new IllegalArgumentException(
                    "Количество изделий должно быть положительным: " + productCount);
        }
        Map<Ingredient, Long> requirement = new LinkedHashMap<>();
        for (TechCardItem item : items.values()) {
            requirement.put(item.getIngredient(), Math.multiplyExact(item.getQuantity(), productCount));
        }
        return Collections.unmodifiableMap(requirement);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Неизменяемая копия строк состава в порядке добавления. */
    public List<TechCardItem> getItems() {
        return List.copyOf(items.values());
    }

    /** Техкарты равны, только если у обеих есть id и он совпадает. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TechCard that)) return false;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "TechCard{id=" + id + ", product='" + product.getName() + "', items="
                + items.values() + "}";
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }
}