package com.example.finance.data;

import com.example.finance.domain.AccountRules;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

final class DemoData {
    static final int ENTRY_COUNT = 10_000;
    private static final String[] ACCOUNTS = {"Основная карта", "Накопления", "Наличные", "Карман для поездок"};
    private static final String[] CATEGORIES = {"Продукты", "Транспорт", "Кафе", "Дом", "Здоровье", "Досуг", "Покупки"};
    private static final String[][] NOTES = {
            {"Продукты на неделю", "Пекарня", "Супермаркет"},
            {"Метро", "Такси", "Заправка"},
            {"Кофе", "Обед", "Ужин"},
            {"Интернет", "Товары для дома", "Коммунальные услуги"},
            {"Аптека", "Спортзал", "Осмотр"},
            {"Кино", "Книги", "Подписка"},
            {"Маркетплейс", "Канцтовары", "Подарок"}
    };

    static void generate(FinanceDatabase database, long now) {
        database.runInTransaction(() -> {
            FinanceDao dao = database.dao();
            if (dao.hasAccounts()) return;

            List<Account> accounts = new ArrayList<>();
            for (String name : ACCOUNTS) {
                Account account = new Account();
                account.name = name;
                account.id = dao.addAccount(account);
                accounts.add(account);
            }
            long[] categoryIds = new long[CATEGORIES.length];
            for (int i = 0; i < CATEGORIES.length; i++) {
                Category category = new Category();
                category.name = CATEGORIES[i];
                categoryIds[i] = dao.addCategory(category);
            }

            Calendar month = Calendar.getInstance();
            month.setTimeInMillis(now);
            month.set(Calendar.DAY_OF_MONTH, 1);
            month.set(Calendar.HOUR_OF_DAY, 0);
            month.set(Calendar.MINUTE, 0);
            month.set(Calendar.SECOND, 0);
            month.set(Calendar.MILLISECOND, 0);
            long monthStart = month.getTimeInMillis();
            long[] monthlyExpenses = new long[CATEGORIES.length];
            long span = TimeUnit.DAYS.toMillis(540);
            long interval = span / ENTRY_COUNT;
            Random random = new Random(571);
            List<Operation> expenses = new ArrayList<>(ENTRY_COUNT);
            List<AccountMovement> movements = new ArrayList<>();

            for (int i = 0; i < ENTRY_COUNT; i++) {
                long at = now - span + i * interval + random.nextInt((int) interval);
                int index = i < accounts.size() ? i : random.nextInt(accounts.size());
                Account account = accounts.get(index);
                long cost = (90 + random.nextInt(1_150)) * 100L;
                if (i < accounts.size() || i % 42 == 0 || account.balance < cost) {
                    long amount = (18_000 + random.nextInt(16_000)) * 100L;
                    account.balance = AccountRules.credit(account.balance, amount);
                    movements.add(movement(null, account, amount, at, "Пополнение"));
                } else if (i % 23 == 0) {
                    Account target = accounts.get((index + 1 + random.nextInt(accounts.size() - 1)) % accounts.size());
                    account.balance = AccountRules.debit(account.balance, cost);
                    target.balance = AccountRules.credit(target.balance, cost);
                    movements.add(movement(account, target, cost, at, "Перевод"));
                } else {
                    int category = random.nextInt(categoryIds.length);
                    boolean categorized = i % 16 != 0;
                    Operation expense = new Operation();
                    expense.accountId = account.id;
                    expense.categoryId = categorized ? categoryIds[category] : null;
                    expense.amount = cost;
                    expense.createdAt = at;
                    expense.note = categorized ? NOTES[category][random.nextInt(NOTES[category].length)] : "";
                    expense.appliedToBalance = true;
                    expenses.add(expense);
                    account.balance = AccountRules.debit(account.balance, cost);
                    if (categorized && at >= monthStart) monthlyExpenses[category] += cost;
                }
            }

            dao.addOperations(expenses);
            dao.addMovements(movements);
            for (Account account : accounts) dao.updateAccount(account);
            for (int i = 0; i < categoryIds.length; i++) {
                Budget budget = new Budget();
                budget.categoryId = categoryIds[i];
                long percent = i % 3 == 0 ? 115 : i % 3 == 1 ? 90 : 60;
                budget.amount = Math.max(500_000L, monthlyExpenses[i] * 100 / percent);
                dao.putBudget(budget);
            }
        });
    }

    private static AccountMovement movement(Account source, Account destination, long amount, long at, String label) {
        AccountMovement item = new AccountMovement();
        item.sourceId = source == null ? null : source.id;
        item.destinationId = destination.id;
        item.amount = amount;
        item.createdAt = at;
        item.type = label;
        return item;
    }

    private DemoData() {}
}
