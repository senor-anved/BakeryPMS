package org.bakery.favorite.core.model;

import org.bakery.favorite.core.exception.InsufficientStockException;

import java.util.Objects;

/**
 * Товарная единица (запись справочника) и её текущий остаток на складе.
 * Остаток хранится целым числом в базовой единице вида величины:
 * миллиграммах, миллилитрах или штуках.
 */
public abstract class StockItem {

    private final Long id;
    private final String name;
    private long stock;

    /** Новая товарная единица, ещё не сохранённая в хранилище: id нет, остаток нулевой. */
    protected StockItem(String name) {
        this(null, name, 0);
    }

    /** Товарная единица, восстановленная из хранилища: id уже назначен. */
    protected StockItem(Long id, String name, long stock) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Id должен быть положительным: " + id);
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название товарной единицы не может быть пустым");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Остаток не может быть отрицательным: " + stock);
        }
        this.id = id;
        this.name = name.strip();
        this.stock = stock;
    }

    /** Принять поступление товарной единицы на склад. */
    public final void receive(long amount) {
        requirePositive(amount);
        stock = Math.addExact(stock, amount);
    }

    /** Проверить, хватает ли остатка, не меняя его. */
    public final boolean hasEnough(long amount) {
        return stock >= amount;
    }

    /** Списать товарную единицу со склада. Если остатка не хватает, ничего не меняется. */
    public final void writeOff(long amount) {
        requirePositive(amount);
        if (!hasEnough(amount)) {
            throw insufficientStock(amount, stock);
        }
        stock -= amount;
    }

    /**
     * Создать исключение о нехватке. Наследники переопределяют метод, чтобы добавить
     * вид величины и напечатать количество в человеческих единицах.
     */
    protected InsufficientStockException insufficientStock(long required, long available) {
        return new InsufficientStockException(name, required, available);
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным: " + amount);
        }
    }

    /** Сущности равны, только если у обеих есть id и он совпадает. */
    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StockItem stItem = (StockItem) o;
        return id != null && Objects.equals(stItem.id, this.id);
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(id);
    }

    protected String formatStock() {
        return String.valueOf(stock);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id=" + id + ", name='" + name + "', stock="
                + formatStock() + "}";
    }

    public Long getId() { return id; }

    public String getName() { return name; }

    public long getStock() { return stock; }
}