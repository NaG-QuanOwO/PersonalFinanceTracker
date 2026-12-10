package com.example.personalfinancetracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.personalfinancetracker.data.database.AppDatabase;
import com.example.personalfinancetracker.data.model.Category;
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

@RunWith(AndroidJUnit4.class)
public class TransactionCrudTest {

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
        for (int i = 0; i < 60; i++) {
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
    public void testExpenseAddUpdateViewDeleteFlow() throws Exception {
        int marker = (int) (System.currentTimeMillis() % 1000000);
        int catId = 800000000 + marker;
        int txId = 810000000 + marker;

        Calendar cal = Calendar.getInstance();
        long now = cal.getTimeInMillis();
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

        Category expenseCat = new Category("CRUD Test " + marker, "EXPENSE", "ic_food");
        expenseCat.setId(catId);

        Transaction tx = new Transaction(50000L, "Ăn trưa CRUD", now, catId);
        tx.setId(txId);

        try {
            categoryRepo.insert(expenseCat);
            waitUntil(() -> db.categoryDao().getCategoryById(catId) != null);

            // 1. Create 50,000đ expense
            transactionRepo.insert(tx);
            waitUntil(() -> {
                List<Transaction> list;
                try {
                    list = awaitLiveData(transactionRepo.getTransactionsByDateRange(startTime, endTime));
                } catch (InterruptedException e) {
                    return false;
                }
                return findById(list, txId) != null;
            });

            List<Transaction> afterInsert = awaitLiveData(transactionRepo.getTransactionsByDateRange(startTime, endTime));
            Transaction inserted = findById(afterInsert, txId);
            assertNotNull(inserted);
            assertEquals(50000L, inserted.getAmount());

            // 2. Update to 70,000đ
            tx.setAmount(70000L);
            transactionRepo.update(tx);
            waitUntil(() -> {
                try {
                    List<Transaction> list = awaitLiveData(transactionRepo.getTransactionsByDateRange(startTime, endTime));
                    Transaction found = findById(list, txId);
                    return found != null && found.getAmount() == 70000L;
                } catch (InterruptedException e) {
                    return false;
                }
            });

            // 3. Delete
            transactionRepo.delete(tx);
            waitUntil(() -> {
                try {
                    List<Transaction> list = awaitLiveData(transactionRepo.getTransactionsByDateRange(startTime, endTime));
                    return findById(list, txId) == null;
                } catch (InterruptedException e) {
                    return false;
                }
            });

            List<Transaction> afterDelete = awaitLiveData(transactionRepo.getTransactionsByDateRange(startTime, endTime));
            assertNull(findById(afterDelete, txId));
        } finally {
            transactionRepo.delete(tx);
            categoryRepo.delete(expenseCat);
        }
    }

    private Transaction findById(List<Transaction> list, int id) {
        if (list == null) return null;
        for (Transaction t : list) {
            if (t.getId() == id) {
                return t;
            }
        }
        return null;
    }
}
