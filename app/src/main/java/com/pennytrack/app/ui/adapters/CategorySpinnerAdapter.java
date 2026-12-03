package com.pennytrack.app.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.IconCatalog;
import com.pennytrack.app.util.Money;

import java.util.ArrayList;
import java.util.List;

public class CategorySpinnerAdapter extends BaseAdapter {

    public static final int POSITION_PLACEHOLDER = 0;

    private final Context context;
    private final LayoutInflater inflater;
    private final String placeholder;
    private final boolean withCreateRow;
    private final List<Category> categories = new ArrayList<>();

    public CategorySpinnerAdapter(Context context, String placeholder, boolean withCreateRow) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.placeholder = placeholder;
        this.withCreateRow = withCreateRow;
    }

    public void setCategories(List<Category> items) {
        categories.clear();
        categories.addAll(items);
        notifyDataSetChanged();
    }

    private int offset() {
        return withCreateRow ? 2 : 1;
    }

    public boolean isCreateRow(int position) {
        return withCreateRow && position == 1;
    }

    public Category getCategory(int position) {
        int index = position - offset();
        return index >= 0 && index < categories.size() ? categories.get(index) : null;
    }

    public int positionOf(String categoryId) {
        if (categoryId == null) {
            return POSITION_PLACEHOLDER;
        }
        for (int i = 0; i < categories.size(); i++) {
            if (categoryId.equals(categories.get(i).id)) {
                return i + offset();
            }
        }
        return POSITION_PLACEHOLDER;
    }

    @Override
    public int getCount() {
        return categories.size() + offset();
    }

    @Override
    public Object getItem(int position) {
        return getCategory(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView != null ? convertView : inflater.inflate(R.layout.item_spinner_category, parent, false);
        ImageView ivIcon = view.findViewById(R.id.ivIcon);
        TextView tvName = view.findViewById(R.id.tvName);
        Category category = getCategory(position);
        if (category == null) {
            ivIcon.setVisibility(View.GONE);
            tvName.setText(placeholder);
            tvName.setTextColor(UiUtil.color(context, R.color.text_tertiary));
        } else {
            ivIcon.setVisibility(View.VISIBLE);
            ivIcon.setImageResource(IconCatalog.resFor(category.icon));
            tvName.setText(category.name);
            tvName.setTextColor(UiUtil.color(context, R.color.text_primary));
        }
        return view;
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        View view = convertView != null ? convertView : inflater.inflate(R.layout.item_spinner_category_dropdown, parent, false);
        View row = view.findViewById(R.id.dropdownRow);
        View iconBox = view.findViewById(R.id.iconBox);
        ImageView ivIcon = view.findViewById(R.id.ivIcon);
        TextView tvName = view.findViewById(R.id.tvName);
        TextView tvSubtitle = view.findViewById(R.id.tvSubtitle);

        row.setBackground(null);
        iconBox.setVisibility(View.VISIBLE);
        tvSubtitle.setVisibility(View.GONE);
        tvName.setTextColor(UiUtil.color(context, R.color.text_primary));

        if (isCreateRow(position)) {
            row.setBackgroundResource(R.drawable.bg_create_row);
            ivIcon.setImageResource(R.drawable.ic_add);
            UiUtil.tint(ivIcon, UiUtil.color(context, R.color.income_green));
            tvName.setText(R.string.create_new_category);
            tvSubtitle.setVisibility(View.VISIBLE);
            tvSubtitle.setText(R.string.create_new_category_hint);
            return view;
        }

        Category category = getCategory(position);
        if (category == null) {
            iconBox.setVisibility(View.GONE);
            tvName.setText(placeholder);
            tvName.setTextColor(UiUtil.color(context, R.color.text_tertiary));
            return view;
        }

        ivIcon.setImageResource(IconCatalog.resFor(category.icon));
        UiUtil.tint(ivIcon, UiUtil.color(context, R.color.text_primary));
        tvName.setText(category.name);
        if (category.budget > 0) {
            tvSubtitle.setVisibility(View.VISIBLE);
            tvSubtitle.setText(context.getString(R.string.category_default_budget, Money.format(category.budget)));
        }
        return view;
    }
}
