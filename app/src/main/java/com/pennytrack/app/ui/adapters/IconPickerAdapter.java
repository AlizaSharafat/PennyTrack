package com.pennytrack.app.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pennytrack.app.R;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.IconCatalog;

public class IconPickerAdapter extends RecyclerView.Adapter<IconPickerAdapter.Holder> {

    private int selected = 0;

    public String getSelectedKey() {
        return IconCatalog.KEYS[selected];
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_icon_choice, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(position);
    }

    @Override
    public int getItemCount() {
        return IconCatalog.KEYS.length;
    }

    final class Holder extends RecyclerView.ViewHolder {
        private final ImageView ivIcon;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivIcon);
        }

        void bind(int position) {
            Context context = itemView.getContext();
            boolean isSelected = position == selected;
            ivIcon.setImageResource(IconCatalog.resAt(position));
            UiUtil.tint(ivIcon, UiUtil.color(context, isSelected ? R.color.income_green : R.color.text_secondary));
            itemView.setBackgroundResource(isSelected ? R.drawable.bg_icon_selected : R.drawable.bg_icon_square);
            itemView.setOnClickListener(v -> {
                int adapterPosition = getBindingAdapterPosition();
                if (adapterPosition == RecyclerView.NO_POSITION || adapterPosition == selected) {
                    return;
                }
                int previous = selected;
                selected = adapterPosition;
                notifyItemChanged(previous);
                notifyItemChanged(selected);
            });
        }
    }
}
