package com.example.finance.data;
import androidx.room.*;
import androidx.lifecycle.LiveData;
import java.util.List;
import com.example.finance.domain.AccountRules;
import com.example.finance.domain.CardExpiry;
import com.example.finance.domain.BudgetCalculator;
import java.math.BigInteger;
@Dao
public interface FinanceDao {
    @Transaction
    @Query("SELECT * FROM categories ORDER BY name")
    LiveData<List<CategoryDetails>> observeCategories();
    @Query("SELECT * FROM accounts ORDER BY closed, name") LiveData<List<Account>> observeAccounts();
    @Query("SELECT * FROM accounts WHERE id=:id") Account account(long id);
    @Query("SELECT * FROM operations WHERE id=:id") Operation operation(long id);
    @Query("SELECT * FROM account_movements WHERE sourceId=:id OR destinationId=:id ORDER BY createdAt DESC")
    List<AccountMovement> movements(long id);
    @Query("SELECT * FROM operations WHERE categoryId IS NULL")
    LiveData<List<Operation>> observeUncategorizedExpenses();

    // A category filter applies to expenses only. Account filters match either side of a transfer.
    @Query("""
        SELECT id, createdAt, amount, kind, accountId, destinationId, categoryId,
               accountName, destinationName, categoryName, description, appliedToBalance
        FROM (
            SELECT o.id, o.createdAt, o.amount, 1 AS kind, o.accountId, NULL AS destinationId,
                   o.categoryId, a.name AS accountName, NULL AS destinationName, c.name AS categoryName,
                   o.note AS description, o.appliedToBalance
            FROM operations o JOIN accounts a ON a.id = o.accountId
                LEFT JOIN categories c ON c.id = o.categoryId
            WHERE (:kind = 0 OR :kind = 1)
                AND (:accountId = 0 OR o.accountId = :accountId)
                AND (:categoryId = 0 OR (:categoryId = -1 AND o.categoryId IS NULL) OR o.categoryId = :categoryId)
                AND o.createdAt >= :start AND o.createdAt < :end
            UNION ALL
            SELECT m.id, m.createdAt, m.amount, CASE WHEN m.sourceId IS NULL THEN 2 ELSE 3 END,
                   m.sourceId, m.destinationId, NULL, a.name, b.name, NULL, m.type, 0
            FROM account_movements m LEFT JOIN accounts a ON a.id = m.sourceId
                LEFT JOIN accounts b ON b.id = m.destinationId
            WHERE :categoryId = 0
                AND (:kind = 0 OR (:kind = 2 AND m.sourceId IS NULL) OR (:kind = 3 AND m.sourceId IS NOT NULL))
                AND (:accountId = 0 OR m.sourceId = :accountId OR m.destinationId = :accountId)
                AND m.createdAt >= :start AND m.createdAt < :end
        ) ORDER BY createdAt DESC, kind, id DESC LIMIT :limit
        """)
    LiveData<List<HistoryEntry>> observeHistory(long accountId, long categoryId, int kind, long start, long end, int limit);

    default LiveData<List<HistoryEntry>> observeHistory(long accountId, long categoryId, int kind, long start, long end) {
        return observeHistory(accountId, categoryId, kind, start, end, -1);
    }

    @Query("SELECT EXISTS(SELECT 1 FROM accounts)") boolean hasAccounts();
    @Query("SELECT EXISTS(SELECT 1 FROM accounts)") LiveData<Boolean> observeHasAccounts();
    @Insert void addOperations(List<Operation> operations);
    @Insert void addMovements(List<AccountMovement> movements);

    @Query("SELECT COUNT(*) FROM operations WHERE categoryId=:id") int categoryOperationCount(long id);
    @Query("SELECT COUNT(*) FROM categories WHERE id=:id") int categoryCount(long id);
    @Insert long addAccount(Account a);
    @Insert long addCategory(Category c);
    @Insert long addOperation(Operation o);
    @Insert long addMovement(AccountMovement m);
    @Insert(onConflict = OnConflictStrategy.REPLACE) void putBudget(Budget b);
    @Update void updateAccount(Account a);
    @Update void updateCategory(Category c);
    @Update void updateOperation(Operation o);
    @Query("UPDATE categories SET name=:name WHERE id=:id") void renameCategory(long id, String name);
    @Delete void deleteCategory(Category c);
    @Delete void deleteOperation(Operation o);
    default Account active(long id) {
        Account a = account(id);
        if (a == null || a.closed)
            throw new IllegalStateException("Счёт уже закрыт или недоступен");
        return a;
    }
    @Transaction
    default void createAccount(Account a) {
        CardExpiry.check(a.expiry, "");
        if (a.name.trim().isEmpty())
            throw new IllegalArgumentException("Введите название счёта");
        addAccount(a);
    }
    @Transaction
    default void editAccount(long id, String name, String expiry) {
        Account a = active(id);
        if (name.trim().isEmpty())
            throw new IllegalArgumentException("Введите название счёта");
        CardExpiry.check(expiry, a.expiry);
        a.name = name;
        a.expiry = expiry;
        updateAccount(a);
    }
    @Transaction
    default void deposit(long id, long amount) {
        Account a = active(id);
        a.balance = AccountRules.credit(a.balance, amount);
        updateAccount(a);
        AccountMovement m = new AccountMovement();
        m.destinationId = id;
        m.amount = amount;
        m.createdAt = System.currentTimeMillis();
        m.type = "Пополнение";
        addMovement(m);
    }
    @Transaction
    default void transfer(long from, long to, long amount, boolean close) {
        if (from == to)
            throw new IllegalArgumentException("Выберите другой счёт");
        Account a = active(from), b = active(to);
        long left = AccountRules.debit(a.balance, amount);
        long next = AccountRules.credit(b.balance, amount);
        if (close && left != 0)
            throw new IllegalArgumentException("Для закрытия переведите весь остаток");
        a.balance = left;
        a.closed = close;
        b.balance = next;
        updateAccount(a);
        updateAccount(b);
        AccountMovement m = new AccountMovement();
        m.sourceId = from;
        m.destinationId = to;
        m.amount = amount;
        m.createdAt = System.currentTimeMillis();
        m.type = close ? "Закрытие счёта" : "Перевод";
        addMovement(m);
    }
    @Transaction
    default void closeEmpty(long id) {
        Account a = active(id);
        if (a.balance != 0)
            throw new IllegalArgumentException("Сначала переведите оставшиеся средства");
        a.closed = true;
        updateAccount(a);
    }
    @Transaction
    default void spend(Operation expense) {
        storeExpense(expense, accountAfterDebit(expense));
    }

