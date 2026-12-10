package com.example.personalfinancetracker.ui.budget;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.personalfinancetracker.R;
import com.example.personalfinancetracker.data.model.Budget;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import java.text.NumberFormat;
import java.util.Locale;

public class BudgetFragment extends Fragment {

    private BudgetViewModel viewModel;

    private ImageButton btnPrevMonth;
    private ImageButton btnNextMonth;
    private TextView tvCurrentMonth;
    private LinearLayout layoutMonthSelector;

    private MaterialCardView cardBudgetOverview;
    private TextView tvBudgetLimit;
    private MaterialButton btnSetBudget;
    private LinearProgressIndicator progressBudget;
    private TextView tvUsagePercentage;
    private TextView tvTotalSpent;
    private TextView tvRemainingAmount;

    private MaterialCardView cardBudgetWarning;
    private LinearLayout layoutWarningBg;
    private ImageView ivWarningIcon;
    private TextView tvWarningMessage;

    private MaterialCardView cardNoBudget;
    private MaterialButton btnCreateFirstBudget;

    private Budget currentBudget;
    private Long currentSpentAmount = 0L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_budgets, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupViewModel();
        setupListeners();
    }

    private void initViews(View view) {
        btnPrevMonth = view.findViewById(R.id.btn_prev_month);
        btnNextMonth = view.findViewById(R.id.btn_next_month);
        tvCurrentMonth = view.findViewById(R.id.tv_current_month);
        layoutMonthSelector = view.findViewById(R.id.layout_month_selector);

        cardBudgetOverview = view.findViewById(R.id.card_budget_overview);
        tvBudgetLimit = view.findViewById(R.id.tv_budget_limit);
        btnSetBudget = view.findViewById(R.id.btn_set_budget);
        progressBudget = view.findViewById(R.id.progress_budget);
        tvUsagePercentage = view.findViewById(R.id.tv_usage_percentage);
        tvTotalSpent = view.findViewById(R.id.tv_total_spent);
        tvRemainingAmount = view.findViewById(R.id.tv_remaining_amount);

        cardBudgetWarning = view.findViewById(R.id.card_budget_warning);
        layoutWarningBg = view.findViewById(R.id.layout_warning_bg);
        ivWarningIcon = view.findViewById(R.id.iv_warning_icon);
        tvWarningMessage = view.findViewById(R.id.tv_warning_message);

        cardNoBudget = view.findViewById(R.id.card_no_budget);
        btnCreateFirstBudget = view.findViewById(R.id.btn_create_first_budget);
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(BudgetViewModel.class);

        viewModel.getDisplayMonthText().observe(getViewLifecycleOwner(), displayMonth -> {
            tvCurrentMonth.setText(displayMonth);
        });

        viewModel.getCurrentBudget().observe(getViewLifecycleOwner(), budget -> {
            this.currentBudget = budget;
            updateUI();
        });

        viewModel.getCurrentExpense().observe(getViewLifecycleOwner(), spent -> {
            this.currentSpentAmount = (spent != null) ? spent : 0L;
            updateUI();
        });
    }

    private void setupListeners() {
        btnPrevMonth.setOnClickListener(v -> viewModel.previousMonth());
        btnNextMonth.setOnClickListener(v -> viewModel.nextMonth());
        if (layoutMonthSelector != null) {
            layoutMonthSelector.setOnClickListener(v -> showMonthYearPickerDialog());
        }

        btnSetBudget.setOnClickListener(v -> showSetBudgetDialog());
        btnCreateFirstBudget.setOnClickListener(v -> showSetBudgetDialog());
    }

    private void updateUI() {
        if (currentBudget == null || currentBudget.getLimitAmount() <= 0) {
            cardNoBudget.setVisibility(View.VISIBLE);
            cardBudgetOverview.setVisibility(View.GONE);
            cardBudgetWarning.setVisibility(View.GONE);
            return;
        }

        cardNoBudget.setVisibility(View.GONE);
        cardBudgetOverview.setVisibility(View.VISIBLE);

        long limit = currentBudget.getLimitAmount();
        long spent = currentSpentAmount;
        long remaining = limit - spent;

        tvBudgetLimit.setText(formatCurrency(limit));
        tvTotalSpent.setText(formatCurrency(spent));

        int percentage = viewModel.calculateUsagePercentage(limit, spent);
        tvUsagePercentage.setText(percentage + "%");
        progressBudget.setProgress(Math.min(percentage, 100));

        BudgetViewModel.WarningStatus warningStatus = viewModel.calculateWarningStatus(limit, spent);

        if (remaining < 0) {
            tvRemainingAmount.setText("-" + formatCurrency(Math.abs(remaining)));
        } else {
            tvRemainingAmount.setText(formatCurrency(remaining));
        }

        updateWarningUI(warningStatus, percentage, remaining, limit);
    }

    private void updateWarningUI(BudgetViewModel.WarningStatus status, int percentage, long remaining, long limit) {
        if (getContext() == null) return;

        switch (status) {
            case NORMAL:
                cardBudgetWarning.setVisibility(View.GONE);
                progressBudget.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.budget_normal));
                tvRemainingAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.budget_normal));
                break;

            case WARNING_80:
                cardBudgetWarning.setVisibility(View.VISIBLE);
                layoutWarningBg.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.warning_bg_light));
                cardBudgetWarning.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.budget_warning));
                ivWarningIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.budget_warning)));
                tvWarningMessage.setText("Cảnh báo: Bạn đã sử dụng " + percentage + "% ngân sách tháng này!");
                tvWarningMessage.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
                progressBudget.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.budget_warning));
                tvRemainingAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.budget_warning));
                break;

            case OVER_BUDGET:
                cardBudgetWarning.setVisibility(View.VISIBLE);
                layoutWarningBg.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.danger_bg_light));
                cardBudgetWarning.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.budget_danger));
                ivWarningIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.budget_danger)));
                tvWarningMessage.setText("CẢNH BÁO VƯỢT NGÂN SÁCH: Tổng chi tiêu đã vượt hạn mức " + formatCurrency(Math.abs(remaining)) + "!");
                tvWarningMessage.setTextColor(ContextCompat.getColor(requireContext(), R.color.budget_danger));
                progressBudget.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.budget_danger));
                tvRemainingAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.budget_danger));
                break;
        }
    }

    private void showSetBudgetDialog() {
        if (getContext() == null) return;

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_set_budget, null);

        TextView tvDialogMonth = dialogView.findViewById(R.id.tv_dialog_month);
        TextInputLayout tilAmount = dialogView.findViewById(R.id.til_budget_amount);
        EditText etAmount = dialogView.findViewById(R.id.et_budget_amount);
        MaterialButton btnDelete = dialogView.findViewById(R.id.btn_delete_budget);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btn_cancel_budget);
        MaterialButton btnSave = dialogView.findViewById(R.id.btn_save_budget);

        String monthStr = viewModel.getDisplayMonthText().getValue();
        if (monthStr != null) {
            tvDialogMonth.setText(monthStr);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();

        if (currentBudget != null && currentBudget.getLimitAmount() > 0) {
            etAmount.setText(String.valueOf(currentBudget.getLimitAmount()));
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Xóa ngân sách")
                        .setMessage("Bạn có chắc chắn muốn xóa ngân sách tháng này không?")
                        .setPositiveButton("Xóa", (dialogInterface, i) -> {
                            viewModel.deleteCurrentBudget();
                            Toast.makeText(requireContext(), "Đã xóa ngân sách thành công!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        })
                        .setNegativeButton("Hủy", null)
                        .show();
            });
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String inputStr = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
            if (TextUtils.isEmpty(inputStr)) {
                tilAmount.setError("Vui lòng nhập số tiền hạn mức");
                return;
            }

            try {
                long amount = Long.parseLong(inputStr);
                if (amount <= 0) {
                    tilAmount.setError("Hạn mức phải lớn hơn 0");
                    return;
                }

                viewModel.saveOrUpdateBudget(amount);
                Toast.makeText(requireContext(), "Lưu ngân sách thành công!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } catch (NumberFormatException e) {
                tilAmount.setError("Số tiền không hợp lệ");
            }
        });

        dialog.show();
    }

    private void showMonthYearPickerDialog() {
        if (getContext() == null) return;

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_month_year_picker, null);
        NumberPicker pickerMonth = dialogView.findViewById(R.id.picker_month);
        NumberPicker pickerYear = dialogView.findViewById(R.id.picker_year);

        String[] monthNames = new String[12];
        for (int i = 0; i < 12; i++) {
            monthNames[i] = String.format(Locale.getDefault(), "Tháng %02d", (i + 1));
        }
        pickerMonth.setMinValue(1);
        pickerMonth.setMaxValue(12);
        pickerMonth.setDisplayedValues(monthNames);

        int currentYear = viewModel.getCurrentYear();
        pickerYear.setMinValue(1970);
        pickerYear.setMaxValue(2100);

        pickerMonth.setValue(viewModel.getCurrentMonth());
        pickerYear.setValue(currentYear);

        new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Chọn", (dialog, which) -> {
                    int selectedMonth = pickerMonth.getValue();
                    int selectedYear = pickerYear.getValue();
                    viewModel.setMonthAndYear(selectedYear, selectedMonth);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String formatCurrency(long amount) {
        NumberFormat formatter = NumberFormat.getInstance(new Locale("vi", "VN"));
        return formatter.format(amount) + " ₫";
    }
}
