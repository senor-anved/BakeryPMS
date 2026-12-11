# BakeryPMS

Учебный проект: система управления производством в пекарне. Три этапа развития,
каждый — отдельный слой за портами (интерфейсами), поэтому смена хранилища
не трогает бизнес-логику.

## Этапы

| Этап | Что сделано |
|---|---|
| 1 | Ядро с доменной моделью, хранилище в памяти, консольный интерфейс |
| 2 | PostgreSQL: JDBC-репозитории, миграции, интеграционные тесты |
| 3 | Веб-интерфейс на сервлетах (в работе) |

## Стек

Java 25, Gradle 9.2, JUnit 5, PostgreSQL 17, JDBC. Без фреймворков и ORM:
только стандартная библиотека и драйвер PostgreSQL.

## Модули

```
core      — модель, порты хранения, сервисы, исключения (ни от чего не зависит)
inmemory  — реализация портов в памяти (HashMap + снимки)
postgres  — реализация портов на JDBC + миграции
cli       — консольное меню (собирает всё вместе)
db        — SQL-миграции и правила их ведения
```

Направление зависимостей `cli → inmemory/postgres → core` проверяет компилятор:
ядро физически не может обратиться к реализации хранилища.

## Запуск

Нужны JDK 25 и Docker.

```bash
# 1. База
docker run -d --name bakery-pg \
  -e POSTGRES_USER=bakery -e POSTGRES_PASSWORD=bakery -e POSTGRES_DB=bakery \
  -p 5433:5432 -v bakery-pg-data:/var/lib/postgresql/data postgres:17
docker exec bakery-pg createdb -U bakery bakery_test

# 2. Параметры подключения
cp postgres/src/main/resources/db.properties.example \
   postgres/src/main/resources/db.properties

# 3. Приложение
./gradlew :cli:run
```

По умолчанию используется PostgreSQL, миграции применяются при старте.
Без базы:

```bash
./gradlew :cli:run --args="--memory"
```

## Тесты

```bash
./gradlew build      # всё
./gradlew :core:test
./gradlew :inmemory:test
./gradlew :postgres:test
```

Тесты PostgreSQL работают с отдельной базой `bakery_test`; если база недоступна,
они помечаются пропущенными, а не падают.

## Схема базы

`ingredients`, `products`, `tech_cards` (1:1 к изделию), `tech_card_items`.
Ограничения повторяют инварианты модели: уникальные названия, `stock >= 0`,
`quantity > 0`. Подробности — в [db/README.md](db/README.md).
