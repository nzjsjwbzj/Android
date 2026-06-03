package com.example.smartnutrition.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartnutrition.R;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying nutrition records.
 */
public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.ViewHolder> {

    private List<Record> records = new ArrayList<>();
    private OnItemClickListener clickListener;
    private OnItemLongClickListener longClickListener;

    public interface OnItemClickListener {
        void onItemClick(Record record);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Record record);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.clickListener = listener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void setRecords(List<Record> records) {
        this.records = records != null ? records : new ArrayList<>();
        notifyDataSetChanged();
    }

    public Record getRecordAt(int position) {
        return records.get(position);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Record record = records.get(position);
        holder.tvTime.setText(DateUtils.formatTime(record.getTimestamp()));
        holder.tvFoodName.setText(record.getFoodName());
        holder.tvCalories.setText(record.getCalories() + " " + record.getUnit());
        holder.tvMealType.setText(record.getMealType());

        // Show advice preview if available
        if (record.getAdvice() != null && !record.getAdvice().isEmpty()) {
            holder.tvAdvicePreview.setText(record.getAdvice());
            holder.tvAdvicePreview.setVisibility(View.VISIBLE);
        } else {
            holder.tvAdvicePreview.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onItemClick(record);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onItemLongClick(record);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvFoodName, tvCalories, tvMealType, tvAdvicePreview;

        ViewHolder(View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvFoodName = itemView.findViewById(R.id.tv_food_name);
            tvCalories = itemView.findViewById(R.id.tv_calories);
            tvMealType = itemView.findViewById(R.id.tv_meal_type);
            tvAdvicePreview = itemView.findViewById(R.id.tv_advice_preview);
        }
    }
}
