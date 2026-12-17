package org.bakery.favorite.core.service;

import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.exception.TechCardNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;
import org.bakery.favorite.core.repository.TechCardRepository;

import java.util.Map;
import java.util.Objects;

/**
 * Выпечка партии изделий: списание сырья по техкарте и приход готовой продукции.
 *
 * <p>Партия выполняется по принципу «всё или ничего»: сначала проверяются
 * остатки всех ингредиентов, и только если хватает всего — начинается списание.
 * Если проверять и списывать в одном цикле, при нехватке на середине списка
 * часть сырья окажется уже списанной, а продукции не будет.
 *
 * <p>Остатки проверяются по свежим снимкам из репозитория, а не по объектам
 * внутри техкарты: те были прочитаны раньше и могут быть устаревшими.
 */
public class BakeService {

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final TechCardRepository techCardRepository;

    public BakeService(IngredientRepository ingredientRepository,
                       ProductRepository productRepository,
                       TechCardRepository techCardRepository) {
        this.ingredientRepository = Objects.requireNonNull(ingredientRepository, "ingredientRepository");
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
        this.techCardRepository = Objects.requireNonNull(techCardRepository, "techCardRepository");
    }

    /**
     * Испечь {@code count} изделий.
     *
     * @throws IllegalArgumentException     если количество не положительное
     * @throws EntityNotFoundException      если изделия нет в справочнике
     * @throws TechCardNotFoundException    если у изделия нет техкарты
     * @throws InsufficientStockException   если сырья не хватает; при этом ничего не списывается
     */
    public BakeResult bake(long productId, long count) {
        if (count <= 0) {
            throw new IllegalArgumentException(
                    "Количество изделий должно быть положительным: " + count);
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Изделие", productId));

        TechCard techCard = techCardRepository.findByProductId(productId)
                .orElseThrow(() -> new TechCardNotFoundException(product.getName()));

        if (techCard.isEmpty()) {
            throw new IllegalStateException("Техкарта изделия «" + product.getName() + "» пуста");
        }

        Map<Ingredient, Long> requirement = techCard.calculateRequirement(count);

        // Шаг 1. Проверка: перечитываем каждое сырьё по id, чтобы видеть актуальный остаток.
        // Нужна, чтобы при нехватке не списать ничего: списание и проверка в одном
        // цикле оставили бы склад с половиной списанного сырья.
        for (Map.Entry<Ingredient, Long> entry : requirement.entrySet()) {
            Ingredient stored = entry.getKey();
            long need = entry.getValue();

            Ingredient actual = ingredientRepository.findById(stored.getId())
                    .orElseThrow(() -> new EntityNotFoundException("Сырьё", stored.getId()));
            if (!actual.hasEnough(need)) {
                throw new InsufficientStockException(actual.getName(), need, actual.getStock(),
                        actual.getUnitType());
            }
        }

        // Шаг 2. Изменения: только после того, как проверены все позиции.
        // Списание атомарное: база сама перепроверит остаток в момент изменения.
        for (Map.Entry<Ingredient, Long> entry : requirement.entrySet()) {
            ingredientRepository.writeOff(entry.getKey().getId(), entry.getValue());
        }

        product.receive(count);
        Product savedProduct = productRepository.save(product);

        return new BakeResult(savedProduct, count, requirement);
    }
}
