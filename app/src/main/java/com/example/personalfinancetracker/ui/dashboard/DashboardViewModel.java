package com.example.personalfinancetracker.ui.dashboard;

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

public class DashboardViewModel extends AndroidViewModel {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

    private final MutableLiveData<Integer> selectedMonth = new MutableLiveData<>();
    private final MutableLiveData<Integer> selectedYear = new MutableLiveData<>();
    private final MutableLiveData<String> monthYearText = new MutableLiveData<>();

    private static class DateRange {
        final long startTime;
        final long endTime;

        DateRange(long startTime, long endTime) {
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }

    private final MutableLiveData<DateRange> dateRangeLiveData = new MutableLiveData<>();

    private final LiveData<Long> totalIncome;
    private final LiveData<Long> totalExpense;
    private final LiveData<List<Transaction>> rawTransactions;
    private final LiveData<List<Category>> allCategories;

    private final MediatorLiveData<Long> balance = new MediatorLiveData<>();
    private final MediatorLiveData<List<TransactionItem>> recentTransactions = new MediatorLiveData<>();

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        transactionRepository = new TransactionRepository(application);
        categoryRepository = new CategoryRepository(application);

        allCategories = categoryRepository.getAllCategories();

        totalIncome = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getTotalAmountByTypeAndDateRange("INCOME", range.startTime, range.endTime)
        );

        totalExpense = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getTotalAmountByTypeAndDateRange("EXPENSE", range.startTime, range.endTime)
        );

        rawTransactions = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getTransactionsByDateRange(range.startTime, range.endTime)
        );

        setupMediators();

        // Mặc định chọn tháng và năm hiện tại của thiết bị
        Calendar now = Calendar.getInstance();
        int currentMonth = now.get(Calendar.MONTH) + 1;
        int currentYear = now.get(Calendar.YEAR);
        setMonthYear(currentMonth, currentYear);
    }

    private void setupMediators() {
        balance.addSource(totalIncome, income -> updateBalance());
        balance.addSource(totalExpense, expense -> updateBalance());

        recentTransactions.addSource(rawTransactions, transactions -> updateRecentTransactions());
        recentTransactions.addSource(allCategories, categories -> updateRecentTransactions());
    }

    private void updateBalance() {
        Long inc = totalIncome.getValue();
        Long exp = totalExpense.getValue();

        long incomeVal = inc != null ? inc : 0L;
        long expenseVal = exp != null ? exp : 0L;

        balance.setValue(incomeVal - expenseVal);
    }

    private void updateRecentTransactions() {
        List<Transaction> transactionsList = rawTransactions.getValue();
        List<Category> categoriesList = allCategories.getValue();

        if (transactionsList == null || transactionsList.isEmpty()) {
            recentTransactions.setValue(new ArrayList<>());
            return;
        }

        Map<Integer, Category> categoryMap = new HashMap<>();
        if (categoriesList != null) {
            for (Category cat : categoriesList) {
                categoryMap.put(cat.getId(), cat);
            }
        }

        List<TransactionItem> result = new ArrayList<>();
        int limit = Math.min(5, transactionsList.size());
        for (int i = 0; i < limit; i++) {
            Transaction tx = transactionsList.get(i);
            Category cat = categoryMap.get(tx.getCategoryId());

            String categoryName = cat != null ? cat.getName() : "Khác";
            String note = tx.getNote();
            String title = (note != null && !note.trim().isEmpty()) ? note : categoryName;
            boolean isIncome = cat != null && "INCOME".equalsIgnoreCase(cat.getType());
            String formattedDate = dateFormat.format(new Date(tx.getDateInMillis()));

            result.add(new TransactionItem(
                    String.valueOf(tx.getId()),
                    title,
                    categoryName,
                    tx.getAmount(),
                    formattedDate,
                    isIncome
            ));
        }

        recentTransactions.setValue(result);
    }

    public void setMonthYear(int month, int year) {
        selectedMonth.setValue(month);
        selectedYear.setValue(year);

        String text = String.format(Locale.getDefault(), "Tháng %02d, %d", month, year);
        monthYearText.setValue(text);

        long startTime = getStartOfMonth(month, year);
        long endTime = getEndOfMonth(month, year);
        dateRangeLiveData.setValue(new DateRange(startTime, endTime));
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

    public LiveData<String> getMonthYearText() {
        return monthYearText;
    }

    public LiveData<Long> getTotalIncome() {
        return totalIncome;
    }

    public LiveData<Long> getTotalExpense() {
        return totalExpense;
    }

    public LiveData<Long> getBalance() {
        return balance;
    }

    public LiveData<List<TransactionItem>> getRecentTransactions() {
        return recentTransactions;
    }
}
