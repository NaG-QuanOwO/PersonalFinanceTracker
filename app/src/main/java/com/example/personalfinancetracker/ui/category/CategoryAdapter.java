
package com.example.personalfinancetracker.ui.category;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancetracker.R;
import com.example.personalfinancetracker.data.model.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter
        extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    public interface OnCategoryActionListener {
        void onEdit(Category category);
        void onDelete(Category category);
    }

    private final List<Category> categories = new ArrayList<>();
    private final OnCategoryActionListener listener;

    public CategoryAdapter(OnCategoryActionListener listener) {
        this.listener = listener;
    }

    public void setCategories(List<Category> newCategories) {
        categories.clear();

        if (newCategories != null) {
            categories.addAll(newCategories);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);

        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CategoryViewHolder holder, int position) {

        Category category = categories.get(position);

        holder.tvCategoryName.setText(category.getName());

        String type = category.getType();
        if ("INCOME".equalsIgnoreCase(type)) {
            holder.tvCategoryType.setText(R.string.category_income);
        } else {
            holder.tvCategoryType.setText(R.string.category_expense);
        }

        holder.tvCategoryIcon.setText(
                getIconSymbol(category.getIconName())
        );

        holder.btnEditCategory.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(category);
            }
        });

        holder.btnDeleteCategory.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(category);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    private String getIconSymbol(String iconName) {
        if (iconName == null) {
            return "●";
        }

        switch (iconName) {
            case "ic_food":
                return "🍽";
            case "ic_transport":
                return "🚗";
            case "ic_shopping":
                return "🛍";
            case "ic_education":
                return "📚";
            case "ic_salary":
                return "💰";
            case "ic_bonus":
                return "🎁";
            default:
                return "●";
        }
    }

    static class CategoryViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvCategoryIcon;
        TextView tvCategoryName;
        TextView tvCategoryType;

        Button btnEditCategory;
        Button btnDeleteCategory;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCategoryIcon =
                    itemView.findViewById(R.id.tvCategoryIcon);

            tvCategoryName =
                    itemView.findViewById(R.id.tvCategoryName);

            tvCategoryType =
                    itemView.findViewById(R.id.tvCategoryType);

            btnEditCategory =
                    itemView.findViewById(R.id.btnEditCategory);

            btnDeleteCategory =
                    itemView.findViewById(R.id.btnDeleteCategory);
        }
    }
}
