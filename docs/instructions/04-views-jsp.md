# Представления: JSP, JSTL и стили

## Где лежат страницы

```
web/src/main/webapp/
├── index.jsp                     ← главная, доступна по /
├── css/app.css                   ← общие стили
└── WEB-INF/views/
    ├── fragments/nav.jsp         ← шапка + flash, подключается через jsp:include
    ├── login.jsp, register.jsp, password.jsp
    ├── ingredients.jsp, products.jsp, techcards.jsp, bake.jsp, bake-result.jsp
    ├── new-ingredient.jsp, new-product.jsp, new-techcard.jsp
    ├── stock-form.jsp, product-writeoff.jsp
    ├── users.jsp, new-user.jsp
    ├── access-denied.jsp, db-error.jsp, error.jsp
```

Страницы в `WEB-INF` напрямую по URL не открываются: их отдают сервлеты
через `forward`. Это правильно — у страницы должен быть контекст (список
строк, ошибка, признак входа), а не «пустая» разметка.

## JSTL: циклы и условия без Java-кода

В начале страницы подключается библиотека тегов:

```jsp
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
```

Дальше используются только теги:

| Тег | Что делает |
|---|---|
| `<c:forEach var="row" items="${rows}">` | цикл по списку |
| `<c:if test="${canCatalog}">` | вывод по условию |
| `<c:choose>`, `<c:when>`, `<c:otherwise>` | ветвление |
| `<c:out value="${row.name}"/>` | вывод с экранированием HTML |
| `<c:set var="cp" value="${pageContext.request.contextPath}"/>` | переменная с префиксом контекста |

**`c:out` вместо `${...}`.** EL сам по себе не экранирует: имя
«`<script>alert(1)</script>`» превратится в исполняемый тег. `c:out`
экранирует `<`, `>`, `&`, поэтому все пользовательские строки выводятся
только через него:

```jsp
<td><c:out value="${row.name}"/></td>
```

Это единственная разумная привычка, если данные приходят из форм.

## View-записи: что именно приходит в JSP

Сервер кладёт в `request` только то, что нужно странице:

```java
request.setAttribute("rows", IngredientView.load(app.ingredientRepository()));
```

`IngredientView` — запись:

```java
public record IngredientView(Long id, String name, String stockText) { }
```

Три причины не передавать саму `Ingredient`:

1. EL не умеет `Quantity.format(...)` — статический вызов; поэтому остаток
   превращается в строку «2 кг 400 г» ещё в сервлете;
2. JSP не должна знать про `UnitType` и внутренние методы модели;
3. запись `public` — иначе EL падает с `IllegalAccessException` при
   обращении к свойству (так уже было с `ProductView`).

Те же записи есть для изделий, техкарт, состава (`TechCardRow`), результата
выпечки (`BakeView`) и пользователей (`UserView`, где роль уже по-русски:
`role.title`).

## Шапка и общие фрагменты

`fragments/nav.jsp` подключается во всех рабочих страницах:

```jsp
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>
```

Фрагмент содержит навигацию по разделам, блок пользователя и вывод
flash-сообщения:

```jsp
<c:if test="${not empty flash}">
    <p class="flash"><c:out value="${flash}"/></p>
</c:if>
```

Ссылки шапки — прямоугольные кнопки с фоном «хлебной корки». Блок
пользователя прижат вправо (`margin-left: auto`).

## Кнопки разделов и роли

Ссылки на действия внутри раздела показываются по роли. В начале
страницы вычисляются флаги:

```jsp
<c:set var="canCatalog" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'MANAGER'}"/>
<c:set var="canStock"   value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'STOREKEEPER'}"/>
<c:set var="canBake"    value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'BAKER'}"/>
```

Дальше кнопки просто оборачиваются условиями:

```jsp
<c:if test="${canCatalog}">
    <a href="${cp}/ingredients/new">Добавить сырьё</a>
</c:if>
```

Вертикальная черта `.nav-sep` ставится только если перед ней есть хотя бы
одна видимая кнопка — иначе у пекаря она висела бы одинокой. Сравнение
`role == 'ADMIN'` работает потому, что EL приводит строку к enum: роль в
сессии — это `Role`, а не строка.

**Важно:** скрытие кнопок — удобство, а не защита. Если пекарь наберёт
`/ingredients/new` в адресной строке, он получит 403, потому что сервлет
проверяет роль сам.

## Формы

Все формы отправляют POST и содержат скрытое поле с CSRF-токеном:

```jsp
<form method="post" action="${cp}/ingredients/new">
    <input type="hidden" name="csrf" value="${csrf}"/>
    <label>Название<br><input name="name" required></label>
    <button type="submit">Создать</button>
</form>
```

- `action` всегда с `${cp}`: если приложение развернуть не в корень, ссылки
  не сломаются;
- `required` и `minlength` — проверка в браузере, сервер всё равно
  проверяет своё (пароль — `PasswordPolicy`, поля — `FormValues`);
- при ошибке сервлет возвращает ту же форму и кладёт `error` в request —
  страница выводит его в `<p class="error">`.

Форма техкарты особенная: строки состава клонирует JavaScript-кнопка
«+ строка». Без JS была бы одна строка, что неудобно для рецепта из
нескольких ингредиентов.

## Формы входа, регистрации и смены пароля

Эти три страницы обёрнуты в карточку:

```jsp
<div class="auth-page">
<div class="auth-card">
    ...
</div>
</div>
```

Стили: карточка по центру, рамка 2px со скруглением, поля с чёрной рамкой,
кнопка на всю ширину. Шрифт для всего сайта задан явно с общим запасным
`sans-serif`, а для `input, select, button` включено `font-family: inherit`
(браузеры по умолчанию шрифт полям не наследуют). Шапки на этих страницах
нет, кроме смены пароля — там она есть, потому что пользователь уже
внутри.

## Таблицы и выравнивание

- таблица на всю ширину (до 64rem), заголовок с фоном и двойной линией
  снизу, строки чередуются, при наведении подсветка;
- числовые колонки (ID, остаток, количество) имеют класс `num` и у `th`,
  и у `td`: значения прижаты вправо, поэтому заголовок должен быть там же;
- пустой заголовок колонки действий не растягивает её:
  `table th:empty { width: 1% }`;
- кнопки в ячейках — в тон разделам (бежевые с рамкой).

Если колонки кажутся «съехавшими», первым делом проверьте, что у
заголовка та же сторона выравнивания, что у значений: это самая частая
причина.

## Страницы ошибок

| Страница | Когда показывается |
|---|---|
| `db-error.jsp` | приложение не смогло открыть базу при старте |
| `access-denied.jsp` | нет роли (403) или форма без CSRF-токена |
| `error.jsp` | 404 и 500 — через `<error-page>` в `web.xml` |

`error.jsp` получает код из `requestScope['jakarta.servlet.error.status_code']`
и выводит понятный текст вместо стандартной страницы Tomcat.

## Стили: где что менять

Всё в `web/src/main/webapp/css/app.css`:

| Что | Где в файле |
|---|---|
| шрифт всего сайта | `body` и `input, select, button` |
| шапка (фон, кнопки) | `.site-nav`, `.site-nav a` |
| кнопки раздела и разделитель | `.page-nav a`, `.nav-sep` |
| таблицы | `table`, `th`, `td`, `tbody tr` |
| карточка входа | `.auth-page`, `.auth-card` |

После правки CSS нужен перезапуск `./gradlew :web:run` и жёсткое
обновление страницы (`Cmd+Shift+R`): файл лежит внутри распакованного WAR,
работающий процесс отдаёт прежнюю версию, а браузер может держать копию.
