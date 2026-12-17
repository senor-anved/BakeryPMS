# Сервлеты и маршруты

## Таблица маршрутов

Все пути зарегистрированы в `WEB-INF/web.xml` (не аннотациями — так видно
всё в одном месте). Если метод в таблице один, это либо только форма,
либо только действие.

| Адрес | Сервлет | Метод | Роль |
|---|---|---|---|
| `/login` | `LoginServlet` | GET, POST | открыт |
| `/register` | `RegisterServlet` | GET, POST | открыт |
| `/logout` | `LogoutServlet` | POST | открыт (гасит сессию) |
| `/password` | `PasswordServlet` | GET, POST | любой вошедший |
| `/users` | `UsersServlet` | GET | ADMIN |
| `/users/reset` | `UsersServlet` | POST | ADMIN |
| `/users/new` | `NewUserServlet` | GET, POST | ADMIN |
| `/ingredients` | `IngredientsServlet` | GET | любой вошедший |
| `/ingredients/new` | `NewIngredientServlet` | GET, POST | ADMIN, MANAGER |
| `/ingredients/delete` | `DeleteIngredientServlet` | POST | ADMIN, MANAGER |
| `/ingredients/receive` | `StockServlet` | GET, POST | ADMIN, STOREKEEPER |
| `/ingredients/writeoff` | `StockServlet` | GET, POST | ADMIN, STOREKEEPER |
| `/products` | `ProductsServlet` | GET | любой вошедший |
| `/products/new` | `NewProductServlet` | GET, POST | ADMIN, MANAGER |
| `/products/writeoff` | `ProductWriteOffServlet` | GET, POST | ADMIN, STOREKEEPER |
| `/products/delete` | `DeleteProductServlet` | POST | ADMIN, MANAGER |
| `/techcards` | `TechCardsServlet` | GET | любой вошедший |
| `/techcards/new` | `NewTechCardServlet` | GET, POST | ADMIN, MANAGER |
| `/techcards/delete` | `DeleteTechCardServlet` | POST | ADMIN, MANAGER |
| `/bake` | `BakeServlet` | GET, POST | ADMIN, BAKER |
| `/bake/result` | `BakeResultServlet` | GET | любой вошедший |

## Шаблон сервлета

Почти каждый сервлет устроен одинаково. Вот `NewProductServlet`:

```java
@Override
protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
    try {
        Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
        request.getRequestDispatcher("/WEB-INF/views/new-product.jsp")
               .forward(request, response);
    } catch (SecurityException e) {
        showForbidden(request, response, e.getMessage());
    }
}

@Override
protected void doPost(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
    Application app = application();
    if (app == null) { showDbError(request, response); return; }

    String name = request.getParameter("name");
    try {
        Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
        app.productRepository().save(new Product(name));
        Flash.success(request, "Добавлено: " + name);
        response.sendRedirect(request.getContextPath() + "/products");
    } catch (RuntimeException e) {
        request.setAttribute("error", e.getMessage());
        request.setAttribute("name", name);
        request.getRequestDispatcher("/WEB-INF/views/new-product.jsp")
               .forward(request, response);
    }
}
```

Что здесь важно:

- **роль проверяется и на GET, и на POST.** На GET — чтобы не открывать
  форму, которую нельзя отправить; на POST — потому что это граница
  безопасности (POST можно отправить и снаружи);
- **`showDbError`** — если база не поднялась, показываем подсказку, а не
  падаем;
- **ошибка формы** — не 500, а тот же JSP с сообщением и сохранёнными
  полями;
- **успех** — `Flash.success` + редирект, чтобы F5 не повторял создание.

## Один сервлет — две операции: StockServlet

`/ingredients/receive` и `/ingredients/writeoff` ведут в один сервлет.
Различает он их по `request.getServletPath()`:

```java
private boolean isReceive(HttpServletRequest request) {
    return RECEIVE_PATH.equals(request.getServletPath());
}
```

В `doPost` одна и та же логика: найти сырьё, разобрать количество,
вызвать `receiveIngredient` или `writeOffIngredient`. Отличается только
выбор операции. Это удобно: форма одна, сервера — одна реализация, а не
две почти одинаковые копии.

Количество вводится в человеческих единицах («2 кг», «300 мл») и
разбирается через `Quantity.parse(ingredient.getUnitType(), text)` — тот
же класс, что в CLI. Ошибка разбора (`IllegalArgumentException`) ловится
общим `catch` и показывается под формой.

## Техкарта: массивы параметров

Форма создания техкарты содержит несколько строк состава. Каждая строка
даёт два параметра с одинаковыми именами: `ingredient` и `quantity`.
В `NewTechCardServlet` их читают массивами:

```java
String[] ingredients = request.getParameterValues("ingredient");
String[] quantities = request.getParameterValues("quantity");
for (int i = 0; i < ingredients.length && i < quantities.length; i++) {
    if (ingredients[i].isBlank() || quantities[i].isBlank()) continue;
    card.addItem(findIngredient(...), Quantity.parse(...));
}
```

Так же собирается и клиентская часть: кнопка «+ строка» клонирует строку
формы на JavaScript, потому что без JS число строк было бы фиксированным.
Если после разбора ни одной строки не добавлено, сервлет бросает
`IllegalStateException` — пустая техкарта не сохраняется.

## Выпечка: результат через сессию

`POST /bake` вызывает `bakeService.bake(productId, count)`, получает
`BakeResult`, кладёт его в `BakeView` (строки расхода уже
отформатированы) и сохраняет в сессии под `bakeResult`, после чего делает
редирект на `/bake/result`. Сервлет результата читает атрибут и удаляет
его.

Почему так, а не в URL: результат содержит несколько строк, а URL с
параметрами был бы и хрупким, и небезопасным. Сессия — естественное
хранилище «последней операции одного пользователя».

## Удаления — только POST

Все три удаления (`/ingredients/delete`, `/products/delete`,
`/techcards/delete`) принимают только POST. Причина простая: GET может
быть вызван обходчиком или ссылкой из письма. Плюс в интерфейсе стоит
подтверждение (`confirm(...)`) — это UX, а не защита.

Удаление сырья, входящего в техкарту, отклоняется — иначе рецепт
остался бы с битой ссылкой. Удаление изделия сначала удаляет его техкарту
(в PostgreSQL это `ON DELETE CASCADE`), но только если остаток нулевой.

## Кто отвечает за разбор параметров

Повторяющиеся `Long.parseLong` с проверками собраны в `FormValues`:

```java
long id = FormValues.id(request.getParameter("id"), "сырьё");
long count = FormValues.positive(request.getParameter("count"), "Количество");
String name = FormValues.text(request.getParameter("name"), "логин");
```

Каждый бросает `IllegalArgumentException` с понятным текстом, который
показывается пользователю. Исключение «где-то забыли проверить» в таком
подходе появляется в одном месте, а не в каждом сервлете.

## Чего сервлет не делает

- не пишет HTML руками — только forward на JSP;
- не считает остатки сам — это `InventoryService`/`BakeService`;
- не ходит в JDBC — только через интерфейсы репозиториев;
- не проверяет `csrf` — это делает `CsrfFilter` до него.

Именно поэтому один и тот же сервис работает и в `cli`, и в вебе.
