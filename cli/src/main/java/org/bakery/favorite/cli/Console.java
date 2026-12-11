package org.bakery.favorite.cli;

import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.model.UnitType;

import java.util.List;
import java.util.Objects;
import java.util.Scanner;

/**
 * Ввод и вывод консоли. Единственное место, которое знает про {@code System.in}
 * и {@code System.out}: меню работает через этот класс, поэтому его легко заменить
 * на другой интерфейс (например, веб) без переписывания команд.
 */
public class Console {

    private final Scanner scanner;

    public Console(Scanner scanner) {
        this.scanner = Objects.requireNonNull(scanner, "scanner");
    }

    public void print(String text) {
        System.out.println(text);
    }

    public void printEmptyLine() {
        System.out.println();
    }

    /** Спросить строку; возвращает введённый текст без пробелов по краям. */
    public String ask(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().strip();
    }

    /** Спросить целое число, переспрашивая, пока не введут корректное. */
    public long askLong(String prompt) {
        while (true) {
            String line = ask(prompt);
            try {
                return Long.parseLong(line);
            } catch (NumberFormatException e) {
                print("Нужно целое число, попробуйте ещё раз");
            }
        }
    }

    /** Спросить количество в единицах вида величины; переспрашивает при ошибке. */
    public long askQuantity(UnitType type, String prompt) {
        while (true) {
            String line = ask(prompt + " (" + example(type) + "): ");
            try {
                return Quantity.parse(type, line);
            } catch (IllegalArgumentException e) {
                print(e.getMessage());
            }
        }
    }

    /** Напечатать таблицу с заголовком; ширина колонок считается по содержимому. */
    public void table(List<String> headers, List<List<String>> rows) {
        int columns = headers.size();
        int[] widths = new int[columns];
        for (int i = 0; i < columns; i++) {
            widths[i] = headers.get(i).length();
        }
        for (List<String> row : rows) {
            for (int i = 0; i < columns && i < row.size(); i++) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }

        print(joinCells(headers, widths));
        print(divider(widths));
        for (List<String> row : rows) {
            print(joinCells(row, widths));
        }
    }

    private static String joinCells(List<String> cells, int[] widths) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            if (i > 0) {
                line.append("  ");
            }
            String cell = i < cells.size() ? cells.get(i) : "";
            line.append(cell).append(" ".repeat(Math.max(0, widths[i] - cell.length())));
        }
        return line.toString();
    }

    private static String divider(int[] widths) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            if (i > 0) {
                line.append("  ");
            }
            line.append("-".repeat(widths[i]));
        }
        return line.toString();
    }

    private static String example(UnitType type) {
        return switch (type) {
            case MASS -> "например 2 кг";
            case VOLUME -> "например 300 мл";
            case PIECE -> "например 12 шт";
        };
    }
}
