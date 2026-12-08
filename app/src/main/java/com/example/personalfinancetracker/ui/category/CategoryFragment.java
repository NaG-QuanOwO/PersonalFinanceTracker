
package com.example.personalfinancetracker.ui.category;

import com.example.personalfinancetracker.ui.settings.SettingsPreferences;
import java.text.Collator;
import java.util.Locale;

import android.app.Activity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.appcompat.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancetracker.R;
import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.repository.CategoryRepository;

import java.util.ArrayList;
import java.util.List;

public class CategoryFragment extends Fragment {

    private CategoryViewModel viewModel;
    private CategoryAdapter adapter;
    private TextView tvEmptyCategories;

    private List<Category> allCategories = new ArrayList<>();
    private String selectedType = "EXPENSE";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_categories,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this)
                .get(CategoryViewModel.class);

        tvEmptyCategories = view.findViewById(
                R.id.tvEmptyCategories
        );

        RecyclerView rvCategories =
                view.findViewById(R.id.rvCategories);

        rvCategories.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        adapter = new CategoryAdapter(
                new CategoryAdapter.OnCategoryActionListener() {

                    @Override
                    public void onEdit(Category category) {
                        showCategoryDialog(category);
                    }

                    @Override
                    public void onDelete(Category category) {
                        confirmDelete(category);
                    }
                }
        );

        rvCategories.setAdapter(adapter);

        // Lọc danh mục Thu nhập / Chi tiêu
        RadioGroup rgCategoryType =
                view.findViewById(R.id.rgCategoryType);

        rgCategoryType.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    if (checkedId == R.id.rbIncome) {
                        selectedType = "INCOME";
                    } else {
                        selectedType = "EXPENSE";
                    }

                    displayCategories();
                }
        );

        // Nút thêm danh mục
        view.findViewById(R.id.btnAddCategory)
                .setOnClickListener(v -> {
                    Toast.makeText(
                            requireContext(),
                            "Đã nhận sự kiện Thêm danh mục",
                            Toast.LENGTH_SHORT
                    ).show();

                    showCategoryDialog(null);
                });
        // Quan sát dữ liệu thật từ Room
        viewModel.getAllCategories().observe(
                getViewLifecycleOwner(),
                categories -> {

                    allCategories = categories == null
                            ? new ArrayList<>()
                            : new ArrayList<>(categories);

                    displayCategories();
                }
        );
    }

    @Override
    public void onResume() {
        super.onResume();

        if (adapter != null) {
            displayCategories();
        }
    }

    private void displayCategories() {

        List<Category> filtered = new ArrayList<>();

        for (Category category : allCategories) {

            if (selectedType.equalsIgnoreCase(
                    category.getType())) {

                filtered.add(category);
            }
        }


        if (SettingsPreferences.isCategorySortAz(requireContext())) {

            Collator collator = Collator.getInstance(
                    Locale.forLanguageTag("vi-VN")
            );

            collator.setStrength(Collator.PRIMARY);

            filtered.sort((a, b) ->
                    collator.compare(a.getName(), b.getName())
            );
        }

        if (adapter != null) {
            adapter.setCategories(filtered);
        }


        if (tvEmptyCategories != null) {
            tvEmptyCategories.setVisibility(
                    filtered.isEmpty()
                            ? View.VISIBLE
                            : View.GONE
            );
        }
    }

    // Kiểm tra danh mục trùng tên trong cùng loại
    private boolean isDuplicate(
            String name,
            String type,
            int excludedId) {

        for (Category category : allCategories) {

            if (category.getId() != excludedId
                    && type.equalsIgnoreCase(category.getType())
                    && name.equalsIgnoreCase(
                    category.getName().trim())) {

                return true;
            }
        }

        return false;
    }

    // Form dùng chung cho thêm và sửa
    private void showCategoryDialog(@Nullable Category existing) {

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_category, null);

        EditText etName =
                dialogView.findViewById(R.id.etCategoryName);

        RadioButton rbExpense =
                dialogView.findViewById(R.id.rbDialogExpense);

        RadioButton rbIncome =
                dialogView.findViewById(R.id.rbDialogIncome);

        Spinner spIcon =
                dialogView.findViewById(R.id.spCategoryIcon);

        String[] iconValues = getResources().getStringArray(
                R.array.category_icon_values
        );

        boolean isEditing = existing != null;

        if (isEditing) {

            etName.setText(existing.getName());

            if ("INCOME".equalsIgnoreCase(existing.getType())) {
                rbIncome.setChecked(true);
            } else {
                rbExpense.setChecked(true);
            }

            for (int i = 0; i < iconValues.length; i++) {
                if (iconValues[i].equals(existing.getIconName())) {
                    spIcon.setSelection(i);
                    break;
                }
            }

        } else if ("INCOME".equals(selectedType)) {

            rbIncome.setChecked(true);
        }

        String title = isEditing
                ? getString(R.string.category_dialog_edit_title)
                : getString(R.string.category_dialog_add_title);

        AlertDialog dialog = new MaterialAlertDialogBuilder(
                requireContext()
        )
                .setTitle(title)
                .setView(dialogView)
                .setNegativeButton(
                        R.string.category_cancel,
                        (d, which) -> d.dismiss()
                )
                .setPositiveButton(
                        R.string.category_save,
                        null
                )
                .create();

        dialog.setOnShowListener(ignored -> {

            Button btnSave = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            );

            btnSave.setOnClickListener(v -> {

                String name = etName.getText()
                        .toString().trim();

                if (name.isEmpty()) {

                    etName.setError(
                            getString(R.string.category_name_required)
                    );

                    etName.requestFocus();
                    return;
                }

                String type = rbIncome.isChecked()
                        ? "INCOME"
                        : "EXPENSE";

                int position = spIcon.getSelectedItemPosition();

                String iconName = "ic_other";

                if (position >= 0 && position < iconValues.length) {
                    iconName = iconValues[position];
                }

                int excludedId = isEditing
                        ? existing.getId()
                        : -1;

                if (isDuplicate(name, type, excludedId)) {

                    etName.setError(
                            "Danh mục này đã tồn tại"
                    );

                    etName.requestFocus();
                    return;
                }

                if (!isEditing) {

                    viewModel.insertCategory(
                            name,
                            type,
                            iconName
                    );

                    dialog.dismiss();

                } else {

                    // Tạo bản sao để không sửa trực tiếp
                    // đối tượng đang được Room quan sát
                    Category updated = new Category(
                            name,
                            type,
                            iconName
                    );

                    updated.setId(existing.getId());

                    btnSave.setEnabled(false);

                    viewModel.updateCategory(
                            updated,
                            new CategoryRepository.OperationCallback() {

                                @Override
                                public void onSuccess() {

                                    runOnUiThreadSafe(() -> {
                                        dialog.dismiss();
                                        showMessage(
                                                "Cập nhật danh mục thành công"
                                        );
                                    });
                                }

                                @Override
                                public void onError(String message) {

                                    runOnUiThreadSafe(() -> {
                                        btnSave.setEnabled(true);
                                        showMessage(message);
                                    });
                                }
                            }
                    );
                }
            });
        });

        dialog.show();
    }

    // Xác nhận trước khi xóa
    private void confirmDelete(Category category) {

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa danh mục")
                .setMessage(
                        "Bạn có chắc muốn xóa danh mục \""
                                + category.getName() + "\"?"
                )
                .setNegativeButton(
                        "Hủy",
                        (dialog, which) -> dialog.dismiss()
                )
                .setPositiveButton(
                        "Xóa",
                        (dialog, which) -> {

                            viewModel.deleteCategory(
                                    category,
                                    new CategoryRepository.OperationCallback() {

                                        @Override
                                        public void onSuccess() {

                                            runOnUiThreadSafe(() ->
                                                    showMessage(
                                                            "Xóa danh mục thành công"
                                                    )
                                            );
                                        }

                                        @Override
                                        public void onError(String message) {

                                            runOnUiThreadSafe(() ->
                                                    showMessage(message)
                                            );
                                        }
                                    }
                            );
                        }
                )
                .show();
    }

    // Callback từ Repository chạy ở luồng nền.
    // Chỉ cập nhật giao diện trên main thread.
    private void runOnUiThreadSafe(Runnable action) {

        Activity activity = getActivity();

        if (activity == null) {
            return;
        }

        activity.runOnUiThread(() -> {

            if (isAdded() && getView() != null) {
                action.run();
            }
        });
    }

    private void showMessage(String message) {

        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
