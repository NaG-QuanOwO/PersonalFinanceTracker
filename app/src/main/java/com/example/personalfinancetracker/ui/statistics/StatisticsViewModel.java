package com.example.personalfinancetracker.ui.statistics;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.personalfinancetracker.data.model.CategorySummary;
import com.example.personalfinancetracker.repository.TransactionRepository;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StatisticsViewModel extends AndroidViewModel {

    private final TransactionRepository transactionRepository;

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

    private final LiveData<Long> monthlyIncome;
    private final LiveData<Long> monthlyExpense;
    private final LiveData<List<CategorySummary>> categorySummaries;

    private final MediatorLiveData<Integer> expenseRatioPercent = new MediatorLiveData<>();
    private final MediatorLiveData<List<CategoryStatItem>> categoryStats = new MediatorLiveData<>();
    private final MediatorLiveData<Boolean> hasData = new MediatorLiveData<>();

    private static final String[] COLOR_PALETTE = new String[]{
            "#F59E0B", "#3B82F6", "#10B981", "#8B5CF6", "#EC4899", "#EF4444", "#14B8A6", "#F97316"
    };

    public StatisticsViewModel(@NonNull Application application) {
        super(application);
        transactionRepository = new TransactionRepository(application);

        monthlyIncome = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getTotalAmountByTypeAndDateRange("INCOME", range.startTime, range.endTime)
        );

        monthlyExpense = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getTotalAmountByTypeAndDateRange("EXPENSE", range.startTime, range.endTime)
        );

        categorySummaries = Transformations.switchMap(dateRangeLiveData, range ->
                transactionRepository.getCategorySummariesByDateRange(range.startTime, range.endTime)
        );

        setupMediators();

        // Mặc định chọn tháng và năm hiện tại của thiết bị
        Calendar now = Calendar.getInstance();
        int currentMonth = now.get(Calendar.MONTH) + 1;
        int currentYear = now.get(Calendar.YEAR);
        setMonthYear(currentMonth, currentYear);
    }

    private void setupMediators() {
        expenseRatioPercent.addSource(monthlyIncome, income -> updateRatioAndHasData());
        expenseRatioPercent.addSource(monthlyExpense, expense -> updateRatioAndHasData());

        hasData.addSource(monthlyIncome, income -> updateRatioAndHasData());
        hasData.addSource(monthlyExpense, expense -> updateRatioAndHasData());

        categoryStats.addSource(categorySummaries, this::processCategorySummaries);
    }

    private void updateRatioAndHasData() {
        Long inc = monthlyIncome.getValue();
        Long exp = monthlyExpense.getValue();

        long incomeVal = inc != null ? inc : 0L;
        long expenseVal = exp != null ? exp : 0L;

        long totalTurnover = incomeVal + expenseVal;
        if (totalTurnover > 0) {
            int ratio = (int) Math.round(((double) expenseVal / totalTurnover) * 100.0);
            expenseRatioPercent.setValue(ratio);
        } else {
            expenseRatioPercent.setValue(0);
        }

        hasData.setValue(incomeVal > 0 || expenseVal > 0);
    }

    private void processCategorySummaries(List<CategorySummary> summaries) {
        List<CategoryStatItem> statItems = new ArrayList<>();
        if (summaries == null || summaries.isEmpty()) {
            categoryStats.setValue(statItems);
            return;
        }

        long totalExpenseAmount = 0L;
        List<CategorySummary> expenseSummaries = new ArrayList<>();
        for (CategorySummary summary : summaries) {
            if ("EXPENSE".equalsIgnoreCase(summary.getType())) {
                expenseSummaries.add(summary);
                totalExpenseAmount += summary.getTotalAmount();
            }
        }

        if (totalExpenseAmount > 0) {
            int colorIndex = 0;
            for (CategorySummary summary : expenseSummaries) {
                double percentage = ((double) summary.getTotalAmount() / totalExpenseAmount) * 100.0;
                String color = COLOR_PALETTE[colorIndex % COLOR_PALETTE.length];
                colorIndex++;
                statItems.add(new CategoryStatItem(summary.getCategoryName(), summary.getTotalAmount(), percentage, color));
            }
        }

        categoryStats.setValue(statItems);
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

    public LiveData<Long> getMonthlyIncome() {
        return monthlyIncome;
    }

    public LiveData<Long> getMonthlyExpense() {
        return monthlyExpense;
    }

    public LiveData<Integer> getExpenseRatioPercent() {
        return expenseRatioPercent;
    }

    public LiveData<List<CategoryStatItem>> getCategoryStats() {
        return categoryStats;
    }

    public LiveData<Boolean> getHasData() {
        return hasData;
    }
}
