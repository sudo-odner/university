package com.example.finance.data;
import android.content.Context; import android.os.Handler; import android.os.Looper; import androidx.annotation.NonNull; import androidx.room.Room; import androidx.room.migration.Migration; import androidx.sqlite.db.SupportSQLiteDatabase; import java.util.concurrent.*; import java.util.function.Consumer;
public class FinanceRepository { public final FinanceDao dao; private final ExecutorService executor=Executors.newSingleThreadExecutor(); private final Handler main=new Handler(Looper.getMainLooper());
 private static final Migration MIGRATION_1_2=new Migration(1,2) { @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
  db.execSQL("ALTER TABLE accounts ADD COLUMN balance INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE accounts ADD COLUMN closed INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE accounts ADD COLUMN expiry TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE operations ADD COLUMN appliedToBalance INTEGER NOT NULL DEFAULT 0");
  db.execSQL("CREATE TABLE IF NOT EXISTS account_movements (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sourceId INTEGER, destinationId INTEGER, amount INTEGER NOT NULL, createdAt INTEGER NOT NULL, type TEXT NOT NULL, FOREIGN KEY(sourceId) REFERENCES accounts(id) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(destinationId) REFERENCES accounts(id) ON UPDATE NO ACTION ON DELETE RESTRICT)");db.execSQL("CREATE INDEX IF NOT EXISTS index_account_movements_sourceId ON account_movements (sourceId)");db.execSQL("CREATE INDEX IF NOT EXISTS index_account_movements_destinationId ON account_movements (destinationId)");
 }};

 static final Migration MIGRATION_2_3 = new Migration(2, 3) {
  @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
   db.execSQL("ALTER TABLE operations RENAME TO operations_previous");
   db.execSQL("CREATE TABLE operations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
       + "accountId INTEGER NOT NULL, categoryId INTEGER, amount INTEGER NOT NULL, createdAt INTEGER NOT NULL, "
       + "note TEXT NOT NULL, appliedToBalance INTEGER NOT NULL DEFAULT 0, "
       + "FOREIGN KEY(accountId) REFERENCES accounts(id) ON UPDATE NO ACTION ON DELETE CASCADE, "
       + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE CASCADE)");
   db.execSQL("INSERT INTO operations (id, accountId, categoryId, amount, createdAt, note, appliedToBalance) "
       + "SELECT id, accountId, categoryId, amount, createdAt, note, appliedToBalance FROM operations_previous");
   db.execSQL("UPDATE sqlite_sequence SET seq = MAX(seq, "
       + "COALESCE((SELECT seq FROM sqlite_sequence WHERE name='operations_previous'), 0)) WHERE name='operations'");
   db.execSQL("INSERT INTO sqlite_sequence(name, seq) SELECT 'operations', seq FROM sqlite_sequence "
       + "WHERE name='operations_previous' AND NOT EXISTS (SELECT 1 FROM sqlite_sequence WHERE name='operations')");
   db.execSQL("DROP TABLE operations_previous");
   db.execSQL("CREATE INDEX index_operations_accountId ON operations (accountId)");
   db.execSQL("CREATE INDEX index_operations_categoryId ON operations (categoryId)");
  }
 };
 private static FinanceDatabase realDatabase;
 private static FinanceDatabase demoDatabase;
 private final FinanceDatabase demo;

 public FinanceRepository(Context context, boolean demoMode) {
  dao = database(context, demoMode).dao();
  demo = database(context, true);
 }

 private static synchronized FinanceDatabase database(Context context, boolean demoMode) {
  FinanceDatabase current = demoMode ? demoDatabase : realDatabase;
  if (current == null) {
   current = Room.databaseBuilder(context.getApplicationContext(), FinanceDatabase.class,
       demoMode ? "finance_demo.db" : "finance.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build();
   if (demoMode) demoDatabase = current;
   else realDatabase = current;
  }
  return current;
 }

 public androidx.lifecycle.LiveData<Boolean> observeDemoReady() {
  return demo.dao().observeHasAccounts();
 }

 public void generateDemo(Consumer<String> result) {
  execute(() -> DemoData.generate(demo, System.currentTimeMillis()), result);
 }

 public void execute(Runnable task, Consumer<String> result) {
  executor.execute(() -> {
   String error = null;
   try {
    task.run();
   } catch (Exception failure) {
    error = failure.getMessage() == null ? "Не удалось сохранить изменения" : failure.getMessage();
   }
   String message = error;
   main.post(() -> result.accept(message));
  });
 }

 public void close() {
  executor.shutdown();
 }
}
