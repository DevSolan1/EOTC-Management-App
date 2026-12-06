package com.example.churchmanagementapp.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.churchmanagementapp.R;

import java.util.ArrayList;
import java.util.List;

public class SimpleRowAdapter extends RecyclerView.Adapter<SimpleRowAdapter.RowViewHolder> {
    public static class Row {
        public final long id;
        public final String title;
        public final String subtitle;

        public Row(long id, String title, String subtitle) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    public interface OnRowClickListener {
        void onRowClick(Row row);
    }

    private final List<Row> items = new ArrayList<>();
    private final OnRowClickListener listener;

    public SimpleRowAdapter(OnRowClickListener listener) {
        this.listener = listener;
    }

    public void submit(List<Row> rows) {
        items.clear();
        items.addAll(rows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RowViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_simple_row, parent, false);
        return new RowViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RowViewHolder holder, int position) {
        Row row = items.get(position);
        holder.title.setText(row.title);
        holder.subtitle.setText(row.subtitle);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRowClick(row);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RowViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;

        RowViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.rowTitle);
            subtitle = itemView.findViewById(R.id.rowSubtitle);
        }
    }
}
