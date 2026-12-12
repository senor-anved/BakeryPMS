package org.bakery.favorite.web;

import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;
import org.bakery.favorite.core.repository.TechCardRepository;
import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;
import org.bakery.favorite.postgres.ConnectionFactory;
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

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final TechCardRepository techCardRepository;
    private final InventoryService inventoryService;
    private final BakeService bakeService;

    private Application(IngredientRepository ingredientRepository,
                        ProductRepository productRepository,
                        TechCardRepository techCardRepository,
                        InventoryService inventoryService,
                        BakeService bakeService) {
        this.ingredientRepository = ingredientRepository;
        this.productRepository = productRepository;
        this.techCardRepository = techCardRepository;
        this.inventoryService = inventoryService;
        this.bakeService = bakeService;
    }

    public static Application create() {
        DatabaseConfig config = DatabaseConfig.load();
        ConnectionFactory connectionFactory = ConnectionFactory.forApp(config);
        new MigrationRunner(connectionFactory).migrate();

        IngredientRepository ingredients = new PostgresIngredientRepository(connectionFactory);
        ProductRepository products = new PostgresProductRepository(connectionFactory);
        TechCardRepository techCards = new PostgresTechCardRepository(connectionFactory);

        return new Application(ingredients, products, techCards,
                new InventoryService(ingredients, products),
                new BakeService(ingredients, products, techCards));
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