    private Account accountAfterDebit(Operation expense) {
        Account account = active(expense.accountId);
        if (expense.categoryId != null && categoryCount(expense.categoryId) == 0)
            throw new IllegalArgumentException("Категория больше не существует");
        account.balance = AccountRules.debit(account.balance, expense.amount);
        return account;
    }

    private void storeExpense(Operation expense, Account account) {
        expense.appliedToBalance = true;
        updateAccount(account);
        addOperation(expense);
    }

    @Query("SELECT * FROM budgets WHERE categoryId=:categoryId LIMIT 1") Budget categoryBudget(long categoryId);

    @Query("SELECT amount FROM operations WHERE categoryId=:categoryId AND createdAt BETWEEN :start AND :end")
    List<Long> expenseAmounts(long categoryId, long start, long end);

    @Transaction
    default SpendResult submitExpense(Operation expense, long monthStart, SpendResult approval) {
        Account account = accountAfterDebit(expense);
        Budget budget = expense.categoryId == null ? null : categoryBudget(expense.categoryId);
        if (budget == null || budget.amount <= 0) {
            storeExpense(expense, account);
            return new SpendResult(true, monthStart, 0, BigInteger.ZERO, BigInteger.ZERO,
                    BudgetCalculator.Level.NONE);
        }

        BigInteger before = BigInteger.ZERO;
        for (long amount : expenseAmounts(expense.categoryId, monthStart, expense.createdAt)) {
            before = before.add(BigInteger.valueOf(amount));
        }
        BigInteger after = before.add(BigInteger.valueOf(expense.amount));
        BigInteger overage = after.subtract(BigInteger.valueOf(budget.amount)).max(BigInteger.ZERO);
        boolean exceeds = overage.signum() > 0;
        if (exceeds && (approval == null || approval.monthStart != monthStart
                || approval.limit != budget.amount || overage.compareTo(approval.overage) > 0)) {
            return new SpendResult(false, monthStart, budget.amount, before, overage, BudgetCalculator.Level.NONE);
        }

        BudgetCalculator.Level previous = BudgetCalculator.level(before, budget.amount, budget.warningPercent);
        BudgetCalculator.Level current = BudgetCalculator.level(after, budget.amount, budget.warningPercent);
        BudgetCalculator.Level crossed = current.ordinal() > previous.ordinal() ? current : BudgetCalculator.Level.NONE;
        storeExpense(expense, account);
        return new SpendResult(true, monthStart, budget.amount, before, overage, crossed);
    }

    @Transaction
    default void editExpense(long id, long amount, String note, Long categoryId) {
        Operation o = operation(id);
        if (o == null)
            throw new IllegalArgumentException("Операция уже удалена");
        if (!o.appliedToBalance)
            throw new IllegalArgumentException("Старые операции без учёта остатка нельзя редактировать");
        Account a = active(o.accountId);
        if (amount <= 0)
            throw new IllegalArgumentException("Введите положительную сумму");
        if (categoryId != null && categoryCount(categoryId) == 0)
            throw new IllegalArgumentException("Категория больше не существует");
        a.balance = amount > o.amount ? AccountRules.debit(a.balance, amount - o.amount)
            : amount < o.amount       ? AccountRules.credit(a.balance, o.amount - amount)
                                      : a.balance;
        o.amount = amount;
        o.note = note;
        o.categoryId = categoryId;
        updateAccount(a);
        updateOperation(o);
    }
    @Transaction
    default void removeExpense(long id) {
        Operation o = operation(id);
        if (o == null)
            throw new IllegalArgumentException("Операция уже удалена");
        if (o.appliedToBalance) {
            Account a = active(o.accountId);
            a.balance = AccountRules.credit(a.balance, o.amount);
            updateAccount(a);
        }
        deleteOperation(o);
    }
    @Transaction
    default void removeCategory(Category c) {
        if (categoryOperationCount(c.id) > 0)
            throw new IllegalStateException(
                "В категории есть операции. Удаление категории доступно после удаления всех её операций.");
        deleteCategory(c);
    }
}
