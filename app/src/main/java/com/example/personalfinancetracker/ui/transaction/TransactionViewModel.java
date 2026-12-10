package com.example.personalfinancetracker.ui.transaction;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.repository.CategoryRepository;
import com.example.personalfinancetracker.repository.TransactionRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TransactionViewModel extends AndroidViewModel {

    public static final String FILTER_ALL = "ALL";
    public static final String FILTER_EXPENSE = "EXPENSE";
    public static final String FILTER_INCOME = "INCOME";

    public static class TransactionDisplayItem {
        private final Transaction transaction;
        private final String categoryName;
        private final String type;
        private final String iconName;
        private final String formattedDate;

        public TransactionDisplayItem(
                Transaction transaction,
                String categoryName,
                String type,
                String iconName,
                String formattedDate) {
            this.transaction = transaction;
            this.categoryName = categoryName;
            this.type = type;
            this.iconName = iconName;
            this.formattedDate = formattedDate;
        }

        public Transaction getTransaction() {
            return transaction;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public String getType() {
            return type;
        }

        public String getIconName() {
            return iconName;
        }

        public String getFormattedDate() {
            return formattedDate;
        }

        public boolean isIncome() {
            return FILTER_INCOME.equalsIgnoreCase(type);
        }

        public String getDisplayTitle() {
            String note = transaction.getNote();
            if (note != null && !note.trim().isEmpty()) {
                return note.trim();
            }
            return categoryName;
        }
    }

    private static class DateRange {
        final long startTime;
        final long endTime;

        DateRange(long startTime, long endTime) {
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

    private final MutableLiveData<Integer> selectedMonth = new MutableLiveData<>();
    private final MutableLiveData<Integer> selectedYear = new MutableLiveData<>();
    private final MutableLiveData<String> monthYearText = new MutableLiveData<>();
    private final MutableLiveData<String> filterType = new MutableLiveData<>(FILTER_ALL);
    private final MutableLiveData<DateRange> dateRangeLiveData = new MutableLiveData<>();

    private final LiveData<List<Transaction>> rawTransactions;
    private final LiveData<List<Category>> allCategories;

    private final MediatorLiveData<List<TransactionDisplayItem>> filteredTransactions = new MediatorLiveData<>();
    private final MediatorLiveData<Long> filteredNetTotal = new MediatorLiveData<>();

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        transactionRepository = new TransactionRepository(application);
        categoryRepository = new CategoryRepository(application);

        allCategories = categoryRepository.getAllCategories();
        rawTransactions = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getTransactionsByDateRange(range.startTime, range.endTime)
        );

        setupMediators();

        Calendar now = Calendar.getInstance();
        setMonthYear(now.get(Calendar.MONTH) + 1, now.get(Calendar.YEAR));
    }

    private void setupMediators() {
        filteredTransactions.addSource(rawTransactions, transactions -> applyFilters());
        filteredTransactions.addSource(allCategories, categories -> applyFilters());
        filteredTransactions.addSource(filterType, type -> applyFilters());
    }

    private void applyFilters() {
        List<Transaction> transactionsList = rawTransactions.getValue();
        List<Category> categoriesList = allCategories.getValue();
        String activeFilter = filterType.getValue();
        if (activeFilter == null) {
            activeFilter = FILTER_ALL;
        }

        if (transactionsList == null || transactionsList.isEmpty()) {
            filteredTransactions.setValue(new ArrayList<>());
            filteredNetTotal.setValue(0L);
            return;
        }

        Map<Integer, Category> categoryMap = new HashMap<>();
        if (categoriesList != null) {
            for (Category category : categoriesList) {
                categoryMap.put(category.getId(), category);
            }
        }

        List<TransactionDisplayItem> result = new ArrayList<>();
        long netTotal = 0L;

        for (Transaction tx : transactionsList) {
            Category cat = categoryMap.get(tx.getCategoryId());
            String categoryName = cat != null ? cat.getName() : "Khác";
            String type = (cat != null && cat.getType() != null) ? cat.getType().toUpperCase(Locale.ROOT) : FILTER_EXPENSE;
            String iconName = cat != null ? cat.getIconName() : "";

            if (!FILTER_ALL.equals(activeFilter) && !activeFilter.equalsIgnoreCase(type)) {
                continue;
            }

            String formattedDate = dateFormat.format(new Date(tx.getDateInMillis()));
            result.add(new TransactionDisplayItem(tx, categoryName, type, iconName, formattedDate));

            if (FILTER_INCOME.equalsIgnoreCase(type)) {
                netTotal += tx.getAmount();
            } else {
                netTotal -= tx.getAmount();
            }
        }

        filteredTransactions.setValue(result);
        filteredNetTotal.setValue(netTotal);
    }

    public void setMonthYear(int month, int year) {
        selectedMonth.setValue(month);
        selectedYear.setValue(year);
        monthYearText.setValue(String.format(Locale.getDefault(), "Tháng %02d, %d", month, year));
        dateRangeLiveData.setValue(new DateRange(getStartOfMonth(month, year), getEndOfMonth(month, year)));
    }

    public void previousMonth() {
        Integer m = selectedMonth.getValue();
        Integer y = selectedYear.getValue();
        if (m == null || y == null) {
            Calendar now = Calendar.getInstance();
            m = now.get(Calendar.MONTH) + 1;
            y = now.get(Calendar.YEAR);
        }
        m--;
        if (m < 1) {
            m = 12;
            y--;
        }
        setMonthYear(m, y);
    }

    public void nextMonth() {
        Integer m = selectedMonth.getValue();
        Integer y = selectedYear.getValue();
        if (m == null || y == null) {
            Calendar now = Calendar.getInstance();
            m = now.get(Calendar.MONTH) + 1;
            y = now.get(Calendar.YEAR);
        }
        m++;
        if (m > 12) {
            m = 1;
            y++;
        }
        setMonthYear(m, y);
    }

    public void setFilterType(String type) {
        if (type == null) {
            filterType.setValue(FILTER_ALL);
        } else {
            filterType.setValue(type);
        }
    }

    public LiveData<String> getFilterType() {
        return filterType;
    }

    public LiveData<Integer> getSelectedMonth() {
        return selectedMonth;
    }

    public LiveData<Integer> getSelectedYear() {
        return selectedYear;
    }

    public LiveData<String> getMonthYearText() {
        return monthYearText;
    }

    public LiveData<List<TransactionDisplayItem>> getFilteredTransactions() {
        return filteredTransactions;
    }

    public LiveData<Long> getFilteredNetTotal() {
        return filteredNetTotal;
    }

    public LiveData<List<Category>> getAllCategories() {
        return allCategories;
    }

    public LiveData<List<Category>> getCategoriesByType(String type) {
        return categoryRepository.getCategoriesByType(type);
    }

    public void insert(Transaction transaction) {
        transactionRepository.insert(transaction);
    }

    public void update(Transaction transaction) {
        transactionRepository.update(transaction);
    }

    public void delete(Transaction transaction) {
        transactionRepository.delete(transaction);
    }

    /**
     * Parses and validates a transaction amount string.
     *
     * @return positive amount in VND, or -1L if invalid.
     */
    public static long parseAndValidateAmount(String rawAmount) {
        if (rawAmount == null) {
            return -1L;
        }
        String trimmed = rawAmount.trim().replace(".", "").replace(",", "");
        if (trimmed.isEmpty()) {
            return -1L;
        }
        try {
            long value = Long.parseLong(trimmed);
            return value > 0 ? value : -1L;
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private static long getStartOfMonth(int month, int year) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static long getEndOfMonth(int month, int year) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }
}
