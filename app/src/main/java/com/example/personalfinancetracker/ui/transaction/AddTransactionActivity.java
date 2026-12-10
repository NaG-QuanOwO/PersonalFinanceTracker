package com.example.personalfinancetracker.ui.transaction;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.personalfinancetracker.R;
import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.data.model.Transaction;
import com.example.personalfinancetracker.databinding.ActivityAddTransactionBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddTransactionActivity extends AppCompatActivity {

    public static final String EXTRA_TRANSACTION_ID = "extra_transaction_id";
    public static final String EXTRA_AMOUNT = "extra_amount";
    public static final String EXTRA_NOTE = "extra_note";
    public static final String EXTRA_DATE_MILLIS = "extra_date_millis";
    public static final String EXTRA_CATEGORY_ID = "extra_category_id";
    public static final String EXTRA_TYPE = "extra_type";

    private ActivityAddTransactionBinding binding;
    private TransactionViewModel viewModel;

    private final List<Category> allCategories = new ArrayList<>();
    private final List<Category> currentTypeCategories = new ArrayList<>();
    private final Calendar selectedDate = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    private int editingTransactionId = -1;
    private int selectedCategoryId = -1;
    private String selectedType = TransactionViewModel.FILTER_EXPENSE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAddTransactionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAddTransaction, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        viewModel = new ViewModelProvider(this).get(TransactionViewModel.class);

        readIntentExtras();
        setupUI();
        observeCategories();
    }

    private void readIntentExtras() {
        editingTransactionId = getIntent().getIntExtra(EXTRA_TRANSACTION_ID, -1);
        if (editingTransactionId > 0) {
            long amount = getIntent().getLongExtra(EXTRA_AMOUNT, 0L);
            String note = getIntent().getStringExtra(EXTRA_NOTE);
            long dateMillis = getIntent().getLongExtra(EXTRA_DATE_MILLIS, System.currentTimeMillis());
            selectedCategoryId = getIntent().getIntExtra(EXTRA_CATEGORY_ID, -1);
            String type = getIntent().getStringExtra(EXTRA_TYPE);
            if (TransactionViewModel.FILTER_INCOME.equalsIgnoreCase(type)) {
                selectedType = TransactionViewModel.FILTER_INCOME;
            } else {
                selectedType = TransactionViewModel.FILTER_EXPENSE;
            }
            selectedDate.setTimeInMillis(dateMillis);

            binding.tvFormTitle.setText(R.string.transaction_edit_title);
            binding.btnSaveTransaction.setText(R.string.transaction_update);
            binding.btnDeleteTransaction.setVisibility(View.VISIBLE);

            if (amount > 0) {
                binding.etAmount.setText(String.valueOf(amount));
            }
            if (note != null) {
                binding.etNote.setText(note);
            }
            if (TransactionViewModel.FILTER_INCOME.equals(selectedType)) {
                binding.rbIncome.setChecked(true);
            } else {
                binding.rbExpense.setChecked(true);
            }
        } else {
            binding.tvFormTitle.setText(R.string.transaction_add_title);
            binding.btnSaveTransaction.setText(R.string.transaction_save);
            binding.btnDeleteTransaction.setVisibility(View.GONE);
            binding.rbExpense.setChecked(true);
        }
    }

    private void setupUI() {
        updateDateText();

        binding.btnBack.setOnClickListener(v -> finish());

        binding.rgTransactionType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbIncome) {
                selectedType = TransactionViewModel.FILTER_INCOME;
            } else {
                selectedType = TransactionViewModel.FILTER_EXPENSE;
            }
            refreshCategoryDropdown();
        });

        binding.etDate.setOnClickListener(v -> showDatePicker());
        binding.tilDate.setEndIconOnClickListener(v -> showDatePicker());

        binding.actvCategory.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < currentTypeCategories.size()) {
                selectedCategoryId = currentTypeCategories.get(position).getId();
                binding.tilCategory.setError(null);
            }
        });

        binding.btnSaveTransaction.setOnClickListener(v -> saveTransaction());
        binding.btnDeleteTransaction.setOnClickListener(v -> confirmDelete());
    }

    private void observeCategories() {
        viewModel.getAllCategories().observe(this, categories -> {
            allCategories.clear();
            if (categories != null) {
                allCategories.addAll(categories);
            }
            refreshCategoryDropdown();
        });
    }

    private void refreshCategoryDropdown() {
        currentTypeCategories.clear();
        List<String> names = new ArrayList<>();
        int matchedIndex = -1;

        for (Category category : allCategories) {
            if (selectedType.equalsIgnoreCase(category.getType())) {
                if (category.getId() == selectedCategoryId) {
                    matchedIndex = currentTypeCategories.size();
                }
                currentTypeCategories.add(category);
                names.add(category.getName());
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                names
        );
        binding.actvCategory.setAdapter(adapter);

        if (currentTypeCategories.isEmpty()) {
            selectedCategoryId = -1;
            binding.actvCategory.setText("", false);
        } else if (matchedIndex >= 0) {
            binding.actvCategory.setText(names.get(matchedIndex), false);
        } else {
            selectedCategoryId = currentTypeCategories.get(0).getId();
            binding.actvCategory.setText(names.get(0), false);
            binding.tilCategory.setError(null);
        }
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(Calendar.YEAR, year);
                    selectedDate.set(Calendar.MONTH, month);
                    selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateText();
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void updateDateText() {
        binding.etDate.setText(dateFormat.format(new Date(selectedDate.getTimeInMillis())));
    }

    private void saveTransaction() {
        binding.tilAmount.setError(null);
        binding.tilCategory.setError(null);

        String rawAmount = binding.etAmount.getText() != null
                ? binding.etAmount.getText().toString().trim()
                : "";

        if (TextUtils.isEmpty(rawAmount)) {
            binding.tilAmount.setError(getString(R.string.transaction_error_amount_required));
            binding.etAmount.requestFocus();
            return;
        }

        long amount = TransactionViewModel.parseAndValidateAmount(rawAmount);
        if (amount <= 0) {
            binding.tilAmount.setError(getString(R.string.transaction_error_amount_invalid));
            binding.etAmount.requestFocus();
            return;
        }

        if (currentTypeCategories.isEmpty()) {
            binding.tilCategory.setError(getString(R.string.transaction_error_no_category));
            return;
        }

        if (selectedCategoryId <= 0) {
            binding.tilCategory.setError(getString(R.string.transaction_error_category_required));
            return;
        }

        String note = binding.etNote.getText() != null
                ? binding.etNote.getText().toString().trim()
                : "";

        Transaction transaction = new Transaction(
                amount,
                note,
                selectedDate.getTimeInMillis(),
                selectedCategoryId
        );

        if (editingTransactionId > 0) {
            transaction.setId(editingTransactionId);
            viewModel.update(transaction);
            Toast.makeText(this, R.string.transaction_updated_success, Toast.LENGTH_SHORT).show();
        } else {
            viewModel.insert(transaction);
            Toast.makeText(this, R.string.transaction_saved_success, Toast.LENGTH_SHORT).show();
        }

        finish();
    }

    private void confirmDelete() {
        if (editingTransactionId <= 0) {
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.transaction_delete_confirm_title)
                .setMessage(R.string.transaction_delete_confirm_message)
                .setNegativeButton(R.string.category_cancel, null)
                .setPositiveButton(R.string.transaction_delete, (dialog, which) -> {
                    Transaction toDelete = new Transaction(
                            1L,
                            "",
                            selectedDate.getTimeInMillis(),
                            Math.max(selectedCategoryId, 1)
                    );
                    toDelete.setId(editingTransactionId);
                    viewModel.delete(toDelete);
                    Toast.makeText(this, R.string.transaction_deleted_success, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }
}
