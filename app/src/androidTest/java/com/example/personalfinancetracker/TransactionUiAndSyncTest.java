package com.example.personalfinancetracker;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.personalfinancetracker.data.database.AppDatabase;
import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.data.model.CategorySummary;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.repository.CategoryRepository;
import com.example.personalfinancetracker.repository.TransactionRepository;
import com.example.personalfinancetracker.ui.main.MainActivity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.not;
@RunWith(AndroidJUnit4.class)
public class TransactionUiAndSyncTest {

    private TransactionRepository transactionRepo;
    private CategoryRepository categoryRepo;
    private long monthStart;
    private long monthEnd;

    @Before
    public void setUp() throws InterruptedException {
        Application app = (Application) InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getApplicationContext();
        AppDatabase db = AppDatabase.getDatabase(app);
        transactionRepo = new TransactionRepository(app);
        categoryRepo = new CategoryRepository(app);

        Calendar cal = Calendar.getInstance();
        int month = cal.get(Calendar.MONTH) + 1;
        int year = cal.get(Calendar.YEAR);
        cal.clear();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        monthStart = cal.getTimeInMillis();
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        monthEnd = cal.getTimeInMillis();

        // Ensure at least one EXPENSE and one INCOME category exist
        List<Category> cats = awaitLiveData(categoryRepo.getAllCategories());
        if (cats == null || cats.isEmpty()) {
            categoryRepo.insert(new Category("Ăn uống", "EXPENSE", "ic_food"));
            categoryRepo.insert(new Category("Tiền lương", "INCOME", "ic_salary"));
            waitUntil(() -> {
                try {
                    List<Category> current = awaitLiveData(categoryRepo.getAllCategories());
                    return current != null && current.size() >= 2;
                } catch (InterruptedException e) {
                    return false;
                }
            });
        }
        assertTrue(db.isOpen());
    }

    private void waitUntil(BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 60; i++) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(100);
        }
        fail("Timeout waiting for condition");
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

    private long getExpenseSum() throws InterruptedException {
        Long val = awaitLiveData(transactionRepo.getTotalExpenseByDateRange(monthStart, monthEnd));
        return val != null ? val : 0L;
    }

    private long getDashboardExpenseSum() throws InterruptedException {
        Long val = awaitLiveData(transactionRepo.getTotalAmountByTypeAndDateRange("EXPENSE", monthStart, monthEnd));
        return val != null ? val : 0L;
    }

    private long getStatisticsTotalExpenseSum() throws InterruptedException {
        List<CategorySummary> summaries = awaitLiveData(
                transactionRepo.getCategorySummariesByDateRange(monthStart, monthEnd));
        long sum = 0L;
        if (summaries != null) {
            for (CategorySummary s : summaries) {
                if ("EXPENSE".equalsIgnoreCase(s.getType())) {
                    sum += s.getTotalAmount();
                }
            }
        }
        return sum;
    }

    @Test
    public void testTransactionsUiFlowAndModuleSync() throws Exception {
        long baselineExpense = getExpenseSum();
        String noteText = "Cơm trưa UI " + (System.currentTimeMillis() % 10000);

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            // 1. Navigate from Dashboard -> TransactionListFragment
            onView(withId(R.id.tvViewAllTransactions)).perform(click());
            onView(withId(R.id.fabAddTransaction)).check(matches(isDisplayed()));

            // 2. Open AddTransactionActivity via FAB & add 50,000đ expense
            onView(withId(R.id.fabAddTransaction)).perform(click());
            onView(withId(R.id.etAmount)).perform(replaceText("50000"), closeSoftKeyboard());
            onView(withId(R.id.etNote)).perform(replaceText(noteText), closeSoftKeyboard());
            onView(withId(R.id.btnSaveTransaction)).perform(click());

            // Verify appears in list & synced to Dashboard/Budget/Statistics
            waitUntil(() -> getExpenseSumSafe() == baselineExpense + 50000L);
            assertEquals(baselineExpense + 50000L, getDashboardExpenseSum());
            assertEquals(baselineExpense + 50000L, getStatisticsTotalExpenseSum());
            onView(withText(noteText)).check(matches(isDisplayed()));

            // 3. Filter Thu/Chi
            onView(withId(R.id.chipIncome)).perform(click());
            onView(withId(R.id.rvTransactions))
                    .check(matches(not(hasDescendant(
                            allOf(withText(noteText), isDisplayed())
                    ))));
            onView(withId(R.id.chipExpense)).perform(click());
            onView(withText(noteText)).check(matches(isDisplayed()));
            onView(withId(R.id.chipAll)).perform(click());

            // 4. Switch month prev -> next & open Month/Year picker dialog
            onView(withId(R.id.btnPrevMonth)).perform(click());
            onView(withId(R.id.rvTransactions))
                    .check(matches(not(hasDescendant(
                            allOf(withText(noteText), isDisplayed())
                    ))));
            onView(withId(R.id.btnNextMonth)).perform(click());
            onView(withText(noteText)).check(matches(isDisplayed()));

            onView(withId(R.id.tvMonthYear)).perform(click());
            onView(withId(R.id.picker_month)).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withId(R.id.picker_year)).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withText(R.string.category_cancel)).inRoot(isDialog()).perform(click());

            // 5. View detail -> Edit to 70,000đ
            onView(withText(noteText)).perform(click());
            onView(withText(R.string.transaction_edit)).inRoot(isDialog()).perform(click());
            onView(withId(R.id.etAmount)).perform(replaceText("70000"), closeSoftKeyboard());
            onView(withId(R.id.btnSaveTransaction)).perform(click());

            waitUntil(() -> getExpenseSumSafe() == baselineExpense + 70000L);
            assertEquals(baselineExpense + 70000L, getDashboardExpenseSum());
            assertEquals(baselineExpense + 70000L, getStatisticsTotalExpenseSum());


            // 6. Delete transaction -> verify removed & totals reverted
            onView(withText(noteText)).perform(click());
            onView(withText(R.string.transaction_delete))
                    .inRoot(isDialog()).perform(click());
            onView(withText(R.string.transaction_delete))
                    .inRoot(isDialog()).perform(click());

            waitUntil(() -> getExpenseSumSafe() == baselineExpense);
            assertEquals(baselineExpense, getDashboardExpenseSum());
            assertEquals(baselineExpense, getStatisticsTotalExpenseSum());

            // Verify transaction is no longer displayed
            onView(withId(R.id.rvTransactions))
                    .check(matches(not(hasDescendant(
                            allOf(withText(noteText), isDisplayed())
                    ))));
        }
    }

    private long getExpenseSumSafe() {
        try {
            return getExpenseSum();
        } catch (InterruptedException e) {
            return -1L;
        }
    }
}
