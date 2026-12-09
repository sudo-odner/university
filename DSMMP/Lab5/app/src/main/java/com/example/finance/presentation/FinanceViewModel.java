package com.example.finance.presentation;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.example.finance.data.Account;
import com.example.finance.data.CategoryDetails;
import com.example.finance.data.FinanceRepository;
import com.example.finance.data.HistoryEntry;
import com.example.finance.data.Operation;
import java.util.List;

public class FinanceViewModel extends AndroidViewModel {
    public final FinanceRepository repository;
    public final LiveData<List<CategoryDetails>> categories;
    public final LiveData<List<Account>> accounts;
    public final LiveData<List<Operation>> uncategorized;
    final LiveData<List<HistoryEntry>> history, recent;
    final LiveData<Boolean> demoReady;
    final MutableLiveData<Boolean> generatingDemo = new MutableLiveData<>(false);
    final MutableLiveData<String> demoError = new MutableLiveData<>();
    private final MutableLiveData<HistoryFilter> historyFilter = new MutableLiveData<>();

    public FinanceViewModel(Application app, boolean demoMode) {
        super(app);
        repository = new FinanceRepository(app, demoMode);
        categories = repository.dao.observeCategories();
        accounts = repository.dao.observeAccounts();
        uncategorized = repository.dao.observeUncategorizedExpenses();
        demoReady = repository.observeDemoReady();
        recent = repository.dao.observeHistory(0, 0, 0, Long.MIN_VALUE, Long.MAX_VALUE, 3);
        history = Transformations.switchMap(historyFilter, filter -> repository.dao.observeHistory(
                filter.accountId, filter.categoryId, filter.kind, filter.start, filter.end));
    }

    void generateDemo() {
        if (Boolean.TRUE.equals(generatingDemo.getValue())) return;
        demoError.setValue(null);
        generatingDemo.setValue(true);
        repository.generateDemo(error -> {
            demoError.setValue(error);
            generatingDemo.setValue(false);
        });
    }

    @Override protected void onCleared() {
        repository.close();
    }

    void filterHistory(HistoryFilter filter) {
        historyFilter.setValue(filter);
    }
}
