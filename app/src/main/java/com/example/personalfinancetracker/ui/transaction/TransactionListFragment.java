package com.example.personalfinancetracker.ui.transaction;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.NumberPicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.personalfinancetracker.R;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.databinding.DialogTransactionDetailBinding;
import com.example.personalfinancetracker.databinding.FragmentTransactionsBinding;
import com.example.personalfinancetracker.ui.transaction.TransactionViewModel.TransactionDisplayItem;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class TransactionListFragment extends Fragment {

    private FragmentTransactionsBinding binding;
    private TransactionViewModel viewModel;
    private TransactionAdapter adapter;
    private DecimalFormat currencyFormatter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTransactionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initCurrencyFormatter();
        initRecyclerView();
        initViewModel();
        initListeners();
    }

    private void initCurrencyFormatter() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        currencyFormatter = new DecimalFormat("#,###", symbols);
    }

    private void initRecyclerView() {
        adapter = new TransactionAdapter(this::showTransactionDetailDialog);
        binding.rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTransactions.setAdapter(adapter);
    }

    private void initViewModel() {
        viewModel = new ViewModelProvider(this).get(TransactionViewModel.class);

        viewModel.getMonthYearText().observe(getViewLifecycleOwner(), text -> {
            if (text != null) {
                binding.tvMonthYear.setText(text);
            }
        });

        viewModel.getFilteredTransactions().observe(getViewLifecycleOwner(), this::updateTransactionsList);

        viewModel.getFilteredNetTotal().observe(getViewLifecycleOwner(), netTotal -> {
            long val = netTotal != null ? netTotal : 0L;
            String prefix = val > 0 ? "+" : (val < 0 ? "-" : "");
            long absVal = Math.abs(val);
            binding.tvFilteredTotal.setText("Tổng: " + prefix + currencyFormatter.format(absVal) + " ₫");

            int colorRes = val > 0
                    ? R.color.income_green
                    : (val < 0 ? R.color.expense_red : R.color.text_primary);
            binding.tvFilteredTotal.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
        });
    }

    private void initListeners() {
        binding.btnBack.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());

        binding.btnPrevMonth.setOnClickListener(v -> viewModel.previousMonth());
        binding.btnNextMonth.setOnClickListener(v -> viewModel.nextMonth());
        binding.tvMonthYear.setOnClickListener(v -> showMonthYearPickerDialog());

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int checkedId = checkedIds.get(0);
            if (checkedId == R.id.chipExpense) {
                viewModel.setFilterType(TransactionViewModel.FILTER_EXPENSE);
            } else if (checkedId == R.id.chipIncome) {
                viewModel.setFilterType(TransactionViewModel.FILTER_INCOME);
            } else {
                viewModel.setFilterType(TransactionViewModel.FILTER_ALL);
            }
        });

        binding.fabAddTransaction.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddTransactionActivity.class);
            startActivity(intent);
        });
    }


    private void updateTransactionsList(List<TransactionDisplayItem> list) {
        int count = list != null ? list.size() : 0;

        binding.tvTransactionCount.setText(count + " giao dịch");

        // Luôn cập nhật Adapter, kể cả khi danh sách rỗng
        adapter.setItems(list);

        if (count == 0) {
            binding.rvTransactions.setVisibility(View.GONE);
            binding.layoutEmptyTransactions.setVisibility(View.VISIBLE);
        } else {
            binding.layoutEmptyTransactions.setVisibility(View.GONE);
            binding.rvTransactions.setVisibility(View.VISIBLE);
        }
    }


    private void showMonthYearPickerDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_month_year_picker, null);

        NumberPicker npMonth = dialogView.findViewById(R.id.picker_month);
        NumberPicker npYear = dialogView.findViewById(R.id.picker_year);

        Calendar now = Calendar.getInstance();
        int currentMonth = viewModel.getSelectedMonth().getValue() != null
                ? viewModel.getSelectedMonth().getValue()
                : (now.get(Calendar.MONTH) + 1);
        int currentYear = viewModel.getSelectedYear().getValue() != null
                ? viewModel.getSelectedYear().getValue()
                : now.get(Calendar.YEAR);

        npMonth.setMinValue(1);
        npMonth.setMaxValue(12);
        npMonth.setValue(currentMonth);

        npYear.setMinValue(2020);
        npYear.setMaxValue(2035);
        npYear.setValue(currentYear);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_month_year_title)
                .setView(dialogView)
                .setNegativeButton(R.string.category_cancel, null)
                .setPositiveButton(R.string.category_save, (dialog, which) ->
                        viewModel.setMonthYear(npMonth.getValue(), npYear.getValue()))
                .show();
    }

    private void showTransactionDetailDialog(TransactionDisplayItem item) {
        DialogTransactionDetailBinding detailBinding = DialogTransactionDetailBinding.inflate(
                LayoutInflater.from(requireContext()));

        Transaction tx = item.getTransaction();
        String formattedAmount = currencyFormatter.format(tx.getAmount()) + " ₫";

        if (item.isIncome()) {
            detailBinding.tvDetailTypeBadge.setText(R.string.category_income);
            detailBinding.tvDetailTypeBadge.setBackgroundResource(R.drawable.bg_income_chip);
            detailBinding.tvDetailTypeBadge.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.income_green));
            detailBinding.tvDetailAmount.setText("+" + formattedAmount);
            detailBinding.tvDetailAmount.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.income_green));
        } else {
            detailBinding.tvDetailTypeBadge.setText(R.string.category_expense);
            detailBinding.tvDetailTypeBadge.setBackgroundResource(R.drawable.bg_expense_chip);
            detailBinding.tvDetailTypeBadge.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.expense_red));
            detailBinding.tvDetailAmount.setText("-" + formattedAmount);
            detailBinding.tvDetailAmount.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.expense_red));
        }

        detailBinding.tvDetailCategory.setText(item.getCategoryName());
        detailBinding.tvDetailDate.setText(item.getFormattedDate());

        String note = tx.getNote();
        if (note == null || note.trim().isEmpty()) {
            detailBinding.tvDetailNote.setText(R.string.transaction_no_note);
        } else {
            detailBinding.tvDetailNote.setText(note.trim());
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.transaction_detail_title)
                .setView(detailBinding.getRoot())
                .setNeutralButton(R.string.transaction_close, null)
                .setNegativeButton(R.string.transaction_delete, (dialog, which) -> confirmDelete(tx))
                .setPositiveButton(R.string.transaction_edit, (dialog, which) -> openEditActivity(item))
                .show();
    }

    private void openEditActivity(TransactionDisplayItem item) {
        Transaction tx = item.getTransaction();
        Intent intent = new Intent(requireContext(), AddTransactionActivity.class);
        intent.putExtra(AddTransactionActivity.EXTRA_TRANSACTION_ID, tx.getId());
        intent.putExtra(AddTransactionActivity.EXTRA_AMOUNT, tx.getAmount());
        intent.putExtra(AddTransactionActivity.EXTRA_NOTE, tx.getNote());
        intent.putExtra(AddTransactionActivity.EXTRA_DATE_MILLIS, tx.getDateInMillis());
        intent.putExtra(AddTransactionActivity.EXTRA_CATEGORY_ID, tx.getCategoryId());
        intent.putExtra(AddTransactionActivity.EXTRA_TYPE, item.getType());
        startActivity(intent);
    }

    private void confirmDelete(Transaction transaction) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.transaction_delete_confirm_title)
                .setMessage(R.string.transaction_delete_confirm_message)
                .setNegativeButton(R.string.category_cancel, null)
                .setPositiveButton(R.string.transaction_delete, (dialog, which) -> {
                    viewModel.delete(transaction);
                    Toast.makeText(requireContext(), R.string.transaction_deleted_success, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
