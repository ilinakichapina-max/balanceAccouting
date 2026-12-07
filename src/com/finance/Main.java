package com.finance;

import com.finance.models.Category;
import com.finance.models.User;
import com.finance.models.Wallet;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Main {

    private static final String DATA_FILE = "finance_data.json";
    private static final Map<String, User> users = new HashMap<>();
    private static String currentUserLogin = null;
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        loadData();
        if (!authorize()) {
            System.out.println("Авторизация не удалась. Выход.");
            return;
        }
        runLoop();
    }

    private static boolean authorize() {
        System.out.println("\n--- Авторизация ---");
        System.out.print("Логин: ");
        String login = scanner.nextLine().trim();
        System.out.print("Пароль: ");
        String password = scanner.nextLine().trim();

        if (login.isEmpty() || password.isEmpty()) {
            System.out.println("Ошибка: Логин и пароль не могут быть пустыми. (п.7)");
            return false;
        }

        if (users.containsKey(login)) {
            if (users.get(login).password.equals(password)) {
                currentUserLogin = login;
                System.out.println("Добро пожаловать, " + login + "!");
                return true;
            } else {
                System.out.println("Ошибка: Неверный пароль.");
                return false;
            }
        } else {
            users.put(login, new User(password));
            currentUserLogin = login;
            System.out.println("Пользователь " + login + " успешно зарегистрирован и авторизован.");
            return true;
        }
    }

    private static Wallet getWallet() {
        return users.get(currentUserLogin).wallet;
    }

    private static void runLoop() {
        while (true) {
            System.out.println("\n--- Меню ---");
            System.out.println("1. Добавить доход");
            System.out.println("2. Добавить расход");
            System.out.println("3. Установить бюджет на категорию");
            System.out.println("4. Показать статистику");
            System.out.println("5. Подсчет по выбранным категориям");
            System.out.println("6. Сохранить отчет в файл");
            System.out.println("0. Выйти");
            System.out.print("Выберите действие: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    addOperation("доход");
                    break;
                case "2":
                    addOperation("расход");
                    break;
                case "3":
                    setBudget();
                    break;
                case "4":
                    displayInfo();
                    break;
                case "5":
                    calculateFiltered();
                    break;
                case "6":
                    exportToFile();
                    break;
                case "0":
                    saveData();
                    System.out.println("Данные сохранены. До свидания!");
                    return;
                default:
                    System.out.println("Ошибка: Неверная команда. Попробуйте снова. (п.7)");
            }
        }
    }

    private static void addOperation(String opType) {
        Wallet wallet = getWallet();
        double amount;

        try {
            System.out.print("Введите сумму (" + opType + "): ");
            amount = Double.parseDouble(scanner.nextLine().trim());
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            System.out.println("Ошибка ввода: Некорректная сумма. (п.7)");
            return;
        }

        System.out.print("Введите категорию: ");
        String categoryName = scanner.nextLine().trim();
        if (categoryName.isEmpty()) {
            System.out.println("Ошибка: Категория не может быть пустой. (п.7)");
            return;
        }

        wallet.categories.putIfAbsent(categoryName, new Category());
        Category cat = wallet.categories.get(categoryName);

        if (opType.equals("доход")) {
            cat.income += amount;
            wallet.totalIncome += amount;
        } else {
            cat.expense += amount;
            wallet.totalExpense += amount;

            if (cat.budget > 0 && cat.expense > cat.budget) {
                System.out.println("ВНИМАНИЕ! Превышен лимит бюджета по категории '" + categoryName + "'!");
            }
            if (wallet.totalExpense > wallet.totalIncome) {
                System.out.println("ВНИМАНИЕ! Общие расходы превысили доходы!");
            }
        }
        System.out.println("Операция успешно добавлена.");
    }

    private static void setBudget() {
        Wallet wallet = getWallet();
        System.out.print("Введите категорию для установки бюджета: ");
        String categoryName = scanner.nextLine().trim();

        double budget;
        try {
            System.out.print("Введите сумму бюджета: ");
            budget = Double.parseDouble(scanner.nextLine().trim());
            if (budget < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            System.out.println("Ошибка ввода: Некорректная сумма бюджета. (п.7)");
            return;
        }

        wallet.categories.putIfAbsent(categoryName, new Category());
        wallet.categories.get(categoryName).budget = budget;
        System.out.println("Бюджет для категории '" + categoryName + "' установлен: " + budget);
    }

    private static void displayInfo() {
        Wallet wallet = getWallet();
        System.out.println("\n=== Общая статистика ===");
        System.out.printf("Общий доход: %.2f\n", wallet.totalIncome);
        System.out.printf("Общий расход: %.2f\n", wallet.totalExpense);
        System.out.printf("Текущий баланс: %.2f\n", (wallet.totalIncome - wallet.totalExpense));

        System.out.println("\n=== По категориям ===");
        if (wallet.categories.isEmpty()) {
            System.out.println("Нет данных по категориям.");
        } else {
            for (Map.Entry<String, Category> entry : wallet.categories.entrySet()) {
                Category c = entry.getValue();
                String remaining = (c.budget > 0) ? String.format("%.2f", (c.budget - c.expense)) : "Бюджет не задан";
                System.out.printf("[%s] Доход: %.2f | Расход: %.2f | Бюджет: %.2f | Остаток лимита: %s\n",
                        entry.getKey(), c.income, c.expense, c.budget, remaining);
            }
        }
    }

    private static void calculateFiltered() {
        Wallet wallet = getWallet();
        System.out.print("Введите категории для подсчета через запятую (Enter - для всех): ");
        String input = scanner.nextLine().trim();

        double totalInc = 0.0;
        double totalExp = 0.0;

        if (input.isEmpty()) {
            totalInc = wallet.totalIncome;
            totalExp = wallet.totalExpense;
        } else {
            String[] cats = input.split(",");
            boolean foundAny = false;
            for (String cName : cats) {
                String name = cName.trim();
                if (wallet.categories.containsKey(name)) {
                    foundAny = true;
                    totalInc += wallet.categories.get(name).income;
                    totalExp += wallet.categories.get(name).expense;
                } else {
                    System.out.println("Уведомление: Категория '" + name + "' не найдена. (п.6)");
                }
            }
            if (!foundAny) return;
        }

        System.out.println("\nРезультаты подсчета:");
        System.out.printf("Доходы: %.2f\n", totalInc);
        System.out.printf("Расходы: %.2f\n", totalExp);
    }

    private static void exportToFile() {
        Wallet wallet = getWallet();
        try (PrintWriter writer = new PrintWriter("report.txt", StandardCharsets.UTF_8)) {
            writer.println("ОТЧЕТ ПО ФИНАНСАМ");
            writer.printf("Общий доход: %.2f\n", wallet.totalIncome);
            writer.printf("Общий расход: %.2f\n", wallet.totalExpense);
            writer.println("--------------------");
            for (Map.Entry<String, Category> entry : wallet.categories.entrySet()) {
                Category c = entry.getValue();
                writer.printf("Категория: %s | Доход: %.2f | Расход: %.2f | Бюджет: %.2f\n",
                        entry.getKey(), c.income, c.expense, c.budget);
            }
            System.out.println("Данные успешно экспортированы в файл report.txt");
        } catch (IOException e) {
            System.out.println("Ошибка при записи в файл: " + e.getMessage());
        }
    }

    private static void saveData() {
        try (PrintWriter writer = new PrintWriter(DATA_FILE, StandardCharsets.UTF_8)) {
            writer.println("{");
            writer.println("  \"users\": {");
            int uCount = 0;
            for (Map.Entry<String, User> uEntry : users.entrySet()) {
                String login = uEntry.getKey().replace("\"", "\\\"");
                User u = uEntry.getValue();

                writer.println("    \"" + login + "\": {");
                writer.println("      \"password\": \"" + u.password.replace("\"", "\\\"") + "\",");
                writer.println("      \"wallet\": {");
                writer.printf("        \"totalIncome\": %.2f,\n", u.wallet.totalIncome);
                writer.printf("        \"totalExpense\": %.2f,\n", u.wallet.totalExpense);
                writer.println("        \"categories\": {");

                int cCount = 0;
                for (Map.Entry<String, Category> cEntry : u.wallet.categories.entrySet()) {
                    String catName = cEntry.getKey().replace("\"", "\\\"");
                    Category c = cEntry.getValue();
                    writer.printf("          \"%s\": {\"budget\": %.2f, \"income\": %.2f, \"expense\": %.2f}%s\n",
                            catName, c.budget, c.income, c.expense, (++cCount < u.wallet.categories.size() ? "," : ""));
                }

                writer.println("        }");
                writer.println("      }");
                writer.println("    }" + (++uCount < users.size() ? "," : ""));
            }
            writer.println("  }");
            writer.println("}");
        } catch (IOException e) {
            System.out.println("Ошибка при сохранении данных: " + e.getMessage());
        }
    }

    private static void loadData() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;

        try {
            List<String> lines = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) lines.add(line.trim());
            }

            String currentUser = null;
            boolean inCategories = false;
            for (String line : lines) {
                if (line.startsWith("\"") && line.contains("\": {") && !line.contains("password") && !line.contains("categories") && !line.contains("wallet")) {
                    currentUser = line.split("\"")[1];
                    users.put(currentUser, new User(""));
                } else if (currentUser != null && line.startsWith("\"password\":")) {
                    users.get(currentUser).password = line.split("\"")[3];
                } else if (currentUser != null && line.startsWith("\"totalIncome\":")) {
                    users.get(currentUser).wallet.totalIncome = Double.parseDouble(line.split(":")[1].replace(",", "").trim());
                } else if (currentUser != null && line.startsWith("\"totalExpense\":")) {
                    users.get(currentUser).wallet.totalExpense = Double.parseDouble(line.split(":")[1].replace(",", "").trim());
                } else if (line.contains("\"categories\":")) {
                    inCategories = true;
                } else if (inCategories && line.startsWith("\"") && line.contains("budget")) {
                    String catName = line.substring(1, line.indexOf("\": {"));
                    String values = line.substring(line.indexOf("{"));

                    values = values.replace("{", "").replace("}", "").replace("\"", "");

                    Category cat = new Category();
                    for (String v : values.split(",")) {
                        String[] kv = v.split(":");
                        if (kv[0].trim().equals("budget")) cat.budget = Double.parseDouble(kv[1].trim());
                        if (kv[0].trim().equals("income")) cat.income = Double.parseDouble(kv[1].trim());
                        if (kv[0].trim().equals("expense")) cat.expense = Double.parseDouble(kv[1].trim());
                    }
                    users.get(currentUser).wallet.categories.put(catName, cat);
                }
            }
        } catch (Exception e) {
            System.out.println("Ошибка при чтении файла, данные могут быть утеряны.");
        }
    }
}