package com.example.churchmanagementapp.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.model.Member;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class AttendanceAdapter extends RecyclerView.Adapter<AttendanceAdapter.Holder> {
    public static class Item {
        public final Member member;
        public boolean present;

        Item(Member member, boolean present) {
            this.member = member;
            this.present = present;
        }
    }

    private final List<Item> items = new ArrayList<>();
    private boolean readOnly = false;

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public void submit(List<Member> members, Set<Long> presentIds) {
        items.clear();
        for (Member member : members) {
            items.add(new Item(member, presentIds.contains(member.id)));
        }
        notifyDataSetChanged();
    }

    public List<Long> getPresentMemberIds() {
        List<Long> ids = new ArrayList<>();
        for (Item item : items) {
            if (item.present) {
                ids.add(item.member.id);
            }
        }
        return ids;
    }

    public int getPresentCount() {
        int count = 0;
        for (Item item : items) {
            if (item.present) {
                count++;
            }
        }
        return count;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_attendance_row, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Item item = items.get(position);
        holder.name.setText(item.member.fullName);
        holder.meta.setText(item.member.baptismName + " · " + item.member.phoneNumber);
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(item.present);
        holder.check.setEnabled(!readOnly);
        holder.check.setOnCheckedChangeListener(readOnly ? null :
                (buttonView, isChecked) -> item.present = isChecked);
        holder.itemView.setOnClickListener(readOnly ? null : v -> holder.check.toggle());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final CheckBox check;
        final TextView name;
        final TextView meta;

        Holder(@NonNull View itemView) {
            super(itemView);
            check = itemView.findViewById(R.id.checkPresent);
            name = itemView.findViewById(R.id.memberName);
            meta = itemView.findViewById(R.id.memberMeta);
        }
    }
}
