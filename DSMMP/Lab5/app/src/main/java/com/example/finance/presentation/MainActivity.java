package com.example.finance.presentation;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModel;
import androidx.annotation.NonNull;
import androidx.work.*;
import com.example.finance.data.*;
import com.example.finance.data.Operation;
import com.example.finance.domain.BudgetCalculator;
import com.example.finance.domain.CardExpiry;
import com.example.finance.notification.ReminderWorker;
import com.example.finance.notification.PaymentReminders;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import com.example.lab5.R;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends ComponentActivity {
    public static final String EXTRA_CATEGORY = "finance.category";
    public static final String EXTRA_PAYMENTS = "finance.payments";
    private static final String EXTRA_DEMO = "finance.demo";
    private static final Locale RUSSIAN = new Locale("ru", "RU");
    private static final int OVERVIEW = 0, ACCOUNTS = 1, LIMITS = 2, HISTORY = 3, SETTINGS = 4;

    private FinanceViewModel vm;
    private PaymentReminders paymentReminders;
    private ScrollView scroll;
    private LinearLayout body;
    private HistoryScreen historyScreen;
    private HistoryFilter historyFilter;
    private List<Operation> uncategorized = Collections.emptyList();
    private FinanceNavigation navigation;
    private TextView headerTitle;
    private ImageButton headerAction;
    private List<HistoryEntry> recent = Collections.emptyList();
    private boolean demoMode;
    private int returnFromSettings = OVERVIEW;
    private List<Account> accounts = Collections.emptyList();
    private List<CategoryDetails> categories = Collections.emptyList();
    private int page;
    private boolean accountsLoaded, categoriesLoaded;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        demoMode = getIntent().getBooleanExtra(EXTRA_DEMO, false) && !isNotification(getIntent());
        Bundle restored = state != null && state.getBoolean("demoMode") == demoMode ? state : null;
        page = restored == null ? OVERVIEW : restored.getInt("page");
        returnFromSettings = restored == null ? OVERVIEW : restored.getInt("returnFromSettings");
        historyFilter = HistoryFilter.restore(restored == null ? null : restored.getBundle("historyFilter"));
        if (getIntent().hasExtra(EXTRA_CATEGORY)) page = LIMITS;
        vm = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull @Override public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
                return Objects.requireNonNull(modelClass.cast(new FinanceViewModel(getApplication(), demoMode)));
            }
        }).get(demoMode ? "demo" : "personal", FinanceViewModel.class);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (page == SETTINGS) {
                    selectPage(returnFromSettings);
                } else if (demoMode) {
                    switchWorkspace(false);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
        showHome();
        vm.accounts.observe(this, data -> {
            accounts = data;
            accountsLoaded = true;
            render();
        });
        vm.categories.observe(this, data -> {
            categories = data;
            categoriesLoaded = true;
            render();
            openNotificationTarget();
            if (!demoMode) showLegacyNotice(data);
        });
        vm.uncategorized.observe(this, data -> {
            uncategorized = data;
            if (page == OVERVIEW) render();
        });
        vm.history.observe(this, historyScreen::showEntries);
        vm.recent.observe(this, rows -> {
            recent = rows;
            if (page == OVERVIEW) render();
        });
        vm.demoReady.observe(this, ready -> refreshSettings());
        vm.generatingDemo.observe(this, running -> refreshSettings());
        vm.demoError.observe(this, error -> refreshSettings());
        if (page == HISTORY) applyHistoryFilter(historyFilter);
        if (restored != null) scroll.post(() -> scroll.scrollTo(0, restored.getInt("scroll")));
        openNotificationTarget();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("page", page);
        state.putInt("returnFromSettings", returnFromSettings);
        state.putBoolean("demoMode", demoMode);
        state.putInt("scroll", scroll.getScrollY());
        state.putBundle("historyFilter", historyFilter.save());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (demoMode && isNotification(intent)) {
            setIntent(intent);
            recreate();
        } else if (isNotification(intent)) {
            setIntent(intent);
            openNotificationTarget();
        }
    }

    private static boolean isNotification(Intent intent) {
        return intent.hasExtra(EXTRA_CATEGORY) || intent.getBooleanExtra(EXTRA_PAYMENTS, false);
    }

    private void switchWorkspace(boolean toDemo) {
        setIntent(new Intent(this, MainActivity.class).putExtra(EXTRA_DEMO, toDemo));
        recreate();
    }

    private void refreshSettings() {
        if (page == SETTINGS) render();
    }

    private void openNotificationTarget() {
        Intent intent = getIntent();
        if (intent.hasExtra(EXTRA_CATEGORY) && categoriesLoaded) {
            long id = intent.getLongExtra(EXTRA_CATEGORY, -1);
            intent.removeExtra(EXTRA_CATEGORY);
            selectPage(LIMITS);
            for (CategoryDetails category : categories) {
                if (category.category.id == id) {
                    categoryDetails(category);
                    break;
                }
            }
        }
        if (intent.getBooleanExtra(EXTRA_PAYMENTS, false)) {
            intent.removeExtra(EXTRA_PAYMENTS);
            selectPage(OVERVIEW);
            reminderMenu();
        }
    }
    private void showLegacyNotice(List<CategoryDetails> data) {
        if (getPreferences(MODE_PRIVATE).getBoolean("legacy_balance_notice", false))
            return;
        boolean legacy = false;
        for (CategoryDetails c : data)
            for (Operation o : c.operations)
                if (!o.appliedToBalance) {
                    legacy = true;
                    break;
                }
        if (!legacy)
            return;
        getPreferences(MODE_PRIVATE).edit().putBoolean("legacy_balance_notice", true).apply();
        new AlertDialog.Builder(this)
            .setTitle("Укажите остатки счетов")
            .setMessage("Раньше приложение не хранило остатки. Сохранённые расходы остались в истории, но не "
                        + "учитываются в остатке. В каждом счёте выберите «Пополнить счёт» и укажите его "
                        + "текущий фактический остаток.")
            .setPositiveButton("Понятно", null)
            .show();
    }
    private TextView text(String s, int size) {
        TextView v = FinanceStyle.label(this, s, size, FinanceStyle.INK, size >= 18);
        v.setPadding(0, FinanceStyle.dp(this, 6), 0, FinanceStyle.dp(this, 6));
        return v;
    }
    private void showHome() {
        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(FinanceStyle.BACKGROUND);
        WindowCompat.getInsetsController(window, root).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(window, root).setAppearanceLightNavigationBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            root.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        int gutter = FinanceStyle.dp(this, 20);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(gutter, FinanceStyle.dp(this, 8), gutter, FinanceStyle.dp(this, 8));
        headerTitle = FinanceStyle.label(this, "", 27, FinanceStyle.INK, true);
        headerTitle.setLetterSpacing(-0.03f);
        header.addView(headerTitle, new LinearLayout.LayoutParams(0, -2, 1));
        headerAction = new ImageButton(this);
        headerAction.setScaleType(ImageView.ScaleType.CENTER);
        headerAction.setImageTintList(ColorStateList.valueOf(FinanceStyle.PRIMARY));
        headerAction.setBackground(FinanceStyle.selectable(this, FinanceStyle.SURFACE, 16));
        headerAction.setOnClickListener(view -> {
            if (page == SETTINGS) selectPage(returnFromSettings);
            else {
                returnFromSettings = page;
                selectPage(SETTINGS);
            }
        });
        header.addView(headerAction, new LinearLayout.LayoutParams(FinanceStyle.dp(this, 48), FinanceStyle.dp(this, 48)));
        root.addView(header);

        if (demoMode) {
            LinearLayout demo = FinanceStyle.column(this, FinanceStyle.SURFACE, 8);
            demo.setOrientation(LinearLayout.HORIZONTAL);
            demo.setGravity(Gravity.CENTER_VERTICAL);
            demo.setPadding(FinanceStyle.dp(this, 14), 0, FinanceStyle.dp(this, 3), 0);
            demo.addView(FinanceStyle.label(this, "Демо-режим", 14, FinanceStyle.PRIMARY, true),
                    new LinearLayout.LayoutParams(0, -2, 1));
            demo.addView(FinanceStyle.action(this, "Выйти", false, () -> switchWorkspace(false)));
            LinearLayout.LayoutParams banner = new LinearLayout.LayoutParams(-1, -2);
            banner.setMargins(gutter, 0, gutter, FinanceStyle.dp(this, 6));
            root.addView(demo, banner);
        }

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        body = FinanceStyle.column(this, FinanceStyle.BACKGROUND, 0);
        body.setPadding(gutter, FinanceStyle.dp(this, 10), gutter, FinanceStyle.dp(this, 22));
        scroll.addView(body);
        historyScreen = new HistoryScreen(this, () -> HistoryFilterDialog.show(this, historyFilter, accounts,
                categories, this::applyHistoryFilter), () -> applyHistoryFilter(HistoryFilter.all()),
                this::money, this::openHistoryEntry);
        root.addView(historyScreen, new LinearLayout.LayoutParams(-1, 0, 1));
        navigation = new FinanceNavigation(this, this::selectPage);
        root.addView(navigation, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        render();
    }

    private void selectPage(int destination) {
        if (page == destination)
            return;
        page = destination;
        render();
        if (page == HISTORY) applyHistoryFilter(historyFilter);
        else scroll.scrollTo(0, 0);
    }

    private void button(LinearLayout parent, String title, Runnable action) {
        FinanceStyle.addCard(parent, FinanceStyle.action(this, title, false, action));
    }

    private void render() {
        boolean settings = page == SETTINGS;
        headerTitle.setText(settings ? "Настройки" : "Мои финансы");
        headerAction.setImageResource(settings ? R.drawable.ic_finance_back : R.drawable.ic_finance_settings);
        headerAction.setContentDescription(settings ? "Назад из настроек" : "Настройки");
        navigation.select(page);
        navigation.setVisibility(settings ? View.GONE : View.VISIBLE);
        boolean showingHistory = page == HISTORY;
        scroll.setVisibility(showingHistory ? View.GONE : View.VISIBLE);
        historyScreen.setVisibility(showingHistory ? View.VISIBLE : View.GONE);
        if (showingHistory) {
            historyScreen.showFilter(historyFilter, historyFilterDescription());
            return;
        }
        body.removeAllViews();
        if (settings) {
            renderSettings();
        } else if (!accountsLoaded || !categoriesLoaded) {
            body.addView(text("Загрузка…", 15));
        } else if (page == ACCOUNTS) {
            renderAccounts();
        } else if (page == LIMITS) {
            renderLimits();
        } else {
            renderOverview();
        }
    }

    private void renderOverview() {
        long now = System.currentTimeMillis();
        long month = startOfMonth(now);
        BigInteger spent = monthlyExpenses(uncategorized, month, now);
        for (CategoryDetails category : categories) spent = spent.add(monthlyExpenses(category.operations, month, now));
        BigInteger balance = BigInteger.ZERO;
        for (Account account : accounts) {
            if (!account.closed)
                balance = balance.add(BigInteger.valueOf(account.balance));
        }

        LinearLayout summary = FinanceStyle.column(this, FinanceStyle.HERO, 22);
        android.graphics.drawable.GradientDrawable gradient = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{FinanceStyle.HERO, 0xFF463788});
        gradient.setCornerRadius(FinanceStyle.dp(this, 28));
        summary.setBackground(gradient);
        summary.addView(FinanceStyle.label(this, "На активных счетах", 15, FinanceStyle.ON_HERO, false));
        FinanceStyle.addSpace(summary, 5);
        TextView amount = FinanceStyle.label(this, money(balance), 36, FinanceStyle.WHITE, true);
        amount.setLetterSpacing(-0.035f);
        summary.addView(amount);
        FinanceStyle.addSpace(summary, 16);
        View separator = new View(this);
        separator.setBackgroundColor(0x55DFD8FF);
        summary.addView(separator, new LinearLayout.LayoutParams(-1, FinanceStyle.dp(this, 1)));
        FinanceStyle.addSpace(summary, 12);
        LinearLayout monthly = new LinearLayout(this);
        monthly.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout metric = new LinearLayout(this);
        metric.setOrientation(LinearLayout.VERTICAL);
        metric.addView(FinanceStyle.label(this, "Расходы за месяц", 13, FinanceStyle.ON_HERO, false));
        metric.addView(FinanceStyle.label(this, money(spent), 21, FinanceStyle.WHITE, true));
        monthly.addView(metric, new LinearLayout.LayoutParams(0, -2, 1));
        TextView period = FinanceStyle.label(this, new SimpleDateFormat("LLLL yyyy", RUSSIAN)
                .format(new Date(now)), 12, FinanceStyle.WHITE, true);
        period.setPadding(FinanceStyle.dp(this, 10), FinanceStyle.dp(this, 5),
                FinanceStyle.dp(this, 10), FinanceStyle.dp(this, 5));
        period.setBackground(FinanceStyle.shape(0x30FFFFFF, 14, this));
        monthly.addView(period);
        summary.addView(monthly);
        FinanceStyle.addCard(body, summary);

        if (activeAccounts(-1).isEmpty()) {
            emptyCard("Добавьте первый счёт", "Пополните его, чтобы записывать расходы.", "Создать счёт",
                    () -> nameDialog(true));
        } else {
            FinanceStyle.addSpace(body, 9);
            renderQuickActions();
        }
        FinanceCharts.add(body, categories, uncategorized, now, month, this::money);
        renderRecent();
    }

    private void renderQuickActions() {
        LinearLayout row = new LinearLayout(this);
        quickAction(row, R.drawable.ic_finance_expense, "Расход", true, this::addExpense);
        quickAction(row, R.drawable.ic_finance_deposit, "Пополнить", false,
                () -> chooseAccount("Пополнить счёт", this::depositDialog));
        quickAction(row, R.drawable.ic_finance_transfer, "Перевести", false,
                () -> chooseAccount("Перевод со счёта", account -> transferDialog(account, false)));
        FinanceStyle.addCard(body, row);
    }

    private void quickAction(LinearLayout row, int icon, String label, boolean primary, Runnable action) {
        LinearLayout card = FinanceStyle.column(this, FinanceStyle.WHITE, 10);
        card.setGravity(Gravity.CENTER);
        ImageView badge = FinanceStyle.icon(this, icon, primary ? FinanceStyle.WHITE : FinanceStyle.PRIMARY);
        badge.setBackground(FinanceStyle.shape(primary ? FinanceStyle.PRIMARY : FinanceStyle.SURFACE, 14, this));
        card.addView(badge, new LinearLayout.LayoutParams(FinanceStyle.dp(this, 42), FinanceStyle.dp(this, 42)));
        FinanceStyle.addSpace(card, 7);
        TextView name = FinanceStyle.label(this, label, 13, FinanceStyle.INK, true);
        name.setGravity(Gravity.CENTER);
        card.addView(name);
        FinanceStyle.cardAction(card, action);
        card.setContentDescription(primary ? "Добавить расход" : label);
        LinearLayout.LayoutParams item = new LinearLayout.LayoutParams(0, -1, 1);
        if (row.getChildCount() > 0) item.leftMargin = FinanceStyle.dp(this, 8);
        row.addView(card, item);
    }

    private void chooseAccount(String title, java.util.function.Consumer<Account> action) {
        List<Account> options = activeAccounts(-1);
        if (options.isEmpty()) return;
        if (options.size() == 1) {
            action.accept(options.get(0));
            return;
        }
        String[] names = new String[options.size()];
        for (int i = 0; i < options.size(); i++) {
            Account account = options.get(i);
            names[i] = account.name + " · " + money(account.balance);
        }
        new AlertDialog.Builder(this).setTitle(title)
                .setItems(names, (dialog, selected) -> action.accept(options.get(selected))).show();
    }

    private void renderRecent() {
        if (recent.isEmpty()) return;
        FinanceStyle.addSpace(body, 9);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(FinanceStyle.label(this, "Последние операции", 19, FinanceStyle.INK, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(FinanceStyle.action(this, "Все операции", false,
                () -> openFilteredHistory(HistoryFilter.all())));
        FinanceStyle.addCard(body, header);
        LinearLayout list = FinanceStyle.column(this, FinanceStyle.WHITE, 6);
        for (HistoryEntry entry : recent) {
            LinearLayout row = FinanceStyle.column(this, FinanceStyle.WHITE, 10);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            boolean expense = entry.kind == HistoryEntry.EXPENSE;
            boolean deposit = entry.kind == HistoryEntry.DEPOSIT;
            String label = entry.description.isEmpty() ? "Расход" : entry.description;
            int icon = expense ? R.drawable.ic_finance_expense : deposit ? R.drawable.ic_finance_deposit : R.drawable.ic_finance_transfer;
            ImageView marker = FinanceStyle.icon(this, icon, FinanceStyle.PRIMARY);
            marker.setBackground(FinanceStyle.shape(FinanceStyle.SURFACE, 12, this));
            row.addView(marker, new LinearLayout.LayoutParams(FinanceStyle.dp(this, 36), FinanceStyle.dp(this, 36)));
            TextView transaction = FinanceStyle.label(this, label, 15, FinanceStyle.INK, true);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1);
            labelParams.leftMargin = FinanceStyle.dp(this, 9);
            labelParams.rightMargin = FinanceStyle.dp(this, 8);
            row.addView(transaction, labelParams);
            String sign = expense ? "−" : deposit ? "+" : "";
            int color = expense ? FinanceStyle.NEGATIVE : deposit ? FinanceStyle.POSITIVE : FinanceStyle.INK;
            row.addView(FinanceStyle.label(this, sign + money(entry.amount), 15, color, true));
            FinanceStyle.cardAction(row, () -> openHistoryEntry(entry));
            list.addView(row);
        }
        FinanceStyle.addCard(body, list);
    }

    private void renderSettings() {
        LinearLayout demo = FinanceStyle.column(this, FinanceStyle.WHITE, 18);
        demo.addView(FinanceStyle.label(this, "Демоданные", 20, FinanceStyle.INK, true));
        FinanceStyle.addSpace(demo, 6);
        demo.addView(FinanceStyle.label(this,
                "10 000 операций за полтора года: расходы, пополнения и переводы по нескольким счетам.",
                15, FinanceStyle.MUTED, false));
        FinanceStyle.addSpace(demo, 12);
        if (demoMode) {
            demo.addView(FinanceStyle.action(this, "Вернуться к личным данным", true, () -> switchWorkspace(false)));
        } else {
            Boolean ready = vm.demoReady.getValue();
            boolean running = Boolean.TRUE.equals(vm.generatingDemo.getValue());
            String action = running ? "Создаём операции…" : ready == null ? "Проверяем данные…"
                    : ready ? "Открыть демоданные" : "Сгенерировать 10 000 операций";
            Button generate = FinanceStyle.action(this, action, true, () -> {
                if (Boolean.TRUE.equals(vm.demoReady.getValue())) switchWorkspace(true);
                else vm.generateDemo();
            });
            generate.setEnabled(ready != null && !running);
            demo.addView(generate);
            if (running) {
                FinanceStyle.addSpace(demo, 8);
                ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                progress.setIndeterminate(true);
                demo.addView(progress);
            }
            String error = vm.demoError.getValue();
            if (error != null) {
                FinanceStyle.addSpace(demo, 8);
                demo.addView(FinanceStyle.label(this, "Не удалось создать демоданные. " + error, 14,
                        FinanceStyle.NEGATIVE, false));
            }
        }
        FinanceStyle.addCard(body, demo);
        if (!demoMode) {
            LinearLayout reminders = FinanceStyle.column(this, FinanceStyle.WHITE, 18);
            reminders.addView(cardTitle("Напоминания"));
            FinanceStyle.cardAction(reminders, this::reminderMenu);
            FinanceStyle.addCard(body, reminders);
        }
    }

    private void renderAccounts() {
        body.addView(text("Счета и карты", 23));
        if (accounts.isEmpty()) {
            emptyCard("Пока нет счетов", "Добавьте счёт или карту для учёта расходов.", "Создать счёт",
                () -> nameDialog(true));
            return;
        }
        FinanceStyle.addCard(body, FinanceStyle.action(this, "+  Новый счёт", true, () -> nameDialog(true)));
        for (Account account : accounts) {
            LinearLayout card = FinanceStyle.column(this, FinanceStyle.WHITE, 16);
            card.addView(cardTitle(account.name));
            if (account.closed) {
                card.addView(FinanceStyle.label(this, "Счёт закрыт", 14, FinanceStyle.MUTED, false));
            } else {
                card.addView(FinanceStyle.label(this, money(account.balance), 24, FinanceStyle.INK, true));
                String expiry = expiryStatus(account);
                if (!expiry.isEmpty()) {
                    FinanceStyle.addSpace(card, 5);
                    card.addView(FinanceStyle.label(
                        this, expiry, 14, expiry.startsWith("▲") ? 0xFF875000 : FinanceStyle.MUTED, true));
                }
            }
            FinanceStyle.cardAction(card, () -> accountActions(account));
            FinanceStyle.addCard(body, card);
        }
    }

    private void renderLimits() {
        body.addView(text("Категории и лимиты", 23));
        if (categories.isEmpty()) {
            emptyCard("Пока нет категорий", "Добавьте категорию, чтобы отслеживать расходы по ней.",
                "Создать категорию", () -> nameDialog(false));
            return;
        }
        FinanceStyle.addCard(
            body, FinanceStyle.action(this, "+  Новая категория", true, () -> nameDialog(false)));
        long now = System.currentTimeMillis();
        long month = startOfMonth(now);
        for (CategoryDetails category : categories) {
            BigInteger spent = monthlyExpenses(category.operations, month, now);
            Budget budget = category.budgets.isEmpty() ? null : category.budgets.get(0);
            LinearLayout card = FinanceStyle.column(this, FinanceStyle.WHITE, 16);
            card.addView(cardTitle(category.category.name));
            FinanceStyle.addSpace(card, 7);
            card.addView(FinanceStyle.label(this, money(spent), 22, FinanceStyle.INK, true));
            if (budget == null || budget.amount <= 0) {
                card.addView(
                    FinanceStyle.label(this, "За месяц · лимит не задан", 14, FinanceStyle.MUTED, false));
            } else {
                addBudgetProgress(card, spent, budget);
            }
            FinanceStyle.cardAction(card, () -> categoryDetails(category));
            FinanceStyle.addCard(body, card);
        }
    }

    private void addBudgetProgress(LinearLayout card, BigInteger spent, Budget budget) {
        BudgetCalculator.Level level = BudgetCalculator.level(spent, budget.amount, budget.warningPercent);
        int color = level == BudgetCalculator.Level.EXCEEDED ? 0xFFAA2B24
            : level == BudgetCalculator.Level.WARNING        ? 0xFF875000
                                                             : FinanceStyle.PRIMARY;
        String status = level == BudgetCalculator.Level.EXCEEDED ? "●  Лимит превышен"
            : level == BudgetCalculator.Level.WARNING            ? "▲  Приближение к лимиту"
                                                                 : "✓  В пределах лимита";
        BigInteger limit = BigInteger.valueOf(budget.amount);
        BigInteger percent = spent.multiply(BigInteger.valueOf(100)).divide(limit);
        card.addView(
            FinanceStyle.label(this, "Из " + money(limit) + " на месяц", 14, FinanceStyle.MUTED, false));
        FinanceStyle.addSpace(card, 9);

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        ClipDrawable fill =
            new ClipDrawable(FinanceStyle.shape(color, 4, this), Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable track = new LayerDrawable(
            new android.graphics.drawable.Drawable[] {FinanceStyle.shape(FinanceStyle.SURFACE, 4, this), fill});
        track.setId(0, android.R.id.background);
        track.setId(1, android.R.id.progress);
        progress.setProgressDrawable(track);
        progress.setProgress(percent.max(BigInteger.ZERO).min(BigInteger.valueOf(100)).intValue());
        progress.setContentDescription("Использовано " + percent + " процентов лимита");
        card.addView(progress, new LinearLayout.LayoutParams(-1, FinanceStyle.dp(this, 7)));

        FinanceStyle.addSpace(card, 9);
        card.addView(FinanceStyle.label(this, status, 14, color, true));
        BigInteger remainder = limit.subtract(spent);
        String remainderLabel = remainder.signum() < 0 ? "Сверх лимита  " : "Доступно  ";
        card.addView(
            FinanceStyle.label(this, remainderLabel + money(remainder.abs()), 14, FinanceStyle.MUTED, false));
    }

    private LinearLayout cardTitle(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(FinanceStyle.label(this, title, 18, FinanceStyle.INK, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(FinanceStyle.label(this, "›", 23, FinanceStyle.PRIMARY, true));
        return row;
    }

    private void emptyCard(String title, String description, String action, Runnable onClick) {
        LinearLayout card = FinanceStyle.column(this, FinanceStyle.WHITE, 16);
        card.addView(FinanceStyle.label(this, title, 17, FinanceStyle.INK, true));
        FinanceStyle.addSpace(card, 4);
        card.addView(FinanceStyle.label(this, description, 14, FinanceStyle.MUTED, false));
        FinanceStyle.addSpace(card, 12);
        card.addView(FinanceStyle.action(this, action, false, onClick));
        FinanceStyle.addCard(body, card);
    }

    private static long startOfMonth(long at) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(at);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static BigInteger monthlyExpenses(List<Operation> operations, long start, long end) {
        BigInteger spent = BigInteger.ZERO;
        for (Operation operation : operations) {
            if (operation.createdAt >= start && operation.createdAt <= end) {
                spent = spent.add(BigInteger.valueOf(operation.amount));
            }
        }
        return spent;
    }

    private String money(long cents) {
        return money(BigInteger.valueOf(cents));
    }

    private String money(BigInteger cents) {
        return NumberFormat.getCurrencyInstance(RUSSIAN).format(new BigDecimal(cents, 2));
    }

    private EditText input(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setTextColor(FinanceStyle.INK);
        e.setHintTextColor(FinanceStyle.MUTED);
        e.setBackground(FinanceStyle.shape(0xFFF1F5F6, 12, this));
        int p = FinanceStyle.dp(this, 14);
        e.setPadding(p, p, p, p);
        e.setMinHeight(FinanceStyle.dp(this, 52));
        e.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(200)});
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = FinanceStyle.dp(this, 12);
        e.setLayoutParams(lp);
        return e;
    }
    private LinearLayout form() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        int p = FinanceStyle.dp(this, 20);
        box.setPadding(p, FinanceStyle.dp(this, 8), p, FinanceStyle.dp(this, 8));
        return box;
    }
    private ScrollView fieldForm(EditText field) {
        LinearLayout fields = form();
        fields.addView(field);
        return scrollForm(fields);
    }

    private ScrollView scrollForm(LinearLayout fields) {
        ScrollView formScroll = new ScrollView(this);
        formScroll.setFillViewport(false);
        formScroll.addView(fields);
        return formScroll;
    }

    private void executeDialog(AlertDialog dialog, Runnable task, java.util.function.Consumer<String> result) {
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        Button cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        positive.setEnabled(false);
        if (cancel != null)
            cancel.setEnabled(false);
        dialog.setCancelable(false);
        vm.repository.execute(task, error -> {
            if (isFinishing() || isDestroyed() || !dialog.isShowing())
                return;
            positive.setEnabled(true);
            if (cancel != null)
                cancel.setEnabled(true);
            dialog.setCancelable(true);
            result.accept(error);
        });
    }

    private void saveDialog(AlertDialog dialog, Runnable save) {
        dialog.setOnShowListener(
            owner -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> save.run()));
        dialog.show();
    }

    private void nameDialog(boolean account) {
        LinearLayout box = form();
        TextView label = FinanceStyle.label(this, "Название", 14, FinanceStyle.INK, true);
        box.addView(label);
        FinanceStyle.addSpace(box, 6);
        EditText e = input(account ? "Например, Основная карта" : "Например, Продукты");
        e.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(60)});
        box.addView(e);
        MonthYearField expiry = new MonthYearField(this, "");
        if (account)
            box.addView(expiry);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle(account ? "Новый счёт" : "Новая категория")
                                 .setView(scrollForm(box))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton("Сохранить", null)
                                 .create();
        saveDialog(dialog, () -> {
            String n = e.getText().toString().trim(), ex = expiry.getValue();
            if (n.isEmpty()) {
                e.setError("Введите название");
                return;
            }
            executeDialog(dialog,
                ()
                    -> {
                    if (account) {
                        Account a = new Account();
                        a.name = n;
                        a.expiry = ex;
                        vm.repository.dao.createAccount(a);
                    } else {
                        Category c = new Category();
                        c.name = n;
                        vm.repository.dao.addCategory(c);
                    }
                },
                err -> {
                    if (err != null)
                        toast(err);
                    else
                        dialog.dismiss();
                });
        });
    }
    private String expiryStatus(Account a) {
        if (a.closed || a.expiry == null || a.expiry.isEmpty())
            return "";
        if (!a.expiry.matches("[0-9]{4}-[0-9]{2}"))
            return "▲ Уточните срок карты";
        Calendar c = Calendar.getInstance();
        int now = c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH);
        int exp = Integer.parseInt(a.expiry.substring(0, 4)) * 12 + Integer.parseInt(a.expiry.substring(5)) - 1;
        int remaining = exp - now;
        if (remaining < 0)
            return "▲ Срок карты истёк · " + a.expiry;
        if (remaining <= 2)
            return "▲ Срок карты заканчивается · " + a.expiry;
        return "Срок карты · " + a.expiry;
    }
    private List<Account> activeAccounts(long except) {
        List<Account> list = new ArrayList<>();
        for (Account a : accounts)
            if (!a.closed && a.id != except)
                list.add(a);
        return list;
    }
    private void accountActions(Account a) {
        if (a.closed) {
            new AlertDialog.Builder(this)
                .setTitle(a.name)
                .setMessage("Счёт закрыт. Все его операции доступны в истории.")
                .setPositiveButton("История счёта", (d, w) -> showAccountHistory(a))
                .setNegativeButton("Закрыть", null)
                .show();
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle(a.name + " · " + money(a.balance))
            .setItems(new String[] {"Пополнить счёт", "Перевести на другой счёт", "Изменить название и срок",
                          "История счёта", "Закрыть счёт"},
                (d, i) -> {
                    if (i == 0)
                        depositDialog(a);
                    else if (i == 1)
                        transferDialog(a, false);
                    else if (i == 2)
                        editAccount(a);
                    else if (i == 3)
                        showAccountHistory(a);
                    else
                        closeAccount(a);
                })
            .show();
    }
    private void editAccount(Account a) {
        LinearLayout box = form();
        box.addView(FinanceStyle.label(this, "Название", 14, FinanceStyle.INK, true));
        FinanceStyle.addSpace(box, 6);
        EditText name = input("Название счёта");
        name.setText(a.name);
        name.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(60)});
        box.addView(name);
        MonthYearField expiry = new MonthYearField(this, a.expiry);
        box.addView(expiry);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle("Изменить счёт")
                                 .setView(scrollForm(box))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton("Сохранить", null)
                                 .create();
        saveDialog(dialog, () -> {
            String n = name.getText().toString().trim(), ex = expiry.getValue();
            if (n.isEmpty()) {
                name.setError("Введите название");
                return;
            }
            executeDialog(dialog, () -> vm.repository.dao.editAccount(a.id, n, ex), err -> {
                if (err == null)
                    dialog.dismiss();
                else
                    toast(err);
            });
        });
    }
    private void depositDialog(Account a) {
        EditText e = input("Сумма в рублях");
        e.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        AlertDialog dialog =
            new AlertDialog.Builder(this)
                .setTitle("Пополнить · " + a.name)
                .setMessage("Укажите поступившую сумму. Это запись в приложении, а не банковская операция.")
                .setView(fieldForm(e))
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null)
                .create();
        saveDialog(dialog, () -> {
            Long n = amount(e);
            if (n == null)
                return;
            executeDialog(dialog, () -> vm.repository.dao.deposit(a.id, n), err -> {
                if (err == null)
                    dialog.dismiss();
                else
                    toast(err);
            });
        });
    }
    private void closeAccount(Account a) {
        if (a.balance == 0) {
            new AlertDialog.Builder(this)
                .setTitle("Закрыть счёт?")
                .setMessage("Счёт будет закрыт, а история операций сохранится.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Закрыть счёт",
                    (d, w)
                        -> vm.repository.execute(()
                                                     -> vm.repository.dao.closeEmpty(a.id),
                            err -> {
                                if (err != null)
                                    toast(err);
                                else
                                    toast("Счёт закрыт");
                            }))
                .show();
        } else
            transferDialog(a, true);
    }
    private void transferDialog(Account a, boolean close) {
        List<Account> targets = activeAccounts(a.id);
        if (targets.isEmpty()) {
            new AlertDialog.Builder(this)
                .setTitle(close ? "Нельзя закрыть счёт" : "Нет другого счёта")
                .setMessage(close ? "На счёте есть " + money(a.balance)
                            + ". Добавьте другой счёт и переведите на него остаток перед закрытием."
                                  : "Добавьте ещё один счёт для перевода.")
                .setPositiveButton("Понятно", null)
                .show();
            return;
        }
        LinearLayout box = form();
        TextView hint = text(close ? "Чтобы закрыть счёт, переведите весь остаток: " + money(a.balance)
                                   : "Доступно: " + money(a.balance),
            15);
        box.addView(hint);
        Spinner target = new Spinner(this);
        List<String> names = new ArrayList<>();
        for (Account b : targets) names.add(b.name + " · " + money(b.balance));
        target.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        box.addView(target);
        EditText sum = input("Сумма в рублях");
        sum.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (!close)
            box.addView(sum);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle(close ? "Перевод и закрытие" : "Перевод между счетами")
                                 .setView(scrollForm(box))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton(close ? "Перевести и закрыть" : "Перевести", null)
                                 .create();
        saveDialog(dialog, () -> {
            Long n = close ? a.balance : amount(sum);
            if (n == null)
                return;
            long id = targets.get(target.getSelectedItemPosition()).id;
            executeDialog(dialog, () -> vm.repository.dao.transfer(a.id, id, n, close), err -> {
                if (err == null) {
                    dialog.dismiss();
                    toast(close ? "Остаток переведён, счёт закрыт" : "Перевод сохранён");
                } else
                    toast(err);
            });
        });
    }
    private void showAccountHistory(Account account) {
        openFilteredHistory(new HistoryFilter(account.id, HistoryFilter.ALL, 0, HistoryFilter.ALL_DATES, 0, 0));
    }

    private void openFilteredHistory(HistoryFilter filter) {
        historyFilter = filter;
        if (page == HISTORY) applyHistoryFilter(filter);
        else selectPage(HISTORY);
    }

    private void applyHistoryFilter(HistoryFilter filter) {
        historyFilter = filter;
        historyScreen.showFilter(filter, historyFilterDescription());
        historyScreen.loading();
        vm.filterHistory(filter);
    }

    private String historyFilterDescription() {
        List<String> selected = new ArrayList<>();
        if (historyFilter.period == HistoryFilter.CUSTOM) {
            selected.add(HistoryScreen.dateLabel(historyFilter.start) + " — "
                    + HistoryScreen.dateLabel(HistoryFilter.previousDay(historyFilter.end)));
        } else if (historyFilter.period != HistoryFilter.ALL_DATES) {
            selected.add(HistoryFilter.PERIODS[historyFilter.period]);
        }
        if (historyFilter.kind != 0) selected.add(HistoryScreen.KINDS[historyFilter.kind]);
        for (Account account : accounts) {
            if (account.id == historyFilter.accountId) selected.add(account.name);
        }
        if (historyFilter.categoryId == HistoryFilter.UNCATEGORIZED) {
            selected.add(HistoryScreen.UNCATEGORIZED);
        } else {
            for (CategoryDetails category : categories) {
                if (category.category.id == historyFilter.categoryId) selected.add(category.category.name);
            }
        }
        return selected.isEmpty() ? "Все даты · Все счета" : String.join(" · ", selected);
    }

    private void openHistoryEntry(HistoryEntry entry) {
        if (entry.kind == HistoryEntry.EXPENSE) {
            Operation expense = new Operation();
            expense.id = entry.id;
            expense.accountId = entry.accountId;
            expense.categoryId = entry.categoryId;
            expense.createdAt = entry.createdAt;
            expense.amount = entry.amount;
            expense.note = entry.description;
            expense.appliedToBalance = entry.appliedToBalance;
            expenseActions(expense);
            return;
        }
        String route = entry.kind == HistoryEntry.DEPOSIT ? entry.destinationName
                : entry.accountName + " → " + entry.destinationName;
        new AlertDialog.Builder(this).setTitle(entry.description)
                .setMessage(money(entry.amount) + "\n" + route + "\n" + HistoryScreen.dateLabel(entry.createdAt))
                .setPositiveButton("Закрыть", null).show();
    }

    private void categoryDetails(CategoryDetails d) {
        final AlertDialog[] parent = {null};
        LinearLayout box = form();
        button(box, "Месячный лимит", () -> {
            parent[0].dismiss();
            limitDialog(d);
        });
        button(box, "Переименовать категорию", () -> {
            parent[0].dismiss();
            renameCategory(d.category);
        });
        button(box, "Удалить категорию", () -> {
            parent[0].dismiss();
            confirm("Удалить категорию и её лимит? Категория с операциями не может быть удалена.",
                () -> vm.repository.execute(() -> vm.repository.dao.removeCategory(d.category), err -> {
                    if (err != null)
                        toast(err);
                }));
        });
        button(box, "История категории", () -> {
            parent[0].dismiss();
            openFilteredHistory(new HistoryFilter(HistoryFilter.ALL, d.category.id,
                    HistoryEntry.EXPENSE, HistoryFilter.ALL_DATES, 0, 0));
        });
        parent[0] = new AlertDialog.Builder(this)
                        .setTitle(d.category.name)
                        .setView(scrollForm(box))
                        .setPositiveButton("Закрыть", null)
                        .create();
        parent[0].show();
    }
    private void expenseActions(Operation expense) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                                         .setTitle(expense.note.isEmpty() ? "Расход" : expense.note)
                                         .setMessage("Сумма — " + money(expense.amount))
                                         .setNegativeButton("Закрыть", null);
        boolean closed = false;
        for (Account account : accounts) {
            if (account.id == expense.accountId) {
                closed = account.closed;
                break;
            }
        }
        if (expense.appliedToBalance && closed) {
            dialog.setMessage(
                "Сумма — " + money(expense.amount) + "\n\nСчёт закрыт. Расход доступен для просмотра.");
        } else {
            dialog.setNeutralButton("Удалить",
                (dismissed, which)
                    -> confirm(expense.appliedToBalance ? "Удалить расход и вернуть сумму на счёт?"
                                                        : "Удалить операцию из истории?",
                        ()
                            -> vm.repository.execute(
                                () -> vm.repository.dao.removeExpense(expense.id), error -> {
                                    if (error != null)
                                        toast(error);
                                    else
                                        toast("Расход удалён");
                                })));
            if (expense.appliedToBalance)
                dialog.setPositiveButton("Изменить", (dismissed, which) -> editExpense(expense));
        }
        dialog.show();
    }

    private void editExpense(Operation o) {
        LinearLayout box = form();
        box.addView(FinanceStyle.label(this, "Сумма, ₽", 14, FinanceStyle.INK, true));
        FinanceStyle.addSpace(box, 6);
        EditText sum = input("Сумма"), note = input("Описание (необязательно)");
        sum.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        sum.setText(java.math.BigDecimal.valueOf(o.amount, 2).toPlainString());
        note.setText(o.note);
        box.addView(sum);
        box.addView(FinanceStyle.label(this, "Описание", 14, FinanceStyle.INK, true));
        FinanceStyle.addSpace(box, 6);
        box.addView(note);
        List<CategoryDetails> options = new ArrayList<>(categories);
        Spinner category = expenseCategoryPicker(options, o.categoryId);
        box.addView(text("Категория", 14));
        box.addView(category);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle("Изменить расход")
                                 .setView(scrollForm(box))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton("Сохранить", null)
                                 .create();
        saveDialog(dialog, () -> {
            Long amount = amount(sum);
            if (amount == null)
                return;
            String description = note.getText().toString().trim();
            int selection = category.getSelectedItemPosition();
            Long categoryId = selection > 0 ? options.get(selection - 1).category.id : null;
            executeDialog(dialog, () -> vm.repository.dao.editExpense(o.id, amount, description, categoryId), err -> {
                if (err == null) {
                    dialog.dismiss();
                    toast("Расход изменён");
                } else
                    toast(err);
            });
        });
    }
    private void renameCategory(Category c) {
        LinearLayout box = form();
        box.addView(FinanceStyle.label(this, "Название", 14, FinanceStyle.INK, true));
        FinanceStyle.addSpace(box, 6);
        EditText e = input("Название категории");
        e.setText(c.name);
        e.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(60)});
        box.addView(e);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle("Категория")
                                 .setView(scrollForm(box))
                                 .setPositiveButton("Сохранить", null)
                                 .setNegativeButton("Отмена", null)
                                 .create();
        saveDialog(dialog, () -> {
            String name = e.getText().toString().trim();
            if (name.isEmpty()) {
                e.setError("Введите название");
                return;
            }
            executeDialog(dialog,
                ()
                    -> { vm.repository.dao.renameCategory(c.id, name); },
                err -> {
                    if (err == null)
                        dialog.dismiss();
                    else
                        toast(err);
                });
        });
    }
    private Long amount(EditText field) {
        String value = field.getText().toString().trim().replace(',', '.');
        try {
            if (value.matches("(?:[0-9]{1,19}(?:\\.[0-9]{0,2})?|\\.[0-9]{1,2})")) {
                long cents = new BigDecimal(value).movePointRight(2).longValueExact();
                if (cents > 0)
                    return cents;
            }
        } catch (ArithmeticException ignored) {
            // The value exceeds the range representable by the ledger.
        }
        field.setError("Введите положительную сумму с точностью до копеек");
        field.requestFocus();
        return null;
    }

    private void limitDialog(CategoryDetails d) {
        EditText e = input("Лимит в рублях");
        e.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (!d.budgets.isEmpty())
            e.setText(BigDecimal.valueOf(d.budgets.get(0).amount, 2).toPlainString());
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle("Месячный лимит · " + d.category.name)
                                 .setView(fieldForm(e))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton("Сохранить", null)
                                 .create();
        saveDialog(dialog, () -> {
            Long n = amount(e);
            if (n == null)
                return;
            Budget b = new Budget();
            b.categoryId = d.category.id;
            b.amount = n;
            if (!d.budgets.isEmpty())
                b.warningPercent = d.budgets.get(0).warningPercent;
            executeDialog(dialog, () -> vm.repository.dao.putBudget(b), err -> {
                if (err == null) {
                    dialog.dismiss();
                    if (!demoMode && getPreferences(MODE_PRIVATE).getBoolean("limit_warnings", true))
                        askNotificationPermission();
                } else
                    toast(err);
            });
        });
    }
    private void addExpense() {
        List<Account> active = activeAccounts(-1);
        List<CategoryDetails> visibleCategories = new ArrayList<>(categories);
        if (active.isEmpty())
            return;
        LinearLayout fields = form();
        List<String> names = new ArrayList<>();
        for (Account account : active) names.add(account.name + " · " + money(account.balance));
        Spinner accountPicker = FinanceStyle.spinner(this, names);
        Spinner categoryPicker = expenseCategoryPicker(visibleCategories, null);
        fields.addView(text("Счёт", 14));
        fields.addView(accountPicker);
        fields.addView(text("Категория", 14));
        fields.addView(categoryPicker);
        FinanceStyle.addSpace(fields, 12);
        EditText sum = input("Сумма в рублях");
        sum.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText note = input("Описание (необязательно)");
        fields.addView(sum);
        fields.addView(note);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle("Новый расход")
                                 .setView(scrollForm(fields))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton("Сохранить", null)
                                 .create();
        saveDialog(dialog, () -> {
            Long cents = amount(sum);
            if (cents == null)
                return;
            int selectedCategory = categoryPicker.getSelectedItemPosition();
            CategoryDetails category = selectedCategory > 0 ? visibleCategories.get(selectedCategory - 1) : null;
            Operation expense = new Operation();
            expense.accountId = active.get(accountPicker.getSelectedItemPosition()).id;
            expense.categoryId = category == null ? null : category.category.id;
            expense.amount = cents;
            expense.note = note.getText().toString().trim();
            String categoryName = category == null ? "" : category.category.name;
            submitExpense(dialog, sum, expense, categoryName, null);
        });
    }

    private void submitExpense(AlertDialog form, EditText amount, Operation expense, String categoryName,
                               SpendResult approval) {
        boolean notificationsEnabled = !demoMode && getPreferences(MODE_PRIVATE).getBoolean("limit_warnings", true);
        SpendResult[] result = new SpendResult[1];
        executeDialog(form, () -> {
            expense.createdAt = System.currentTimeMillis();
            SpendResult outcome = vm.repository.dao.submitExpense(expense, startOfMonth(expense.createdAt), approval);
            result[0] = outcome;
            if (outcome.saved && notificationsEnabled && expense.categoryId != null) {
                String message = outcome.overage.signum() > 0
                        ? "Лимит превышен на " + money(outcome.overage)
                        : outcome.crossed == BudgetCalculator.Level.WARNING ? "Расходы приближаются к лимиту" : null;
                if (message != null) {
                    try {
                        scheduleBudgetAlert(expense.categoryId, categoryName, message);
                    } catch (RuntimeException error) {
                        android.util.Log.w("Finance", "Unable to enqueue a budget notification", error);
                    }
                }
            }
        }, error -> {
            if (error != null) {
                amount.setError(error);
            } else if (result[0].saved) {
                form.dismiss();
                if (result[0].overage.signum() > 0) {
                    toast("Расход записан. Лимит превышен на " + money(result[0].overage));
                }
            } else {
                confirmOverLimit(form, amount, expense, categoryName, result[0]);
            }
        });
    }

    private void confirmOverLimit(AlertDialog form, EditText amount, Operation expense, String category,
                                  SpendResult warning) {
        LinearLayout details = form();
        details.addView(FinanceStyle.label(this, category, 15, FinanceStyle.MUTED, true));
        FinanceStyle.addSpace(details, 5);
        details.addView(FinanceStyle.label(this, "Превышение на " + money(warning.overage),
                20, FinanceStyle.NEGATIVE, true));
        FinanceStyle.addSpace(details, 10);
        details.addView(FinanceStyle.label(this, "Лимит на месяц  " + money(warning.limit)
                + "\nУже потрачено  " + money(warning.spentBefore)
                + "\nПокупка  " + money(expense.amount), 15, FinanceStyle.INK, false));
        FinanceStyle.addSpace(details, 12);
        BigInteger remaining = BigInteger.valueOf(warning.limit).subtract(warning.spentBefore);
        String advice = remaining.signum() > 0
                ? "Чтобы уложиться в бюджет, отложите покупку или уменьшите сумму до " + money(remaining) + "."
                : "Лимит уже исчерпан. Если покупка может подождать, лучше отложить её.";
        details.addView(FinanceStyle.label(this, advice, 15, FinanceStyle.INK, true));
        new AlertDialog.Builder(this)
                .setTitle("Покупка превысит лимит")
                .setView(scrollForm(details))
                .setNegativeButton("Вернуться", null)
                .setPositiveButton("Всё равно записать",
                        (dialog, which) -> submitExpense(form, amount, expense, category, warning))
                .show();
    }

    private Spinner expenseCategoryPicker(List<CategoryDetails> options, Long selected) {
        List<String> labels = new ArrayList<>();
        labels.add(HistoryScreen.UNCATEGORIZED);
        int selection = 0;
        for (CategoryDetails option : options) {
            if (selected != null && option.category.id == selected) selection = labels.size();
            labels.add(option.category.name);
        }
        Spinner picker = FinanceStyle.spinner(this, labels);
        picker.setSelection(selection);
        return picker;
    }

    private void reminderMenu() {
        if (paymentReminders == null) paymentReminders = new PaymentReminders(this);
        LinearLayout contents = form();
        LinearLayout scheduled = new LinearLayout(this);
        scheduled.setOrientation(LinearLayout.VERTICAL);
        AlertDialog menu = new AlertDialog.Builder(this)
                .setTitle("Напоминания")
                .setView(scrollForm(contents))
                .setPositiveButton("Закрыть", null)
                .create();
        FinanceStyle.addCard(contents, FinanceStyle.action(this, "Добавить напоминание о платеже", true,
                () -> reminderDialog(null)));
        contents.addView(scheduled);
        FinanceStyle.addSpace(contents, 12);
        Button warnings = FinanceStyle.action(this, budgetWarningLabel(), false, () -> {});
        warnings.setOnClickListener(view -> {
            boolean enabled = getPreferences(MODE_PRIVATE).getBoolean("limit_warnings", true);
            getPreferences(MODE_PRIVATE).edit().putBoolean("limit_warnings", !enabled).apply();
            warnings.setText(budgetWarningLabel());
            if (enabled) WorkManager.getInstance(this).cancelAllWorkByTag("budget-alert");
            else askNotificationPermission();
        });
        FinanceStyle.addCard(contents, warnings);
        button(contents, "Настройки уведомлений", this::openNotificationSettings);

        LiveData<List<WorkInfo>> source = paymentReminders.observe();
        Observer<List<WorkInfo>> observer = reminders -> renderReminders(scheduled, reminders);
        menu.setOnDismissListener(dialog -> source.removeObserver(observer));
        menu.show();
        source.observe(this, observer);
    }

    private void renderReminders(LinearLayout parent, List<WorkInfo> work) {
        parent.removeAllViews();
        List<WorkInfo> active = new ArrayList<>();
        for (WorkInfo reminder : work) {
            if (!reminder.getState().isFinished()) active.add(reminder);
        }
        active.sort(Comparator.comparingLong(WorkInfo::getNextScheduleTimeMillis));
        parent.addView(text("Запланированные платежи", 18));
        if (active.isEmpty()) {
            parent.addView(FinanceStyle.label(this, "Запланированных напоминаний пока нет", 14,
                    FinanceStyle.MUTED, false));
            return;
        }
        for (WorkInfo reminder : active) {
            String name = paymentReminders.title(reminder);
            if (name.isEmpty()) name = "Напоминание о платеже";
            final String displayName = name;
            LinearLayout card = FinanceStyle.column(this, FinanceStyle.BACKGROUND, 13);
            card.addView(FinanceStyle.label(this, displayName, 16, FinanceStyle.INK, true));
            FinanceStyle.addSpace(card, 4);
            long next = reminder.getNextScheduleTimeMillis();
            String date = next == Long.MAX_VALUE ? "Выполняется" : reminderDate(next);
            String repeat = reminder.getPeriodicityInfo() == null ? "Однократно" : "Каждые 30 дней";
            card.addView(FinanceStyle.label(this, date + " · " + repeat, 14, FinanceStyle.MUTED, false));
            FinanceStyle.addSpace(card, 8);
            LinearLayout actions = new LinearLayout(this);
            actions.addView(FinanceStyle.action(this, "Изменить", false, () -> reminderDialog(reminder)),
                    new LinearLayout.LayoutParams(0, -2, 1));
            Button remove = FinanceStyle.action(this, "Удалить", false, () -> deleteReminder(reminder, displayName));
            remove.setTextColor(FinanceStyle.NEGATIVE);
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, -2, 1);
            position.leftMargin = FinanceStyle.dp(this, 8);
            actions.addView(remove, position);
            card.addView(actions);
            FinanceStyle.addCard(parent, card);
        }
        button(parent, "Удалить все напоминания", () -> confirm("Удалить все напоминания о платежах?",
                () -> vm.repository.execute(() -> updateReminders(null), this::reportReminderRemoval)));
    }

    private void deleteReminder(WorkInfo reminder, String name) {
        confirm("Удалить напоминание «" + name + "»?",
                () -> vm.repository.execute(() -> updateReminders(reminder), this::reportReminderRemoval));
    }

    private void updateReminders(WorkInfo reminder) {
        try {
            if (reminder == null) paymentReminders.deleteAll();
            else paymentReminders.delete(reminder);
        } catch (Exception error) {
            if (error instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new IllegalStateException("Не удалось удалить напоминание", error);
        }
    }

    private void reportReminderRemoval(String error) {
        if (!isFinishing() && !isDestroyed()) toast(error == null ? "Удалено" : error);
    }

    private String budgetWarningLabel() {
        return getPreferences(MODE_PRIVATE).getBoolean("limit_warnings", true)
                ? "Выключить предупреждения о лимитах" : "Включить предупреждения о лимитах";
    }

    private void openNotificationSettings() {
        Intent settings = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", getPackageName(), null));
        if (Build.VERSION.SDK_INT >= 26) {
            settings = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
        }
        startActivity(settings);
    }

    private boolean askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
            && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
            return true;
        }
        return false;
    }

    private void reminderDialog(WorkInfo existing) {
        LinearLayout fields = form();
        fields.addView(text("Название платежа", 14));
        EditText name = input("Например, Интернет");
        name.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(100)});
        fields.addView(name);
        Calendar initial = Calendar.getInstance();
        initial.add(Calendar.HOUR_OF_DAY, 1);
        long next = existing == null ? Long.MAX_VALUE : existing.getNextScheduleTimeMillis();
        long[] selected = {next > System.currentTimeMillis() && next != Long.MAX_VALUE ? next : initial.getTimeInMillis()};
        if (existing != null) name.setText(paymentReminders.title(existing));
        Button when = FinanceStyle.action(this, reminderDate(selected[0]), false, () -> {});
        when.setOnClickListener(view -> pickReminderDate(selected[0], date -> {
            selected[0] = date;
            when.setText(reminderDate(date));
        }));
        fields.addView(text("Дата и время", 14));
        fields.addView(when);
        FinanceStyle.addSpace(fields, 10);
        CheckBox monthly = new CheckBox(this);
        monthly.setText("Повторять каждые 30 дней");
        monthly.setChecked(existing != null && existing.getPeriodicityInfo() != null);
        fields.addView(monthly);
        AlertDialog dialog = new AlertDialog.Builder(this)
                                 .setTitle(existing == null ? "Напоминание о платеже" : "Изменить напоминание")
                                 .setView(scrollForm(fields))
                                 .setNegativeButton("Отмена", null)
                                 .setPositiveButton(existing == null ? "Запланировать" : "Сохранить", null)
                                 .create();
        saveDialog(dialog, () -> {
            String title = name.getText().toString().trim();
            if (title.isEmpty()) {
                name.setError("Введите название платежа");
                return;
            }
            long scheduled = selected[0];
            if (scheduled <= System.currentTimeMillis()) {
                toast("Выберите будущее время");
                return;
            }
            boolean repeat = monthly.isChecked();
            executeDialog(dialog, () -> {
                try {
                    paymentReminders.save(existing, title, scheduled, repeat);
                } catch (IllegalArgumentException error) {
                    throw error;
                } catch (Exception error) {
                    if (error instanceof InterruptedException) Thread.currentThread().interrupt();
                    throw new IllegalStateException("Не удалось сохранить напоминание", error);
                }
            }, error -> {
                if (error != null) {
                    toast(error);
                    return;
                }
                dialog.dismiss();
                if (!askNotificationPermission()) toast("Напоминание сохранено");
            });
        });
    }

    private String reminderDate(long time) {
        return android.text.format.DateFormat.format("dd.MM.yyyy · HH:mm", time).toString();
    }

    private void pickReminderDate(long current, java.util.function.LongConsumer onSave) {
        Calendar selected = Calendar.getInstance();
        selected.setTimeInMillis(current);
        DatePickerDialog dialog = new DatePickerDialog(this,
            (picker, year, month, day)
                -> new TimePickerDialog(this,
                    (clock, hour, minute)
                        -> {
                        Calendar chosen = Calendar.getInstance();
                        chosen.clear();
                        chosen.setLenient(false);
                        chosen.set(year, month, day, hour, minute);
                        try {
                            onSave.accept(chosen.getTimeInMillis());
                        } catch (IllegalArgumentException error) {
                            toast("В это время часы переводятся. Выберите другое время.");
                        }
                    },
                    selected.get(Calendar.HOUR_OF_DAY), selected.get(Calendar.MINUTE), true)
                    .show(),
            selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private void scheduleBudgetAlert(long categoryId, String category, String message) {
        String key = "limit-" + categoryId;
        Data data = new Data.Builder().putString("key", key).putLong("category", categoryId)
                .putString("title", "Лимит · " + category).putString("text", message).build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInputData(data).addTag("budget-alert").build();
        WorkManager.getInstance(this).enqueueUniqueWork(key, ExistingWorkPolicy.REPLACE, request);
    }

    private void confirm(String msg, Runnable action) {
        new AlertDialog.Builder(this)
            .setMessage(msg)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить", (d, w) -> action.run())
            .show();
    }
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
