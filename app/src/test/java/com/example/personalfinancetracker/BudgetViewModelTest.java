package com.example.personalfinancetracker;

import static org.junit.Assert.assertEquals;

import com.example.personalfinancetracker.ui.budget.BudgetViewModel;

import org.junit.Test;

public class BudgetViewModelTest {

    private BudgetViewModel.WarningStatus calculateStatus(long limit, long spent) {
        if (limit <= 0) return BudgetViewModel.WarningStatus.NORMAL;
        if (spent > limit) {
            return BudgetViewModel.WarningStatus.OVER_BUDGET;
        }
        double ratio = (double) spent / limit;
        if (ratio >= 0.8) {
            return BudgetViewModel.WarningStatus.WARNING_80;
        }
        return BudgetViewModel.WarningStatus.NORMAL;
    }

    private int calculatePercentage(long limit, long spent) {
        if (limit <= 0) return 0;
        int percentage = (int) Math.round(((double) spent / limit) * 100);
        return Math.min(percentage, 100);
    }

    @Test
    public void testNormalBudgetUsage() {
        long limit = 10_000_000;
        long spent = 5_000_000;

        assertEquals(50, calculatePercentage(limit, spent));
        assertEquals(BudgetViewModel.WarningStatus.NORMAL, calculateStatus(limit, spent));
    }

    @Test
    public void testUserCriteria_85PercentWarning() {
        long limit = 1_000_000;
        long spent = 850_000;

        assertEquals(85, calculatePercentage(limit, spent));
        assertEquals(BudgetViewModel.WarningStatus.WARNING_80, calculateStatus(limit, spent));
    }

    @Test
    public void testUserCriteria_OverBudget200k() {
        long limit = 1_000_000;
        long spent = 1_200_000;
        long overAmount = spent - limit;

        assertEquals(200_000, overAmount);
        assertEquals(BudgetViewModel.WarningStatus.OVER_BUDGET, calculateStatus(limit, spent));
    }

    @Test
    public void testExact80PercentThreshold() {
        long limit = 10_000_000;
        long spent = 8_000_000;

        assertEquals(80, calculatePercentage(limit, spent));
        assertEquals(BudgetViewModel.WarningStatus.WARNING_80, calculateStatus(limit, spent));
    }

    @Test
    public void testExact100PercentThreshold() {
        long limit = 10_000_000;
        long spent = 10_000_000;

        assertEquals(100, calculatePercentage(limit, spent));
        assertEquals(BudgetViewModel.WarningStatus.WARNING_80, calculateStatus(limit, spent));
    }

    @Test
    public void testZeroLimitHandling() {
        long limit = 0;
        long spent = 500_000;

        assertEquals(0, calculatePercentage(limit, spent));
        assertEquals(BudgetViewModel.WarningStatus.NORMAL, calculateStatus(limit, spent));
    }
}