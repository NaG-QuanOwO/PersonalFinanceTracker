package com.example.personalfinancetracker.ui.transaction;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancetracker.R;
import com.example.personalfinancetracker.databinding.ItemTransactionBinding;
import com.example.personalfinancetracker.ui.transaction.TransactionViewModel.TransactionDisplayItem;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(TransactionDisplayItem item);
    }

    private final List<TransactionDisplayItem> items = new ArrayList<>();
    private final DecimalFormat formatter;
    private final OnTransactionClickListener listener;

    public TransactionAdapter(OnTransactionClickListener listener) {
        this.listener = listener;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        this.formatter = new DecimalFormat("#,###", symbols);
    }

    public void setItems(List<TransactionDisplayItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTransactionBinding binding = ItemTransactionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TransactionViewHolder(binding, formatter, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionBinding binding;
        private final DecimalFormat formatter;
        private final OnTransactionClickListener listener;

        TransactionViewHolder(
                ItemTransactionBinding binding,
                DecimalFormat formatter,
                OnTransactionClickListener listener) {
            super(binding.getRoot());
            this.binding = binding;
            this.formatter = formatter;
            this.listener = listener;
        }

        void bind(TransactionDisplayItem item) {
            Context context = binding.getRoot().getContext();
            binding.tvTransactionTitle.setText(item.getDisplayTitle());

            String subtitle = item.getCategoryName() + " • " + item.getFormattedDate();
            binding.tvTransactionSubtitle.setText(subtitle);

            String formattedAmount = formatter.format(item.getTransaction().getAmount()) + " ₫";
            if (item.isIncome()) {
                binding.tvTransactionAmount.setText("+" + formattedAmount);
                binding.tvTransactionAmount.setTextColor(ContextCompat.getColor(context, R.color.income_green));
                binding.imgCategoryIcon.setImageResource(R.drawable.ic_arrow_upward);
                binding.imgCategoryIcon.setColorFilter(ContextCompat.getColor(context, R.color.income_green));
            } else {
                binding.tvTransactionAmount.setText("-" + formattedAmount);
                binding.tvTransactionAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red));
                binding.imgCategoryIcon.setImageResource(R.drawable.ic_arrow_downward);
                binding.imgCategoryIcon.setColorFilter(ContextCompat.getColor(context, R.color.expense_red));
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTransactionClick(item);
                }
            });
        }
    }
}
