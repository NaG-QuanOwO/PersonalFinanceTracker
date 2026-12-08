package com.example.personalfinancetracker.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;

public final class SettingsPreferences {

    private static final String PREFS_NAME = "finance_settings";
    private static final String KEY_SORT_AZ = "sort_categories_az";

    private SettingsPreferences() {
    }

    public static boolean isCategorySortAz(Context context) {
        SharedPreferences preferences =
                context.getApplicationContext()
                        .getSharedPreferences(
                                PREFS_NAME,
                                Context.MODE_PRIVATE
                        );

        return preferences.getBoolean(KEY_SORT_AZ, false);
    }

    public static void setCategorySortAz(
            Context context,
            boolean enabled
    ) {
        SharedPreferences preferences =
                context.getApplicationContext()
                        .getSharedPreferences(
                                PREFS_NAME,
                                Context.MODE_PRIVATE
                        );

        preferences.edit()
                .putBoolean(KEY_SORT_AZ, enabled)
                .apply();
    }
}
