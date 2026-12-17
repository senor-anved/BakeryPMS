package org.bakery.favorite.cli;

import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;
import org.bakery.favorite.inmemory.InMemoryIngredientRepository;
import org.bakery.favorite.inmemory.InMemoryProductRepository;
import org.bakery.favorite.inmemory.InMemoryTechCardRepository;

import java.util.Scanner;

/**
 * Точка входа этапа 1: собрать хранилище, сервисы и консольное меню.
 * Здесь нет ни бизнес-логики, ни ввода-вывода — только сборка.
 */
public class Main {

    public static void main(String[] args) {
        InMemoryIngredientRepository ingredients = new InMemoryIngredientRepository();
        InMemoryProductRepository products = new InMemoryProductRepository();
        InMemoryTechCardRepository techCards = new InMemoryTechCardRepository();

        InventoryService inventory = new InventoryService(ingredients, products);
        BakeService bakery = new BakeService(ingredients, products, techCards);

        Console console = new Console(new Scanner(System.in));
        ConsoleMenu menu = new ConsoleMenu(console, ingredients, products, techCards,
                inventory, bakery);
        menu.run();
    }
}
