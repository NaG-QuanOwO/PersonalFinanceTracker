package com.example.personalfinancetracker.ui.budget;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.personalfinancetracker.data.model.Budget;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.repository.BudgetRepository;
import com.example.personalfinancetracker.repository.TransactionRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class BudgetViewModel extends AndroidViewModel {
    public enum WarningStatus {
        NORMAL,      // < 80%
        WARNING_80,  // >= 80% && <= 100%
        OVER_BUDGET  // > 100%
    }

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;

    private final Calendar currentCalendar;
    private final MutableLiveData<String> selectedMonthKey = new MutableLiveData<>();
    private final MutableLiveData<String> displayMonthText = new MutableLiveData<>();

    private final LiveData<Budget> currentBudget;
    private final LiveData<Long> currentExpense;

    private final SimpleDateFormat monthKeyFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
    private final SimpleDateFormat monthDisplayFormat = new SimpleDateFormat("'Tháng' MM/yyyy", Locale.getDefault());

    public BudgetViewModel(@NonNull Application application) {
        super(application);
        budgetRepository = new BudgetRepository(application);
        transactionRepository = new TransactionRepository(application);

        currentCalendar = Calendar.getInstance();
        updateMonth();

        currentBudget = Transformations.switchMap(selectedMonthKey, monthKey ->
                budgetRepository.getBudgetByMonth(monthKey)
        );

        currentExpense = Transformations.switchMap(selectedMonthKey, monthKey -> {
            long[] timeRange = getMonthTimeRange(currentCalendar);
            return transactionRepository.getTotalExpenseByDateRange(timeRange[0], timeRange[1]);
        });
    }

    public LiveData<String> getSelectedMonthKey() {
        return selectedMonthKey;
    }

    public LiveData<String> getDisplayMonthText() {
        return displayMonthText;
    }

    public LiveData<Budget> getCurrentBudget() {
        return currentBudget;
    }

    public LiveData<Long> getCurrentExpense() {
        return currentExpense;
    }

    public void saveOrUpdateBudget(long limitAmount) {
        String monthKey = selectedMonthKey.getValue();
        if (monthKey != null && limitAmount > 0) {
            budgetRepository.saveOrUpdateBudget(monthKey, limitAmount);
        }
    }

    public void deleteCurrentBudget() {
        Budget budget = currentBudget.getValue();
        if (budget != null) {
            budgetRepository.delete(budget);
        }
    }

    public void previousMonth() {
        currentCalendar.add(Calendar.MONTH, -1);
        updateMonth();
    }

    public void nextMonth() {
        currentCalendar.add(Calendar.MONTH, 1);
        updateMonth();
    }

    public void setMonthAndYear(int year, int month) {
        currentCalendar.set(Calendar.YEAR, year);
        currentCalendar.set(Calendar.MONTH, month - 1);
        updateMonth();
    }

    public int getCurrentYear() {
        return currentCalendar.get(Calendar.YEAR);
    }

    public int getCurrentMonth() {
        return currentCalendar.get(Calendar.MONTH) + 1;
    }

    private void updateMonth() {
        String monthKey = monthKeyFormat.format(currentCalendar.getTime());
        String displayStr = monthDisplayFormat.format(currentCalendar.getTime());
        selectedMonthKey.setValue(monthKey);
        displayMonthText.setValue(displayStr);
    }

    private long[] getMonthTimeRange(Calendar cal) {
        Calendar start = (Calendar) cal.clone();
        start.set(Calendar.DAY_OF_MONTH, 1);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        Calendar end = (Calendar) cal.clone();
        end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);
        end.set(Calendar.MILLISECOND, 999);

        return new long[]{start.getTimeInMillis(), end.getTimeInMillis()};
    }

    public WarningStatus calculateWarningStatus(long limitAmount, long spentAmount) {
        if (limitAmount <= 0) return WarningStatus.NORMAL;
        if (spentAmount > limitAmount) {
            return WarningStatus.OVER_BUDGET;
        }
        double ratio = (double) spentAmount / limitAmount;
        if (ratio >= 0.8) {
            return WarningStatus.WARNING_80;
        }
        return WarningStatus.NORMAL;
    }

    public int calculateUsagePercentage(long limitAmount, long spentAmount) {
        if (limitAmount <= 0) return 0;
        int percentage = (int) Math.round(((double) spentAmount / limitAmount) * 100);
        return Math.min(percentage, 100);
    }
}
