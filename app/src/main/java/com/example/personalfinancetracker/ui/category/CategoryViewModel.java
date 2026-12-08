
package com.example.personalfinancetracker.ui.category;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.personalfinancetracker.data.model.Category;
import com.example.personalfinancetracker.repository.CategoryRepository;

import java.util.List;

public class CategoryViewModel extends AndroidViewModel {

    private final CategoryRepository repository;

    public CategoryViewModel(@NonNull Application application) {
        super(application);
        repository = new CategoryRepository(application);
    }

    // Lấy tất cả danh mục
    public LiveData<List<Category>> getAllCategories() {
        return repository.getAllCategories();
    }

    // Lọc danh mục theo INCOME hoặc EXPENSE
    public LiveData<List<Category>> getCategoriesByType(String type) {
        return repository.getCategoriesByType(type);
    }

    // Thêm danh mục mới
    public void insertCategory(String name, String type, String iconName) {
        Category category = new Category(
                name.trim(),
                type,
                iconName
        );

        repository.insert(category);
    }

    // Sửa danh mục
    public void updateCategory(
            Category category,
            CategoryRepository.OperationCallback callback
    ) {
        repository.update(category, callback);
    }

    // Xóa danh mục
    public void deleteCategory(
            Category category,
            CategoryRepository.OperationCallback callback
    ) {
        repository.delete(category, callback);
    }
}
