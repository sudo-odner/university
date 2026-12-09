package com.example.finance.data;

import static org.junit.Assert.*;
import androidx.room.Room;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.finance.domain.BudgetCalculator.Level;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.math.BigInteger;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class AccountLedgerTest {
 private FinanceDatabase db; private FinanceDao dao;
 @Before public void setup(){db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),FinanceDatabase.class).allowMainThreadQueries().build();dao=db.dao();}
 @After public void close(){db.close();}
 private long account(String name,long balance){Account a=new Account();a.name=name;a.balance=balance;return dao.addAccount(a);}
 @Test public void closeTransfersAllMoneyAndKeepsHistory(){long from=account("Старая",1000),to=account("Новая",250);dao.transfer(from,to,1000,true);assertTrue(dao.account(from).closed);assertEquals(0,dao.account(from).balance);assertEquals(1250,dao.account(to).balance);assertEquals(1,dao.movements(from).size());}
 @Test public void rejectedTransferDoesNotChangeAccounts(){long from=account("А",100),to=account("Б",50);try{dao.transfer(from,to,101,true);fail();}catch(IllegalArgumentException expected){}assertEquals(100,dao.account(from).balance);assertEquals(50,dao.account(to).balance);assertFalse(dao.account(from).closed);assertTrue(dao.movements(from).isEmpty());}
 @Test public void closedAccountRejectsNewTransactions(){long from=account("А",0);dao.closeEmpty(from);try{dao.deposit(from,10);fail();}catch(IllegalStateException expected){}assertEquals(0,dao.account(from).balance);}
 @Test public void expenseAndRefundUpdateBalance(){long id=account("А",1000);Category c=new Category();c.name="Еда";long category=dao.addCategory(c);Operation o=new Operation();o.accountId=id;o.categoryId=category;o.amount=200;dao.spend(o);assertEquals(800,dao.account(id).balance);// The transaction inserted one operation into a fresh database.
 dao.removeExpense(1);assertEquals(1000,dao.account(id).balance);}
 @Test public void editedExpenseKeepsAccountAndAmountConsistent(){long id=account("А",1000);Category c=new Category();c.name="Еда";long category=dao.addCategory(c);Operation o=new Operation();o.accountId=id;o.categoryId=category;o.amount=200;dao.spend(o);dao.editExpense(1,350,"Обед",category);assertEquals(650,dao.account(id).balance);assertEquals(350,dao.operation(1).amount);try{dao.editExpense(1,1100,"Ошибка",category);fail();}catch(IllegalArgumentException expected){}assertEquals(650,dao.account(id).balance);assertEquals(350,dao.operation(1).amount);}
 @Test public void warnsOnlyWhenAnExpenseCrossesATier() {
  long accountId = account("А", 1000);
  Category category = new Category();
  category.name = "Супермаркет";
  long categoryId = dao.addCategory(category);
  Budget budget = new Budget();
  budget.categoryId = categoryId;
  budget.amount = 100;
  dao.putBudget(budget);
  assertEquals(Level.NONE, spend(accountId, categoryId, 79));
  assertEquals(Level.WARNING, spend(accountId, categoryId, 1));
  assertEquals(Level.NONE, spend(accountId, categoryId, 20));
  assertEquals(Level.EXCEEDED, spend(accountId, categoryId, 1));
  assertEquals(Level.NONE, spend(accountId, categoryId, 1));
  assertEquals(898, dao.account(accountId).balance);
 }

 private Level spend(long accountId, long categoryId, long amount) {
  Operation expense = new Operation();
  expense.accountId = accountId;
  expense.categoryId = categoryId;
  expense.amount = amount;
  expense.createdAt = 100L;
  SpendResult result = dao.submitExpense(expense, 0L, null);
  if (!result.saved) result = dao.submitExpense(expense, 0L, result);
  return result.crossed;
 }

 @Test public void historyFiltersExpensesAndMatchesBothSidesOfATransfer() throws Exception {
  long cash = account("Наличные", 1000);
  long card = account("Карта", 0);
  Category groceries = new Category();
  groceries.name = "Продукты";
  long category = dao.addCategory(groceries);

  dao.deposit(cash, 200);
  dao.transfer(cash, card, 100, false);
  Operation classified = expense(cash, category, 80, 100);
  dao.spend(classified);
  Operation unclassified = expense(cash, null, 20, 101);
  assertEquals(Level.NONE, dao.submitExpense(unclassified, 0, null).crossed);
  assertEquals(1000, dao.account(cash).balance);

  assertEquals(4, history(0, 0, 0, 0, Long.MAX_VALUE).size());
  List<HistoryEntry> uncategorized = history(0, -1, 0, 0, Long.MAX_VALUE);
  assertEquals(1, uncategorized.size());
  assertNull(uncategorized.get(0).categoryId);
  assertEquals(20, uncategorized.get(0).amount);
  assertEquals(1, history(cash, category, HistoryEntry.EXPENSE, 100, 101).size());
  assertTrue(history(cash, category, HistoryEntry.EXPENSE, 101, 102).isEmpty());

  List<HistoryEntry> cardEntries = history(card, 0, 0, 0, Long.MAX_VALUE);
  assertEquals(1, cardEntries.size());
  assertEquals(HistoryEntry.TRANSFER, cardEntries.get(0).kind);
  assertEquals("Наличные", cardEntries.get(0).accountName);
  assertEquals("Карта", cardEntries.get(0).destinationName);
  assertEquals(200, history(cash, 0, HistoryEntry.DEPOSIT, 0, Long.MAX_VALUE).get(0).amount);

  long classifiedId = history(cash, category, 0, 0, Long.MAX_VALUE).get(0).id;
  dao.editExpense(classifiedId, 80, "Убрали категорию", null);
  assertEquals(2, history(cash, -1, HistoryEntry.EXPENSE, 0, Long.MAX_VALUE).size());
  assertEquals(1000, dao.account(cash).balance);
 }

 @Test public void overLimitExpenseNeedsConfirmationAndRechecksTheBudget() {
  long cash = account("Наличные", 1000);
  Category category = new Category();
  category.name = "Еда";
  long categoryId = dao.addCategory(category);
  Budget budget = new Budget();
  budget.categoryId = categoryId;
  budget.amount = 100;
  dao.putBudget(budget);

  assertTrue(dao.submitExpense(expense(cash, categoryId, 80, 10), 0, null).saved);
  Operation purchase = expense(cash, categoryId, 25, 20);
  SpendResult warning = dao.submitExpense(purchase, 0, null);
  assertFalse(warning.saved);
  assertEquals(BigInteger.valueOf(5), warning.overage);
  assertEquals(920, dao.account(cash).balance);
  assertEquals(1, dao.categoryOperationCount(categoryId));

  assertTrue(dao.submitExpense(expense(cash, categoryId, 20, 15), 0, null).saved);
  SpendResult updatedWarning = dao.submitExpense(purchase, 0, warning);
  assertFalse(updatedWarning.saved);
  assertEquals(BigInteger.valueOf(25), updatedWarning.overage);
  assertEquals(900, dao.account(cash).balance);

  SpendResult posted = dao.submitExpense(purchase, 0, updatedWarning);
  assertTrue(posted.saved);
  assertEquals(875, dao.account(cash).balance);
  assertEquals(3, dao.categoryOperationCount(categoryId));
  assertFalse(dao.submitExpense(expense(cash, categoryId, 1, 30), 0, null).saved);
 }

 private Operation expense(long accountId, Long categoryId, long amount, long at) {
  Operation expense = new Operation();
  expense.accountId = accountId;
  expense.categoryId = categoryId;
  expense.amount = amount;
  expense.createdAt = at;
  return expense;
 }

 private List<HistoryEntry> history(long accountId, long categoryId, int kind, long start, long end)
         throws InterruptedException {
  LiveData<List<HistoryEntry>> data = dao.observeHistory(accountId, categoryId, kind, start, end);
  AtomicReference<List<HistoryEntry>> value = new AtomicReference<>();
  CountDownLatch ready = new CountDownLatch(1);
  Observer<List<HistoryEntry>> observer = entries -> {
   value.set(entries);
   ready.countDown();
  };
  InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> data.observeForever(observer));
  try {
   assertTrue("Room did not return history", ready.await(5, TimeUnit.SECONDS));
   return value.get();
  } finally {
   InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> data.removeObserver(observer));
  }
 }
}
