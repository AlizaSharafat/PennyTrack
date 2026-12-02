package com.pennytrack.app.util;

import com.pennytrack.app.R;

public final class IconCatalog {

    public static final String[] KEYS = {
            "cart", "food", "car", "bag", "movie", "school",
            "bolt", "health", "home", "coffee", "phone", "flight",
            "gift", "work", "laptop", "trending", "wallet", "category"
    };

    private static final int[] RESOURCES = {
            R.drawable.ic_cat_cart, R.drawable.ic_cat_food, R.drawable.ic_cat_car,
            R.drawable.ic_cat_bag, R.drawable.ic_cat_movie, R.drawable.ic_cat_school,
            R.drawable.ic_cat_bolt, R.drawable.ic_cat_health, R.drawable.ic_cat_home,
            R.drawable.ic_cat_coffee, R.drawable.ic_cat_phone, R.drawable.ic_cat_flight,
            R.drawable.ic_cat_gift, R.drawable.ic_cat_work, R.drawable.ic_cat_laptop,
            R.drawable.ic_cat_trending, R.drawable.ic_cat_wallet, R.drawable.ic_cat_category
    };

    private IconCatalog() {
    }

    public static int resFor(String key) {
        if (key != null) {
            for (int i = 0; i < KEYS.length; i++) {
                if (KEYS[i].equals(key)) {
                    return RESOURCES[i];
                }
            }
        }
        return R.drawable.ic_cat_category;
    }

    public static int resAt(int index) {
        return RESOURCES[index];
    }
}
