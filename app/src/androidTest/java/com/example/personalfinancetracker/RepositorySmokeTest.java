
package com.example.personalfinancetracker;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.example.personalfinancetracker.data.model.CategorySummary;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import android.app.Application;
import android.database.Cursor;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.personalfinancetracker.data.database.AppDatabase;
import com.example.personalfinancetracker.data.model.Budget;
import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.repository.BudgetRepository;
import com.example.personalfinancetracker.repository.CategoryRepository;
import com.example.personalfinancetracker.repository.TransactionRepository;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class RepositorySmokeTest {

    private AppDatabase db;

    private void waitUntil(BooleanSupplier condition)
            throws InterruptedException {
        for (int i = 0; i < 80; i++) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(100);
        }
        fail("Timeout: Repository chưa ghi dữ liệu như mong đợi");
    }

    private long readTransactionAmount(int id) {
        String sql = "SELECT amount FROM transactions WHERE id = " + id;

        try (Cursor cursor = db.getOpenHelper()
                .getReadableDatabase().query(sql)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : -1L;
        }
    }

    @Test
    public void testRepositories() throws Exception {

        Application app = (Application)
                InstrumentationRegistry.getInstrumentation()
                        .getTargetContext()
                        .getApplicationContext();

        db = AppDatabase.getDatabase(app);

        CategoryRepository categoryRepo =
                new CategoryRepository(app);
        TransactionRepository transactionRepo =
                new TransactionRepository(app);
        BudgetRepository budgetRepo =
                new BudgetRepository(app);

        int marker = (int) (System.currentTimeMillis() % 1000000);
        int categoryId = 300000000 + marker;
        int transactionId = 400000000 + marker;
        String monthKey = "2099-12";

        Category category = new Category(
                "PR2_TEST_" + marker, "EXPENSE", "ic_food");
        category.setId(categoryId);

        Transaction transaction = new Transaction(
                200000L, "PR2_TEST", System.currentTimeMillis(),
                categoryId);
        transaction.setId(transactionId);

        try {
            // 1. CategoryRepository INSERT
            categoryRepo.insert(category);
            waitUntil(() ->
                    db.categoryDao().getCategoryById(categoryId) != null);

            // 2. TransactionRepository INSERT
            transactionRepo.insert(transaction);
            waitUntil(() ->
                    readTransactionAmount(transactionId) == 200000L);

            // 3. TransactionRepository UPDATE
            transaction.setAmount(300000L);
            transactionRepo.update(transaction);
            waitUntil(() ->
                    readTransactionAmount(transactionId) == 300000L);

            // 4. Khong cho doi type khi da co giao dich
            category.setType("INCOME");

            CountDownLatch updateLatch = new CountDownLatch(1);
            AtomicBoolean updateBlocked = new AtomicBoolean(false);

            categoryRepo.update(category,
                    new CategoryRepository.OperationCallback() {
                        @Override
                        public void onSuccess() {
                            updateLatch.countDown();
                        }

                        @Override
                        public void onError(String message) {
                            updateBlocked.set(true);
                            updateLatch.countDown();
                        }
                    });

            assertTrue(updateLatch.await(5, TimeUnit.SECONDS));
            assertTrue(updateBlocked.get());
            assertEquals("EXPENSE",
                    db.categoryDao()
                            .getCategoryById(categoryId).getType());

            // 5. Khong cho xoa category dang co transaction
            CountDownLatch deleteLatch = new CountDownLatch(1);
            AtomicBoolean deleteBlocked = new AtomicBoolean(false);

            categoryRepo.delete(category,
                    new CategoryRepository.OperationCallback() {
                        @Override
                        public void onSuccess() {
                            deleteLatch.countDown();
                        }

                        @Override
                        public void onError(String message) {
                            deleteBlocked.set(true);
                            deleteLatch.countDown();
                        }
                    });

            assertTrue(deleteLatch.await(5, TimeUnit.SECONDS));
            assertTrue(deleteBlocked.get());

            // 6. BudgetRepository INSERT
            budgetRepo.saveOrUpdateBudget(monthKey, 1000000L);
            waitUntil(() -> {
                Budget b = db.budgetDao().getBudgetByMonthSync(monthKey);
                return b != null && b.getLimitAmount() == 1000000L;
            });

            // 7. BudgetRepository UPDATE cung thang
            budgetRepo.saveOrUpdateBudget(monthKey, 1500000L);
            waitUntil(() -> {
                Budget b = db.budgetDao().getBudgetByMonthSync(monthKey);
                return b != null && b.getLimitAmount() == 1500000L;
            });

            // 8. TransactionRepository DELETE
            transactionRepo.delete(transaction);
            waitUntil(() ->
                    readTransactionAmount(transactionId) == -1L);

            // 9. CategoryRepository DELETE sau khi het giao dich
            categoryRepo.delete(category);
            waitUntil(() ->
                    db.categoryDao().getCategoryById(categoryId) == null);

        } finally {
            // Don dep du lieu kiem thu
            db.transactionDao().delete(transaction);

            Category existing =
                    db.categoryDao().getCategoryById(categoryId);
            if (existing != null) {
                db.categoryDao().delete(existing);
            }

            Budget budget = db.budgetDao()
                    .getBudgetByMonthSync(monthKey);
            if (budget != null) {
                db.budgetDao().delete(budget);
            }
        }
    }

    private <T> T awaitLiveData(LiveData<T> liveData)
            throws InterruptedException {

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();

        Observer<T> observer = value -> {
            result.set(value);
            latch.countDown();
        };

        InstrumentationRegistry.getInstrumentation()
                .runOnMainSync(() -> liveData.observeForever(observer));

        try {
            assertTrue(
                    "Timeout khi doc LiveData",
                    latch.await(5, TimeUnit.SECONDS)
            );
            return result.get();
        } finally {
            InstrumentationRegistry.getInstrumentation()
                    .runOnMainSync(() -> liveData.removeObserver(observer));
        }
    }

    @Test
    public void testTransactionStatistics() throws Exception {

        Application app = (Application)
                InstrumentationRegistry.getInstrumentation()
                        .getTargetContext()
                        .getApplicationContext();

        AppDatabase database = AppDatabase.getDatabase(app);
        db = database;
        CategoryRepository categoryRepo =
                new CategoryRepository(app);

        TransactionRepository transactionRepo =
                new TransactionRepository(app);

        int marker = (int) (System.currentTimeMillis() % 1000000);

        int incomeCategoryId = 500000000 + marker;
        int expenseCategoryId = 510000000 + marker;

        int incomeTransactionId = 600000000 + marker;
        int expenseTransactionId = 610000000 + marker;

        // Khoang thoi gian test rieng: 01/01/2100 UTC
        long start = 4102444800000L;
        long end = start + 86400000L - 1L;
        long transactionTime = start + 3600000L;

        Category incomeCategory =
                new Category("TEST_INCOME", "INCOME", "ic_salary");
        incomeCategory.setId(incomeCategoryId);

        Category expenseCategory =
                new Category("TEST_EXPENSE", "EXPENSE", "ic_food");
        expenseCategory.setId(expenseCategoryId);

        Transaction income = new Transaction(
                5000000L,
                "TEST_SALARY",
                transactionTime,
                incomeCategoryId
        );
        income.setId(incomeTransactionId);

        Transaction expense = new Transaction(
                200000L,
                "TEST_FOOD",
                transactionTime,
                expenseCategoryId
        );
        expense.setId(expenseTransactionId);

        try {
            categoryRepo.insert(incomeCategory);
            categoryRepo.insert(expenseCategory);

            waitUntil(() ->
                    database.categoryDao()
                            .getCategoryById(incomeCategoryId) != null
                            &&
                            database.categoryDao()
                                    .getCategoryById(expenseCategoryId) != null
            );

            transactionRepo.insert(income);
            transactionRepo.insert(expense);

            waitUntil(() ->
                    readTransactionAmount(incomeTransactionId) == 5000000L
                            &&
                            readTransactionAmount(expenseTransactionId) == 200000L
            );

            // Kiem tra tong thu nhap
            Long totalIncome = awaitLiveData(
                    transactionRepo.getTotalAmountByTypeAndDateRange(
                            "INCOME", start, end
                    )
            );

            assertEquals(Long.valueOf(5000000L), totalIncome);

            // Kiem tra tong chi tieu
            Long totalExpense = awaitLiveData(
                    transactionRepo.getTotalExpenseByDateRange(start, end)
            );

            assertEquals(Long.valueOf(200000L), totalExpense);

            // Kiem tra chenh lech thu chi
            assertEquals(
                    4800000L,
                    totalIncome - totalExpense
            );

            // Kiem tra thong ke theo danh muc
            List<CategorySummary> summaries = awaitLiveData(
                    transactionRepo.getCategorySummariesByDateRange(
                            start, end
                    )
            );

            assertNotNull(summaries);
            assertEquals(2, summaries.size());

            boolean foundIncome = false;
            boolean foundExpense = false;

            for (CategorySummary summary : summaries) {

                if (summary.getCategoryId() == incomeCategoryId) {
                    assertEquals("INCOME", summary.getType());
                    assertEquals(5000000L, summary.getTotalAmount());
                    foundIncome = true;
                }

                if (summary.getCategoryId() == expenseCategoryId) {
                    assertEquals("EXPENSE", summary.getType());
                    assertEquals(200000L, summary.getTotalAmount());
                    foundExpense = true;
                }
            }

            assertTrue(foundIncome);
            assertTrue(foundExpense);

        } finally {
            // Don dep du lieu test
            database.transactionDao().delete(income);
            database.transactionDao().delete(expense);

            Category existingIncome =
                    database.categoryDao().getCategoryById(incomeCategoryId);
            if (existingIncome != null) {
                database.categoryDao().delete(existingIncome);
            }

            Category existingExpense =
                    database.categoryDao().getCategoryById(expenseCategoryId);
            if (existingExpense != null) {
                database.categoryDao().delete(existingExpense);
            }
        }
    }

    @Test
    public void testValidationAndDatabaseVersion() {

        Application app = (Application)
                InstrumentationRegistry.getInstrumentation()
                        .getTargetContext()
                        .getApplicationContext();

        AppDatabase database = AppDatabase.getDatabase(app);

        // Room version phai la 2
        assertEquals(
                2,
                database.getOpenHelper()
                        .getReadableDatabase()
                        .getVersion()
        );

        // Transaction khong duoc co so tien bang 0
        try {
            new Transaction(0L, "Test", 0L, 1);
            fail("Phai tu choi amount = 0");
        } catch (IllegalArgumentException expected) {
            // PASS
        }

        // Transaction khong duoc co so tien am
        try {
            new Transaction(-100L, "Test", 0L, 1);
            fail("Phai tu choi amount am");
        } catch (IllegalArgumentException expected) {
            // PASS
        }

        // Budget khong duoc nhan thang sai
        try {
            new Budget("2026-13", 1000000L);
            fail("Phai tu choi monthKey sai");
        } catch (IllegalArgumentException expected) {
            // PASS
        }

        // Budget khong duoc nhan null
        try {
            new Budget(null, 1000000L);
            fail("Phai tu choi monthKey null");
        } catch (IllegalArgumentException expected) {
            // PASS
        }

        // Budget khong duoc co han muc bang 0
        try {
            new Budget("2026-11", 0L);
            fail("Phai tu choi limitAmount = 0");
        } catch (IllegalArgumentException expected) {
            // PASS
        }
    }
}
