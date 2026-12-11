package org.bakery.favorite.cli;

import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;
import org.bakery.favorite.core.repository.TechCardRepository;
import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;
import org.bakery.favorite.inmemory.InMemoryIngredientRepository;
import org.bakery.favorite.inmemory.InMemoryProductRepository;
import org.bakery.favorite.inmemory.InMemoryTechCardRepository;
import org.bakery.favorite.postgres.ConnectionFactory;
import org.bakery.favorite.postgres.DatabaseConfig;
import org.bakery.favorite.postgres.MigrationRunner;
import org.bakery.favorite.postgres.PostgresIngredientRepository;
import org.bakery.favorite.postgres.PostgresProductRepository;
import org.bakery.favorite.postgres.PostgresTechCardRepository;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Точка входа: собрать хранилище, сервисы и консольное меню.
 *
 * <p>По умолчанию работает с PostgreSQL: при старте применяются миграции.
 * Флаг {@code --memory} включает хранилище в памяти — чтобы показать работу
 * без базы. Остальной код от выбора не зависит: он видит только порты.
 */
public class Main {

    private static final String MEMORY_FLAG = "--memory";

    public static void main(String[] args) {
        Storage storage;
        if (List.of(args).contains(MEMORY_FLAG)) {
            storage = inMemoryStorage();
            System.out.println("Хранилище: память (данные исчезнут после выхода)");
        } else {
            Optional<Storage> postgres = postgresStorage();
            if (postgres.isEmpty()) {
                System.exit(1);
                return;
            }
            storage = postgres.get();
            System.out.println("Хранилище: PostgreSQL");
        }

        InventoryService inventory = new InventoryService(
                storage.ingredients(), storage.products());
        BakeService bakery = new BakeService(
                storage.ingredients(), storage.products(), storage.techCards());

        Console console = new Console(new Scanner(System.in));
        ConsoleMenu menu = new ConsoleMenu(console, storage.ingredients(),
                storage.products(), storage.techCards(), inventory, bakery);
        menu.run();
    }

    private static Storage inMemoryStorage() {
        return new Storage(
                new InMemoryIngredientRepository(),
                new InMemoryProductRepository(),
                new InMemoryTechCardRepository());
    }

    private static Optional<Storage> postgresStorage() {
        try {
            DatabaseConfig config = DatabaseConfig.load();
            ConnectionFactory connectionFactory = ConnectionFactory.forApp(config);

            List<String> applied = new MigrationRunner(connectionFactory).migrate();
            if (!applied.isEmpty()) {
                System.out.println("Применены миграции: " + String.join(", ", applied));
            }

            return Optional.of(new Storage(
                    new PostgresIngredientRepository(connectionFactory),
                    new PostgresProductRepository(connectionFactory),
                    new PostgresTechCardRepository(connectionFactory)));
        } catch (RuntimeException e) {
            System.out.println("Не удалось открыть базу: " + e.getMessage());
            System.out.println("Проверьте, что контейнер запущен (docker ps), "
                    + "и параметры подключения в db.properties.");
            System.out.println("Чтобы поработать без базы, запустите с флагом " + MEMORY_FLAG);
            return Optional.empty();
        }
    }

    /** Три порта хранения, собранные одной реализацией. */
    private record Storage(IngredientRepository ingredients,
                           ProductRepository products,
                           TechCardRepository techCards) {
    }
}
