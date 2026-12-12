package ru.raspisanie.widget;

import android.content.Context;

/** Чтение и запись настроек в память телефона. */
final class Store {

    private static final String PREFS = "cfg";
    private static final String KEY = "json";

    static Config load(Context ctx) {
        String s = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null);
        if (s == null || s.isEmpty()) {
            return Config.defaults();
        }
        return Config.fromJson(s);
    }

    static void save(Context ctx, Config c) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, c.toJson())
                .apply();
    }

    static void reset(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY)
                .apply();
    }

    private Store() {
    }
}
