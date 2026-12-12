package org.bakery.favorite.cli;

import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.TechCardItem;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;
import org.bakery.favorite.core.repository.TechCardRepository;
import org.bakery.favorite.core.service.BakeResult;
import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Консольное меню: разбирает номер команды и вызывает сервисы.
 *
 * <p>Команды ничего не знают про ввод-вывод напрямую — только через {@link Console}.
 * Каждая команда выполняется в своём {@code try/catch}: ошибка одной команды
 * печатается и не завершает работу меню.
 */
public class ConsoleMenu {

    private final Console console;
    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final TechCardRepository techCardRepository;
    private final InventoryService inventoryService;
    private final BakeService bakeService;

    public ConsoleMenu(Console console,
                       IngredientRepository ingredientRepository,
                       ProductRepository productRepository,
                       TechCardRepository techCardRepository,
                       InventoryService inventoryService,
                       BakeService bakeService) {
        this.console = Objects.requireNonNull(console, "console");
        this.ingredientRepository = Objects.requireNonNull(ingredientRepository, "ingredientRepository");
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
        this.techCardRepository = Objects.requireNonNull(techCardRepository, "techCardRepository");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService");
        this.bakeService = Objects.requireNonNull(bakeService, "bakeService");
    }

    /** Основной цикл: меню — команда — результат — снова меню. */
    public void run() {
        while (true) {
            printMenu();
            String command;
            try {
                command = console.ask("Выбор: ");
            } catch (NoSuchElementException e) {
                console.printEmptyLine();
                console.print("Ввод завершён");
                return;
            }

            if (command.equals("0")) {
                console.print("До встречи");
                return;
            }

            try {
                switch (command) {
                    case "1" -> showIngredients();
                    case "2" -> addIngredient();
                    case "3" -> receiveIngredient();
                    case "4" -> writeOffIngredient();
                    case "5" -> showProducts();
                    case "6" -> addProduct();
                    case "7" -> showTechCards();
                    case "8" -> createTechCard();
                    case "9" -> bake();
                    case "10" -> deleteIngredient();
                    case "11" -> deleteProduct();
                    case "12" -> deleteTechCard();
                    case "13" -> writeOffProduct();
                    default -> console.print("Нет такой команды");
                }
            } catch (RuntimeException e) {
                console.print("Ошибка: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        console.printEmptyLine();
        console.print("=== Учёт пекарни, этап 1 ===");
        console.print("1. Список сырья");
        console.print("2. Добавить сырьё");
        console.print("3. Принять сырьё на склад");
        console.print("4. Списать сырьё");
        console.print("5. Список изделий");
        console.print("6. Добавить изделие");
        console.print("7. Список техкарт");
        console.print("8. Создать техкарту");
        console.print("9. Испечь партию");
        console.print("10. Удалить сырьё");
        console.print("11. Удалить изделие");
        console.print("12. Удалить техкарту");
        console.print("13. Списать изделие (брак)");
        console.print("0. Выход");
    }

    private void showIngredients() {
        List<Ingredient> ingredients = sortedById(ingredientRepository.findAll());
        if (ingredients.isEmpty()) {
            console.print("Склад пуст");
            return;
        }
        console.table(List.of("ID", "Название", "Остаток"),
                ingredients.stream()
                        .map(item -> List.of(
                                String.valueOf(item.getId()),
                                item.getName(),
                                Quantity.format(item.getUnitType(), item.getStock())))
                        .toList());
    }

    private void addIngredient() {
        String name = console.ask("Название: ");
        if (name.isEmpty()) {
            console.print("Название не может быть пустым");
            return;
        }
        UnitType type = askUnitType();
        Ingredient saved = ingredientRepository.save(new Ingredient(name, type));
        console.print("Добавлено: " + saved.getName() + ", id=" + saved.getId());
    }

    private void receiveIngredient() {
        long id = console.askLong("Номер сырья: ");
        Ingredient ingredient = requireIngredient(id);
        long amount = console.askQuantity(ingredient.getUnitType(),
                "Количество " + ingredient.getName());

        Ingredient saved = inventoryService.receiveIngredient(id, amount);
        console.print(saved.getName() + ": " + Quantity.format(saved.getUnitType(), saved.getStock()));
    }

    private void writeOffIngredient() {
        long id = console.askLong("Номер сырья: ");
        Ingredient ingredient = requireIngredient(id);
        long amount = console.askQuantity(ingredient.getUnitType(),
                "Количество " + ingredient.getName());

        Ingredient saved = inventoryService.writeOffIngredient(id, amount);
        console.print(saved.getName() + ": " + Quantity.format(saved.getUnitType(), saved.getStock()));
    }

    private void showProducts() {
        List<Product> products = sortedProducts(productRepository.findAll());
        if (products.isEmpty()) {
            console.print("Изделий пока нет");
            return;
        }
        console.table(List.of("ID", "Название", "На складе"),
                products.stream()
                        .map(item -> List.of(
                                String.valueOf(item.getId()),
                                item.getName(),
                                item.getStock() + " шт"))
                        .toList());
    }

    private void addProduct() {
        String name = console.ask("Название изделия: ");
        if (name.isEmpty()) {
            console.print("Название не может быть пустым");
            return;
        }
        Product saved = productRepository.save(new Product(name));
        console.print("Добавлено: " + saved.getName() + ", id=" + saved.getId());
    }

    private void showTechCards() {
        List<TechCard> cards = techCardRepository.findAll().stream()
                .sorted(Comparator.comparingLong(TechCard::getId))
                .toList();
        if (cards.isEmpty()) {
            console.print("Техкарт пока нет");
            return;
        }
        for (TechCard card : cards) {
            console.print("Техкарта №" + card.getId() + " — " + card.getProduct().getName());
            for (TechCardItem item : card.getItems()) {
                Ingredient ingredient = item.getIngredient();
                console.print("  " + ingredient.getName() + " — "
                        + Quantity.format(ingredient.getUnitType(), item.getQuantity()));
            }
            console.printEmptyLine();
        }
    }

    private void createTechCard() {
        long productId = console.askLong("Номер изделия: ");
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Изделие", productId));

        if (techCardRepository.findByProductId(productId).isPresent()) {
            console.print("У изделия «" + product.getName() + "» уже есть техкарта");
            return;
        }

        TechCard card = new TechCard(product);
        while (true) {
            String answer = console.ask("Номер сырья (пусто — закончить): ");
            if (answer.isEmpty()) {
                break;
            }
            long ingredientId;
            try {
                ingredientId = Long.parseLong(answer);
            } catch (NumberFormatException e) {
                console.print("Нужно целое число");
                continue;
            }
            Ingredient ingredient = requireIngredient(ingredientId);
            long amount = console.askQuantity(ingredient.getUnitType(),
                    "Количество " + ingredient.getName());
            card.addItem(ingredient, amount);
        }

        TechCard saved = techCardRepository.save(card);
        console.print("Техкарта №" + saved.getId() + " сохранена: "
                + saved.getItems().size() + " строк");
    }

    private void bake() {
        long productId = console.askLong("Номер изделия: ");
        long count = console.askLong("Сколько штук испечь: ");

        BakeResult result = bakeService.bake(productId, count);
        console.print("Испечено: " + result.product().getName() + " — " + result.count() + " шт");
        console.print("Списано: " + describeUsed(result.used()));
    }

    private static String describeUsed(Map<Ingredient, Long> used) {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<Ingredient, Long> entry : used.entrySet()) {
            if (!text.isEmpty()) {
                text.append("; ");
            }
            Ingredient ingredient = entry.getKey();
            text.append(ingredient.getName())
                    .append(" — ")
                    .append(Quantity.format(ingredient.getUnitType(), entry.getValue()));
        }
        return text.toString();
    }

    private void deleteIngredient() {
        long id = console.askLong("Номер сырья: ");
        Ingredient ingredient = requireIngredient(id);

        for (TechCard card : techCardRepository.findAll()) {
            for (TechCardItem item : card.getItems()) {
                if (item.getIngredient().getId().equals(id)) {
                    console.print("Сырьё «" + ingredient.getName() + "» входит в техкарту «"
                            + card.getProduct().getName() + "»: сначала удалите техкарту");
                    return;
                }
            }
        }

        ingredientRepository.deleteById(id);
        console.print("Удалено: " + ingredient.getName());
    }

    private void deleteProduct() {
        long id = console.askLong("Номер изделия: ");
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Изделие", id));

        // Остаток на складе — это не «изделие», а испечённая продукция.
        // Удалять справочную запись, пока на складе что-то лежит, нельзя:
        // сначала нужно списать брак или распродать остаток.
        if (product.getStock() > 0) {
            console.print("На складе " + product.getStock() + " шт «" + product.getName()
                    + "». Сначала спишите остаток (команда 13), если это брак");
            return;
        }

        boolean hadTechCard = techCardRepository.findByProductId(id).isPresent();

        // Техкарта изделия удаляется вместе с ним: в PostgreSQL это ON DELETE CASCADE,
        // в памяти — явный шаг, иначе осталась бы карточка с несуществующим изделием.
        techCardRepository.findByProductId(id)
                .ifPresent(card -> techCardRepository.deleteById(card.getId()));

        productRepository.deleteById(id);
        console.print("Удалено: " + product.getName()
                + (hadTechCard ? " (техкарта тоже удалена)" : ""));
    }

    /** Списание готовой продукции: брак, порча, списание со склада. */
    private void writeOffProduct() {
        long id = console.askLong("Номер изделия: ");
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Изделие", id));

        long count = console.askLong("Сколько штук списать: ");
        Product saved = inventoryService.writeOffProduct(id, count);
        console.print(saved.getName() + ": " + saved.getStock() + " шт");
    }

    private void deleteTechCard() {
        long id = console.askLong("Номер техкарты: ");
        TechCard card = techCardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Техкарта", id));

        techCardRepository.deleteById(id);
        console.print("Техкарта №" + id + " удалена (" + card.getProduct().getName() + ")");
    }

    private UnitType askUnitType() {
        while (true) {
            String answer = console.ask("Вид величины (1 — масса, 2 — объём, 3 — штуки): ");
            switch (answer) {
                case "1" -> {
                    return UnitType.MASS;
                }
                case "2" -> {
                    return UnitType.VOLUME;
                }
                case "3" -> {
                    return UnitType.PIECE;
                }
                default -> console.print("Введите 1, 2 или 3");
            }
        }
    }

    private Ingredient requireIngredient(long id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Сырьё", id));
    }

    private static List<Ingredient> sortedById(List<Ingredient> ingredients) {
        return ingredients.stream()
                .sorted(Comparator.comparingLong(Ingredient::getId))
                .toList();
    }

    private static List<Product> sortedProducts(List<Product> products) {
        return products.stream()
                .sorted(Comparator.comparingLong(Product::getId))
                .toList();
    }
}
