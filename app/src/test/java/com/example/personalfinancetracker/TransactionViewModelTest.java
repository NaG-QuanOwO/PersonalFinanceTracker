package com.example.personalfinancetracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.ui.transaction.TransactionViewModel;

import org.junit.Test;

public class TransactionViewModelTest {

    @Test
    public void testParseAndValidateAmount_validInputs() {
        assertEquals(50000L, TransactionViewModel.parseAndValidateAmount("50000"));
        assertEquals(70000L, TransactionViewModel.parseAndValidateAmount("70.000"));
        assertEquals(1200000L, TransactionViewModel.parseAndValidateAmount("1,200,000"));
    }

    @Test
    public void testParseAndValidateAmount_invalidInputs() {
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount(null));
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount(""));
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount("   "));
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount("0"));
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount("-50000"));
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount("abc"));
        assertEquals(-1L, TransactionViewModel.parseAndValidateAmount("99999999999999999999999"));
    }

    @Test
    public void testTransactionModel_rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () ->
                new Transaction(0L, "Invalid", System.currentTimeMillis(), 1));
        assertThrows(IllegalArgumentException.class, () ->
                new Transaction(-50000L, "Invalid", System.currentTimeMillis(), 1));
    }

    @Test
    public void testTransactionModel_createAndUpdateAmount() {
        long now = System.currentTimeMillis();
        Transaction tx = new Transaction(50000L, "Ăn trưa", now, 1);
        assertEquals(50000L, tx.getAmount());

        tx.setAmount(70000L);
        assertEquals(70000L, tx.getAmount());
    }
}
