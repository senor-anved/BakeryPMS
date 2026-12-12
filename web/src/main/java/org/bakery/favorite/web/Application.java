package org.bakery.favorite.web;

import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;
import org.bakery.favorite.core.repository.TechCardRepository;
import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;
import org.bakery.favorite.postgres.ConnectionPool;
import org.bakery.favorite.postgres.DatabaseConfig;
import org.bakery.favorite.postgres.MigrationRunner;
import org.bakery.favorite.postgres.PostgresIngredientRepository;
import org.bakery.favorite.postgres.PostgresProductRepository;
import org.bakery.favorite.postgres.PostgresTechCardRepository;

/**
 * Собранное приложение: репозитории и сервисы, созданные один раз на всё
 * веб-приложение.
 *
 * <p>Создавать их в каждом сервлете нельзя: Tomcat обрабатывает запросы
 * в нескольких потоках, и на каждый запрос открывалось бы новое соединение
 * и заново применялись бы миграции.
 */
public final class Application {

    /** Ключ, под которым приложение лежит в {@code ServletContext}. */
    public static final String ATTRIBUTE = "app";

    /** Ключ с текстом ошибки, если базу открыть не удалось. */
    public static final String STARTUP_ERROR = "startupError";

    private static final int POOL_SIZE = 10;
    private static final long BORROW_TIMEOUT_MILLIS = 5_000;

    private final ConnectionPool pool;
    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final TechCardRepository techCardRepository;
    private final InventoryService inventoryService;
    private final BakeService bakeService;

    private Application(ConnectionPool pool,
                        IngredientRepository ingredientRepository,
                        ProductRepository productRepository,
                        TechCardRepository techCardRepository,
                        InventoryService inventoryService,
                        BakeService bakeService) {
        this.pool = pool;
        this.ingredientRepository = ingredientRepository;
        this.productRepository = productRepository;
        this.techCardRepository = techCardRepository;
        this.inventoryService = inventoryService;
        this.bakeService = bakeService;
    }

    public static Application create() {
        DatabaseConfig config = DatabaseConfig.load();
        ConnectionPool pool = new ConnectionPool(config, POOL_SIZE, BORROW_TIMEOUT_MILLIS);
        new MigrationRunner(pool).migrate();

        IngredientRepository ingredients = new PostgresIngredientRepository(pool);
        ProductRepository products = new PostgresProductRepository(pool);
        TechCardRepository techCards = new PostgresTechCardRepository(pool);

        return new Application(pool, ingredients, products, techCards,
                new InventoryService(ingredients, products),
                new BakeService(ingredients, products, techCards));
    }

    /** Закрывает пул при остановке контекста. */
    public void close() {
        pool.close();
    }

    public IngredientRepository ingredientRepository() {
        return ingredientRepository;
    }

    public ProductRepository productRepository() {
        return productRepository;
    }

    public TechCardRepository techCardRepository() {
        return techCardRepository;
    }

    public InventoryService inventoryService() {
        return inventoryService;
    }

    public BakeService bakeService() {
        return bakeService;
    }
}
