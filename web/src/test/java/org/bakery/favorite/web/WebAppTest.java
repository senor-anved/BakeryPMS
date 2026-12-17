package org.bakery.favorite.web;

import org.apache.catalina.startup.Tomcat;
import org.bakery.favorite.postgres.ConnectionFactory;
import org.bakery.favorite.postgres.DatabaseConfig;
import org.bakery.favorite.core.security.PasswordHasher;
import org.bakery.favorite.postgres.MigrationRunner;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.CookieManager;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционные тесты веба: встроенный Tomcat на свободном порту,
 * запросы через {@link HttpClient} из JDK.
 *
 * <p>БД — отдельная {@code bakery_test}: приложение переключается на неё
 * системным свойством {@code bakery.jdbc.url}, поэтому рабочие данные
 * не затрагиваются. Если базы нет, тесты пропускаются.
 */
class WebAppTest {

    private static final String TRUNCATE = "TRUNCATE tech_card_items, tech_cards, "
            + "ingredients, products RESTART IDENTITY CASCADE";

    private static Tomcat tomcat;
    private static String baseUrl;
    private static ConnectionFactory database;
    private static HttpClient http;
    private static final Map<HttpClient, String> CSRF_TOKENS = new HashMap<>();

    @BeforeAll
    static void startServer() throws Exception {
        DatabaseConfig config;
        try {
            config = DatabaseConfig.load();
        } catch (IllegalStateException e) {
            Assumptions.abort("Тесты веба пропущены: " + e.getMessage());
            return;
        }

        database = ConnectionFactory.forTests(config);
        try (Connection connection = database.open()) {
            if (!connection.isValid(2)) {
                Assumptions.abort("Тесты веба пропущены: соединение с тестовой базой не работает");
            }
        } catch (SQLException e) {
            Assumptions.abort("Тесты веба пропущены: " + e.getMessage());
            return;
        }

        new MigrationRunner(database).migrate();
        truncate();

        // Приложение читает это свойство при старте контекста.
        System.setProperty("bakery.jdbc.url", config.testUrl());

        String docBase = System.getProperty("webapp.dir");
        assertNotNull(docBase, "webapp.dir задаётся задачей test в web/build.gradle");

        Path baseDir = Files.createTempDirectory("bakery-web-test");
        int port = freePort();

        tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.toString());
        tomcat.setPort(port);
        tomcat.getConnector();
        tomcat.addWebapp("", Path.of(docBase).toAbsolutePath().toString());
        tomcat.start();

