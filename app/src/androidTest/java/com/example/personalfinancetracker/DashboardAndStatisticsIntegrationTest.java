package com.example.personalfinancetracker;

import android.app.Application;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.personalfinancetracker.data.database.AppDatabase;
import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.data.model.CategorySummary;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.repository.CategoryRepository;
import com.example.personalfinancetracker.repository.TransactionRepository;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DashboardAndStatisticsIntegrationTest {

    private AppDatabase db;
    private CategoryRepository categoryRepo;
    private TransactionRepository transactionRepo;

    @Before
    public void setUp() {
        Application app = (Application) InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getApplicationContext();
        db = AppDatabase.getDatabase(app);
        categoryRepo = new CategoryRepository(app);
        transactionRepo = new TransactionRepository(app);
    }

    private void waitUntil(BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 50; i++) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(100);
        }
        fail("Timeout waiting for DB condition");
    }

    private <T> T awaitLiveData(LiveData<T> liveData) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        Observer<T> observer = value -> {
            result.set(value);
            latch.countDown();
        };

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.observeForever(observer));

        try {
            assertTrue("Timeout LiveData", latch.await(5, TimeUnit.SECONDS));
            return result.get();
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.removeObserver(observer));
        }
    }

    @Test
    public void testDashboardAndStatisticsFlow() throws Exception {
        int marker = (int) (System.currentTimeMillis() % 1000000);
        int catIncomeId = 700000000 + marker;
        int catExpenseId = 710000000 + marker;

        long now = System.currentTimeMillis();

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        int month = cal.get(Calendar.MONTH) + 1;
        int year = cal.get(Calendar.YEAR);

        cal.clear();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        long startTime = cal.getTimeInMillis();

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        long endTime = cal.getTimeInMillis();

        Category incomeCategory = new Category("Lương Test " + marker, "INCOME", "ic_salary");
        incomeCategory.setId(catIncomeId);

        Category expenseCategory = new Category("Ăn uống Test " + marker, "EXPENSE", "ic_food");
        expenseCategory.setId(catExpenseId);

        categoryRepo.insert(incomeCategory);
        categoryRepo.insert(expenseCategory);

        waitUntil(() -> db.categoryDao().getCategoryById(catIncomeId) != null &&
                db.categoryDao().getCategoryById(catExpenseId) != null);

        // 1. Thêm Thu nhập 5.000.000đ
        Transaction tIncome = new Transaction(5000000L, "Nhận lương", now - 50000, catIncomeId);
        int tIncomeId = 800000000 + marker;
        tIncome.setId(tIncomeId);
        transactionRepo.insert(tIncome);

        waitUntil(() -> {
            try {
                Long totalInc = awaitLiveData(transactionRepo.getTotalAmountByTypeAndDateRange("INCOME", startTime, endTime));
                return totalInc != null && totalInc >= 5000000L;
            } catch (Exception e) {
                return false;
            }
        });

        // 2. Thêm Chi tiêu 1.500.000đ
        Transaction tExpense = new Transaction(1500000L, "Đi mua sắm", now - 40000, catExpenseId);
        int tExpenseId = 810000000 + marker;
        tExpense.setId(tExpenseId);
        transactionRepo.insert(tExpense);

        waitUntil(() -> {
            try {
                Long totalExp = awaitLiveData(transactionRepo.getTotalExpenseByDateRange(startTime, endTime));
                return totalExp != null && totalExp >= 1500000L;
            } catch (Exception e) {
                return false;
            }
        });

        // 3. Kiểm tra Tổng thu, Tổng chi & Chênh lệch thu chi (3.500.000đ)
        Long totalIncome = awaitLiveData(transactionRepo.getTotalAmountByTypeAndDateRange("INCOME", startTime, endTime));
        Long totalExpense = awaitLiveData(transactionRepo.getTotalExpenseByDateRange(startTime, endTime));
        assertNotNull(totalIncome);
        assertNotNull(totalExpense);
        assertTrue(totalIncome >= 5000000L);
        assertTrue(totalExpense >= 1500000L);

        long balance = totalIncome - totalExpense;
        assertTrue("Chênh lệch thu chi phải phù hợp", balance >= 3500000L);

        // 4. Kiểm tra Category Summaries cho Statistics (Pie chart percentage)
        List<CategorySummary> summaries = awaitLiveData(transactionRepo.getCategorySummariesByDateRange(startTime, endTime));
        assertNotNull(summaries);
        assertFalse(summaries.isEmpty());

        // 5. Clean up
        db.transactionDao().delete(tIncome);
        db.transactionDao().delete(tExpense);
        db.categoryDao().delete(incomeCategory);
        db.categoryDao().delete(expenseCategory);
    }
}