        baseUrl = "http://localhost:" + port;
        http = newClient();
    }

    @AfterAll
    static void stopServer() throws Exception {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    @BeforeEach
    void cleanDatabase() throws Exception {
        truncate();
        deleteOtherUsers();
        // пароль администратора может быть изменён предыдущим тестом — возвращаем известный
        createUser("admin", "admin", "ADMIN");
        loginAsAdmin();
    }

    @Test
    @DisplayName("пустой склад показывает подсказку")
    void emptyWarehouse() throws Exception {
        HttpResponse<String> response = get("/ingredients");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Склад пуст"), response.body());
    }

    @Test
    @DisplayName("форма добавления создаёт сырьё и редиректит на список")
    void createIngredient() throws Exception {
        HttpResponse<String> created = postForm("/ingredients/new",
                Map.of("name", "Мука", "unit", "MASS"));

        assertEquals(302, created.statusCode());
        assertEquals("/ingredients", locationPath(created));

        String page = get("/ingredients").body();
        assertTrue(page.contains("Мука"), page);
        assertTrue(page.contains("0 мг"), page);
    }

    @Test
    @DisplayName("приём и списание меняют остаток, нехватка возвращает форму с ошибкой")
    void receiveAndWriteOff() throws Exception {
        postForm("/ingredients/new", Map.of("name", "Мука", "unit", "MASS"));
        long id = idOf("ingredients", "Мука");

        assertEquals(302, postForm("/ingredients/receive",
                Map.of("id", String.valueOf(id), "amount", "2 кг")).statusCode());
        assertTrue(get("/ingredients").body().contains("2 кг"));

        HttpResponse<String> tooMuch = postForm("/ingredients/writeoff",
                Map.of("id", String.valueOf(id), "amount", "5 кг"));
        assertEquals(200, tooMuch.statusCode());
        assertTrue(tooMuch.body().contains("Не хватает"), tooMuch.body());

        assertEquals(302, postForm("/ingredients/writeoff",
                Map.of("id", String.valueOf(id), "amount", "1 кг")).statusCode());
        assertTrue(get("/ingredients").body().contains("1 кг"));
    }

    @Test
    @DisplayName("страница изделий показывает добавленное изделие")
    void productsPage() throws Exception {
        assertEquals(302, postForm("/products/new", Map.of("name", "Багет")).statusCode());

        String page = get("/products").body();
        assertTrue(page.contains("Багет"), page);
        assertTrue(page.contains("0 шт"), page);
    }

    @Test
    @DisplayName("изделие с остатком удалить нельзя")
    void deleteWithStockIsRefused() throws Exception {
        postForm("/products/new", Map.of("name", "Багет"));
        long id = idOf("products", "Багет");
        setStock("products", id, 2);

        HttpResponse<String> response = postForm("/products/delete",
                Map.of("id", String.valueOf(id)));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("сначала спишите остаток"), response.body());
    }

    @Test
    @DisplayName("техкарта и выпечка: состав, списание и результат в сессии")
    void bakeFlow() throws Exception {
        postForm("/ingredients/new", Map.of("name", "Мука", "unit", "MASS"));
        postForm("/ingredients/new", Map.of("name", "Вода", "unit", "VOLUME"));
        postForm("/products/new", Map.of("name", "Лепёшка"));

        long flour = idOf("ingredients", "Мука");
        long water = idOf("ingredients", "Вода");
        long product = idOf("products", "Лепёшка");

        HttpResponse<String> card = postFields("/techcards/new", List.of(
                new String[]{"productId", String.valueOf(product)},
                new String[]{"ingredient", String.valueOf(flour)},
                new String[]{"quantity", "200 г"},
                new String[]{"ingredient", String.valueOf(water)},
                new String[]{"quantity", "150 мл"}));
        assertEquals(302, card.statusCode());

        postForm("/ingredients/receive",
                Map.of("id", String.valueOf(flour), "amount", "1 кг"));
        postForm("/ingredients/receive",
                Map.of("id", String.valueOf(water), "amount", "1 л"));

        HttpResponse<String> bake = postForm("/bake",
                Map.of("productId", String.valueOf(product), "count", "2"));
        assertEquals(302, bake.statusCode());
        assertEquals("/bake/result", locationPath(bake));

        String result = get("/bake/result").body();
        assertTrue(result.contains("Испечено"), result);
        assertTrue(result.contains("400 г"), result);
        assertTrue(result.contains("300 мл"), result);

        // сессия: повторное открытие не показывает старую партию
        assertTrue(get("/bake/result").body().contains("Данных о последней партии нет"));

        assertTrue(get("/techcards").body().contains("Лепёшка"));
    }

    @Test
    @DisplayName("без входа страница отправляет на форму входа")
    void protectedPageRedirectsToLogin() throws Exception {
        HttpResponse<String> response = get(newClient(), "/ingredients");

        assertEquals(302, response.statusCode());
        assertEquals("/login", locationPath(response));
    }

    @Test
    @DisplayName("неверный пароль не пускает")
    void wrongPasswordRejected() throws Exception {
        HttpResponse<String> response = postForm(newClient(), "/login",
                Map.of("username", "admin", "password", "wrong"));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Неверный логин или пароль"), response.body());
    }

    @Test
    @DisplayName("пекарь не может удалять изделия")
    void bakerCannotDeleteProduct() throws Exception {
        postForm("/products/new", Map.of("name", "Багет"));
        long id = idOf("products", "Багет");

        createUser("baker", "baker-pass", "BAKER");
        HttpClient baker = newClient();
        assertEquals(302, postForm(baker, "/login",
                Map.of("username", "baker", "password", "baker-pass")).statusCode());

        HttpResponse<String> response = postForm(baker, "/products/delete",
                Map.of("id", String.valueOf(id)));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Недостаточно прав"), response.body());
    }

    @Test
    @DisplayName("смена своего пароля: текущий спрашивается, старый перестаёт работать")
    void changeOwnPassword() throws Exception {
        HttpResponse<String> wrong = postForm("/password", Map.of(
                "current", "wrong", "newPassword", "new-pass-1", "confirm", "new-pass-1"));
        assertEquals(200, wrong.statusCode());
        assertTrue(wrong.body().contains("Текущий пароль неверен"), wrong.body());

        HttpResponse<String> mismatch = postForm("/password", Map.of(
                "current", "admin", "newPassword", "new-pass-1", "confirm", "new-pass-2"));
        assertEquals(200, mismatch.statusCode());
        assertTrue(mismatch.body().contains("не совпадают"), mismatch.body());

        HttpResponse<String> changed = postForm("/password", Map.of(
                "current", "admin", "newPassword", "new-pass-1", "confirm", "new-pass-1"));
        assertEquals(302, changed.statusCode());

        HttpClient fresh = newClient();
        assertEquals(302, postForm(fresh, "/login",
                Map.of("username", "admin", "password", "new-pass-1")).statusCode());

        HttpResponse<String> oldPassword = postForm(newClient(), "/login",
                Map.of("username", "admin", "password", "admin"));
        assertEquals(200, oldPassword.statusCode());
        assertTrue(oldPassword.body().contains("Неверный логин или пароль"));
    }

    @Test
    @DisplayName("администратор сбрасывает пароль другому пользователю")
    void adminResetsPassword() throws Exception {
        createUser("baker2", "baker-pass", "BAKER");
        long id = userId("baker2");

        HttpResponse<String> reset = postForm("/users/reset",
                Map.of("id", String.valueOf(id), "newPassword", "reset-pass-1"));
        assertEquals(302, reset.statusCode());

        HttpClient baker = newClient();
        assertEquals(302, postForm(baker, "/login",
                Map.of("username", "baker2", "password", "reset-pass-1")).statusCode());

        HttpResponse<String> oldPassword = postForm(newClient(), "/login",
                Map.of("username", "baker2", "password", "baker-pass"));
        assertEquals(200, oldPassword.statusCode());
    }

    @Test
    @DisplayName("пекарь не попадает на страницу управления пользователями")
    void usersPageForbiddenForBaker() throws Exception {
        createUser("baker3", "baker-pass", "BAKER");
        HttpClient baker = newClient();
        assertEquals(302, postForm(baker, "/login",
                Map.of("username", "baker3", "password", "baker-pass")).statusCode());

        HttpResponse<String> response = get(baker, "/users");

        assertEquals(403, response.statusCode());
        assertTrue(response.body().contains("Доступ запрещён"), response.body());
    }

    @Test
    @DisplayName("POST без CSRF-токена отвергается и ничего не меняет")
    void postWithoutCsrfRejected() throws Exception {
        HttpResponse<String> response = postFormWithoutToken(http, "/ingredients/new",
                Map.of("name", "Без токена", "unit", "MASS"));

        assertEquals(403, response.statusCode());
        assertTrue(response.body().contains("Форма устарела"), response.body());
        assertTrue(get("/ingredients").body().contains("Склад пуст"));
    }

    @Test
    @DisplayName("техкарта показывает состав с количествами")
    void techCardShowsComposition() throws Exception {
        long flour = createIngredient("Мука", "MASS");
        long bread = createProduct("Хлеб");

        assertEquals(302, createTechCard(bread, flour, "700 г").statusCode());

        String page = get("/techcards").body();
        assertTrue(page.contains("Хлеб"), page);
        assertTrue(page.contains("Мука"), page);
        assertTrue(page.contains("700 г"), page);
    }

    @Test
    @DisplayName("пустая техкарта не сохраняется")
    void emptyTechCardRejected() throws Exception {
        createIngredient("Мука", "MASS");
        long bread = createProduct("Хлеб");

        HttpResponse<String> response = postForm("/techcards/new",
                Map.of("productId", String.valueOf(bread)));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("хотя бы одну строку состава"), response.body());
        assertTrue(get("/techcards").body().contains("Техкарт пока нет"));
    }

    @Test
    @DisplayName("выпечка без запаса показывает ошибку, а не 500")
    void bakeWithoutStockShowsError() throws Exception {
        long flour = createIngredient("Мука", "MASS");
        long bread = createProduct("Хлеб");
        createTechCard(bread, flour, "500 г");

        HttpResponse<String> response = postForm("/bake",
                Map.of("productId", String.valueOf(bread), "count", "1"));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Не хватает"), response.body());
    }

    @Test
    @DisplayName("сырьё, входящее в техкарту, удалить нельзя")
    void ingredientUsedInTechCardCannotBeDeleted() throws Exception {
        long flour = createIngredient("Мука", "MASS");
        long bread = createProduct("Хлеб");
        createTechCard(bread, flour, "500 г");

        HttpResponse<String> response = postForm("/ingredients/delete",
                Map.of("id", String.valueOf(flour)));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("входит в техкарту"), response.body());
        assertTrue(get("/ingredients").body().contains("Мука"));
    }

    @Test
    @DisplayName("свободное сырьё удаляется")
    void unusedIngredientIsDeleted() throws Exception {
        long salt = createIngredient("Соль", "MASS");

        assertEquals(302, postForm("/ingredients/delete",
                Map.of("id", String.valueOf(salt))).statusCode());

        assertTrue(get("/ingredients").body().contains("Склад пуст"));
    }

    @Test
    @DisplayName("техкарта удаляется и уносит состав")
    void techCardIsDeleted() throws Exception {
        long flour = createIngredient("Мука", "MASS");
        long bread = createProduct("Хлеб");
        createTechCard(bread, flour, "500 г");

        assertEquals(302, postForm("/techcards/delete",
                Map.of("id", String.valueOf(techCardId(bread)))).statusCode());

        assertTrue(get("/techcards").body().contains("Техкарт пока нет"));
        assertEquals(0, count("tech_card_items"));
    }

    @Test
    @DisplayName("изделие без остатка удаляется")
    void productWithoutStockIsDeleted() throws Exception {
        long bread = createProduct("Хлеб");

        assertEquals(302, postForm("/products/delete",
                Map.of("id", String.valueOf(bread))).statusCode());

        assertTrue(get("/products").body().contains("Изделий пока нет"));
    }

    @Test
    @DisplayName("регистрация создаёт пекаря и сразу входит")
    void registrationCreatesBakerAndLogsIn() throws Exception {
        HttpClient client = newClient();

        HttpResponse<String> response = postForm(client, "/register", Map.of(
                "username", "new-baker", "password", "baker-pass-1",
                "confirm", "baker-pass-1"));

        assertEquals(302, response.statusCode());
        assertEquals("/", locationPath(response));
        assertEquals("BAKER", roleOf("new-baker"));
        assertEquals(200, get(client, "/").statusCode(), "после регистрации должен быть вход");
    }

    @Test
    @DisplayName("повторный логин при регистрации отвергается")
    void registrationDuplicateRejected() throws Exception {
        createUser("taken", "pass-pass-1", "BAKER");

        HttpResponse<String> response = postForm(newClient(), "/register", Map.of(
                "username", "taken", "password", "pass-pass-1", "confirm", "pass-pass-1"));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("уже занят"), response.body());
    }

    @Test
    @DisplayName("слабый пароль при регистрации отвергается")
    void registrationWeakPasswordRejected() throws Exception {
        HttpResponse<String> response = postForm(newClient(), "/register", Map.of(
                "username", "weak", "password", "short", "confirm", "short"));

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("не короче"), response.body());
    }

    @Test
    @DisplayName("администратор создаёт пользователя с выбранной ролью")
    void adminCreatesUserWithRole() throws Exception {
        HttpResponse<String> created = postForm("/users/new", Map.of(
                "username", "manager1", "role", "MANAGER",
                "password", "manager-pass", "confirm", "manager-pass"));

        assertEquals(302, created.statusCode());
        assertEquals("/users", locationPath(created));
        assertEquals("MANAGER", roleOf("manager1"));

        HttpClient manager = newClient();
        assertEquals(302, postForm(manager, "/login",
                Map.of("username", "manager1", "password", "manager-pass")).statusCode());
    }

    @Test
    @DisplayName("пекарь не попадает на форму создания пользователя")
    void bakerCannotCreateUsers() throws Exception {
        createUser("baker4", "baker-pass", "BAKER");
        HttpClient baker = newClient();
        assertEquals(302, postForm(baker, "/login",
                Map.of("username", "baker4", "password", "baker-pass")).statusCode());

        assertEquals(403, get(baker, "/users/new").statusCode());
    }

    @Test
    @DisplayName("пекарь не видит кнопок справочников и получает 403 на их формах")
    void bakerSeesOnlyBakeActions() throws Exception {
        createUser("baker5", "baker-pass", "BAKER");
        HttpClient baker = newClient();
        login(baker, "baker5", "baker-pass");

        String page = get(baker, "/ingredients").body();
        assertTrue(!page.contains("Добавить сырьё"), "кнопка добавления видна пекарю");
        assertTrue(!page.contains("Принять"), "кнопка приёма видна пекарю");
        assertEquals(403, get(baker, "/ingredients/new").statusCode());
    }

    @Test
    @DisplayName("кладовщик видит складские кнопки, но не добавление сырья")
    void storekeeperSeesStockActions() throws Exception {
        createUser("keeper", "keeper-pass", "STOREKEEPER");
        HttpClient keeper = newClient();
        login(keeper, "keeper", "keeper-pass");

        String page = get(keeper, "/ingredients").body();
        assertTrue(page.contains("Принять"), page);
        assertTrue(!page.contains("Добавить сырьё"), "добавление не для кладовщика");
        assertEquals(200, get(keeper, "/ingredients/receive").statusCode());
        assertEquals(403, get(keeper, "/ingredients/new").statusCode());
    }

    @Test
    @DisplayName("менеджер видит справочники, но не получает доступ к приёму и выпечке")
    void managerSeesCatalogActions() throws Exception {
        createUser("buyer", "buyer-pass", "MANAGER");
        HttpClient manager = newClient();
        login(manager, "buyer", "buyer-pass");

        String page = get(manager, "/ingredients").body();
        assertTrue(page.contains("Добавить сырьё"), page);
        assertTrue(!page.contains("Принять"), "складские кнопки не для менеджера");
        assertEquals(200, get(manager, "/ingredients/new").statusCode());
        assertEquals(403, get(manager, "/ingredients/receive").statusCode());
        assertEquals(403, get(manager, "/bake").statusCode());
    }

    // --- вспомогательное ---

    private static HttpClient newClient() {
        return HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .cookieHandler(new CookieManager())
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    private static void login(HttpClient client, String username, String password)
            throws Exception {
        HttpResponse<String> response = postForm(client, "/login",
                Map.of("username", username, "password", password));
        assertEquals(302, response.statusCode(), response.body());
    }

    private static void loginAsAdmin() throws Exception {
        HttpResponse<String> response = postForm("/login",
                Map.of("username", "admin", "password", "admin"));
        assertEquals(302, response.statusCode(), response.body());
    }

    private static void createUser(String username, String password, String role) throws SQLException {
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?) "
                             + "ON CONFLICT (username) DO UPDATE "
                             + "SET password_hash = EXCLUDED.password_hash, role = EXCLUDED.role")) {
            statement.setString(1, username);
            statement.setString(2, PasswordHasher.hash(password));
            statement.setString(3, role);
            statement.executeUpdate();
        }
    }

    private static HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return get(http, path);
    }

    private static HttpResponse<String> get(HttpClient client, String path)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static HttpResponse<String> postForm(String path, Map<String, String> fields)
            throws IOException, InterruptedException {
        return postForm(http, path, fields);
    }

    private static HttpResponse<String> postForm(HttpClient client, String path,
                                                 Map<String, String> fields)
            throws IOException, InterruptedException {
        Map<String, String> withToken = new HashMap<>(fields);
        withToken.put("csrf", tokenFor(client));

        String body = withToken.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    /** POST без CSRF-токена — для проверки, что защита работает. */
    private static HttpResponse<String> postFormWithoutToken(HttpClient client, String path,
                                                             Map<String, String> fields)
            throws IOException, InterruptedException {
        String body = fields.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    /** Токен из формы входа; кешируется на клиента, потому что сессия одна. */
    private static String tokenFor(HttpClient client) throws IOException, InterruptedException {
        String cached = CSRF_TOKENS.get(client);
        if (cached != null) {
            return cached;
        }
        String page = get(client, "/login").body();
        Matcher matcher = Pattern.compile("name=\"csrf\" value=\"([^\"]+)\"").matcher(page);
        assertTrue(matcher.find(), "на форме входа нет CSRF-токена");
        String token = matcher.group(1);
        CSRF_TOKENS.put(client, token);
        return token;
    }

    private static HttpResponse<String> postFields(String path, List<String[]> fields)
            throws IOException, InterruptedException {
        List<String[]> withToken = new java.util.ArrayList<>(fields);
        withToken.add(new String[]{"csrf", tokenFor(http)});

        String body = withToken.stream()
                .map(field -> encode(field[0]) + "=" + encode(field[1]))
                .collect(Collectors.joining("&"));

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String locationPath(HttpResponse<String> response) {
        return URI.create(response.headers().firstValue("Location").orElseThrow()).getPath();
    }

    private static void deleteOtherUsers() throws SQLException {
        try (Connection connection = database.open();
             Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM users WHERE username <> 'admin'");
        }
    }

    private static String roleOf(String username) throws SQLException {
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT role FROM users WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "нет пользователя " + username);
                return resultSet.getString(1);
            }
        }
    }

    private static long count(String table) throws SQLException {
        try (Connection connection = database.open();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT count(*) FROM " + table)) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private static long createIngredient(String name, String unit) throws Exception {
        assertEquals(302, postForm("/ingredients/new",
                Map.of("name", name, "unit", unit)).statusCode());
        return idOf("ingredients", name);
    }

    private static long createProduct(String name) throws Exception {
        assertEquals(302, postForm("/products/new", Map.of("name", name)).statusCode());
        return idOf("products", name);
    }

    private static HttpResponse<String> createTechCard(long productId, long ingredientId,
                                                       String quantity) throws Exception {
        return postFields("/techcards/new", List.of(
                new String[]{"productId", String.valueOf(productId)},
                new String[]{"ingredient", String.valueOf(ingredientId)},
                new String[]{"quantity", quantity}));
    }

    private static long techCardId(long productId) throws SQLException {
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id FROM tech_cards WHERE product_id = ?")) {
            statement.setLong(1, productId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "нет техкарты у изделия " + productId);
                return resultSet.getLong(1);
            }
        }
    }

    private static long userId(String username) throws SQLException {
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id FROM users WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "нет пользователя " + username);
                return resultSet.getLong(1);
            }
        }
    }

    private static long idOf(String table, String name) throws SQLException {
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id FROM " + table + " WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "нет строки " + name + " в " + table);
                return resultSet.getLong(1);
            }
        }
    }

    private static void setStock(String table, long id, long stock) throws SQLException {
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE " + table + " SET stock = ? WHERE id = ?")) {
            statement.setLong(1, stock);
            statement.setLong(2, id);
            statement.executeUpdate();
        }
    }

    private static void truncate() {
        try (Connection connection = database.open();
             Statement statement = connection.createStatement()) {
            statement.execute(TRUNCATE);
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось очистить тестовую базу", e);
        }
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException("Нет свободного порта для теста", e);
        }
    }
}
