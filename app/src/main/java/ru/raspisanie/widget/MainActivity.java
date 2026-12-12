package ru.raspisanie.widget;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Экран настроек: оформление виджета, время звонков и расписание уроков. */
public class MainActivity extends Activity {

    private static final int BG = 0xFF121214;
    private static final int CARD = 0xFF1C1C1F;
    private static final int FIELD = 0xFF2A2A2E;
    private static final int TXT = 0xFFFFFFFF;
    private static final int TXT2 = 0xFF9A9AA2;
    private static final int ON = 0xFF2F6BFF;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static final int[] ACCENTS = {
            0xFF2F6BFF, 0xFF1F9D63, 0xFFE0662F, 0xFF8B5CF6, 0xFFEC4899, 0xFFE11D48
    };
    private static final int[] BGS = {
            0xFF0B0B0D, 0xFF1C1C1E, 0xFF0F172A, 0xFF14291F, 0xFF2A1220, 0xFFF4F1EA
    };

    private static final class LessonRow {
        EditText num;
        EditText name;
        EditText abbr;
        EditText room;
        View view;
    }

    private Config cfg;
    private float dens;
    private LinearLayout lessonsBox;
    private final TextView[] tabBtns = new TextView[Config.DAYS];
    private final TextView[] setBtns = new TextView[2];
    private final TextView[] sizeBtns = new TextView[3];
    private final EditText[][][] bellEdits = new EditText[2][Config.BELLS][2];
    private final List<LessonRow> rows = new ArrayList<>();
    private int curDay = 0;

    // ---------------------------------------------------------------- вспомогательные

    private int dp(int v) {
        return Math.round(v * dens);
    }

    private GradientDrawable round(int fill, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable circle(int fill, int strokeColor, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        g.setStroke(dp(strokeDp), strokeColor);
        return g;
    }

    private LinearLayout vbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout hbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    private LinearLayout.LayoutParams margin(LinearLayout.LayoutParams p, int l, int t, int r, int b) {
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            t.setTypeface(null, Typeface.BOLD);
        }
        return t;
    }

    private TextView chip(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(TXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        t.setClickable(true);
        t.setBackground(round(FIELD, 10));
        return t;
    }

    private void mark(TextView t, boolean on) {
        t.setBackground(round(on ? ON : FIELD, 10));
    }

    private EditText field(String value, String hint) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setHint(hint);
        e.setTextColor(TXT);
        e.setHintTextColor(0xFF6A6A72);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setSingleLine(true);
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        e.setBackground(round(FIELD, 8));
        return e;
    }

    private EditText timeField(String value) {
        EditText e = field(value, "08:30");
        e.setInputType(InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        e.setGravity(Gravity.CENTER);
        return e;
    }

    private LinearLayout card(LinearLayout parent, String title) {
        LinearLayout c = vbox();
        c.setBackground(round(CARD, 16));
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        parent.addView(c, margin(lp(MATCH, WRAP), 0, 0, 0, 12));
        c.addView(text(title, 17, TXT, true));
        return c;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private static int toInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    // ---------------------------------------------------------------- экран

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cfg = Store.load(this);
        dens = getResources().getDisplayMetrics().density;

        LinearLayout root = vbox();
        root.setBackgroundColor(BG);

        ScrollView sv = new ScrollView(this);
        LinearLayout content = vbox();
        content.setPadding(dp(16), dp(16), dp(16), dp(16));
        sv.addView(content);
        root.addView(sv, lp(MATCH, 0, 1f));

        content.addView(text("Расписание", 26, TXT, true));
        content.addView(text("Добавить виджет: удерживайте пустое место на рабочем столе, "
                + "затем «Виджеты» и «Расписание» (4×2). Нажатие на виджет открывает эти настройки.",
                13, TXT2, false), margin(lp(WRAP, WRAP), 0, 4, 0, 14));

        buildStyleCard(content);
        buildBellsCard(content);
        buildLessonsCard(content);

        LinearLayout bar = hbox();
        bar.setBackgroundColor(CARD);
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        TextView reset = chip("Сбросить");
        TextView save = chip("Сохранить");
        save.setTypeface(null, Typeface.BOLD);
        mark(save, true);
        reset.setOnClickListener(v1 -> confirmReset());
        save.setOnClickListener(v1 -> save());
        bar.addView(reset, margin(lp(0, WRAP, 1f), 0, 0, 8, 0));
        bar.addView(save, lp(0, WRAP, 2f));
        root.addView(bar, lp(MATCH, WRAP));

        setContentView(root);

        int wd = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7;
        showDay(wd < Config.DAYS ? wd : 0);
    }

    private void buildStyleCard(LinearLayout content) {
        LinearLayout style = card(content, "Оформление виджета");

        style.addView(text("Цвет акцента", 13, TXT2, false), margin(lp(WRAP, WRAP), 0, 10, 0, 6));
        LinearLayout accentRow = hbox();
        style.addView(accentRow);
        fillSwatches(accentRow, ACCENTS, true);

        style.addView(text("Фон", 13, TXT2, false), margin(lp(WRAP, WRAP), 0, 12, 0, 6));
        LinearLayout bgRow = hbox();
        style.addView(bgRow);
        fillSwatches(bgRow, BGS, false);

        style.addView(text("Размер текста", 13, TXT2, false), margin(lp(WRAP, WRAP), 0, 12, 0, 6));
        LinearLayout sizeRow = hbox();
        String[] sizeNames = {"Мелкий", "Средний", "Крупный"};
        for (int i = 0; i < 3; i++) {
            final int si = i;
            TextView t = chip(sizeNames[i]);
            sizeBtns[i] = t;
            t.setOnClickListener(v1 -> {
                cfg.size = si;
                markSize();
            });
            sizeRow.addView(t, margin(lp(0, WRAP, 1f), 0, 0, i < 2 ? 6 : 0, 0));
        }
        style.addView(sizeRow);
        markSize();

        Switch sw = new Switch(this);
        sw.setText("Показывать время конца урока");
        sw.setTextColor(TXT);
        sw.setChecked(cfg.showEnd);
        sw.setOnCheckedChangeListener((b, on) -> cfg.showEnd = on);
        style.addView(sw, margin(lp(MATCH, WRAP), 0, 14, 0, 0));
    }

    private void fillSwatches(final LinearLayout row, final int[] colors, final boolean forAccent) {
        row.removeAllViews();
        int cur = forAccent ? cfg.accent : cfg.bg;
        for (final int col : colors) {
            View v = new View(this);
            boolean sel = (col == cur);
            v.setBackground(circle(col, sel ? 0xFFFFFFFF : 0xFF555560, sel ? 3 : 1));
            v.setClickable(true);
            v.setOnClickListener(v1 -> {
                if (forAccent) {
                    cfg.accent = col;
                } else {
                    cfg.bg = col;
                }
                fillSwatches(row, colors, forAccent);
            });
            row.addView(v, margin(lp(dp(34), dp(34)), 0, 0, 8, 0));
        }
    }

    private void markSize() {
        for (int i = 0; i < 3; i++) {
            mark(sizeBtns[i], cfg.size == i);
        }
    }

    private void buildBellsCard(LinearLayout content) {
        LinearLayout bells = card(content, "Время звонков");
        bells.addView(text("Формат 08:30. Пустая пара полей значит, что такого звонка нет.",
                12, TXT2, false), margin(lp(WRAP, WRAP), 0, 4, 0, 0));
        String[] titles = {
                "Набор 1: обычные (по умолчанию Вт, Ср, Пт)",
                "Набор 2: сокращённые (по умолчанию Пн, Чт)"
        };
        for (int s = 0; s < 2; s++) {
            bells.addView(text(titles[s], 14, TXT, true), margin(lp(WRAP, WRAP), 0, 12, 0, 4));
            for (int i = 0; i < Config.BELLS; i++) {
                LinearLayout r = hbox();
                r.addView(text((i + 1) + " урок", 14, TXT2, false), lp(dp(64), WRAP));
                EditText a = timeField(cfg.bells[s][i][0]);
                EditText b = timeField(cfg.bells[s][i][1]);
                bellEdits[s][i][0] = a;
                bellEdits[s][i][1] = b;
                r.addView(a, lp(0, WRAP, 1f));
                r.addView(text("–", 16, TXT2, false), margin(lp(WRAP, WRAP), 8, 0, 8, 0));
                r.addView(b, lp(0, WRAP, 1f));
                bells.addView(r, margin(lp(MATCH, WRAP), 0, 4, 0, 0));
            }
        }
    }

    private void buildLessonsCard(LinearLayout content) {
        LinearLayout lc = card(content, "Расписание уроков");

        LinearLayout tabs = hbox();
        for (int d = 0; d < Config.DAYS; d++) {
            final int di = d;
            TextView t = chip(Config.DAY_SHORT[d]);
            tabBtns[d] = t;
            t.setOnClickListener(v1 -> {
                commitDay();
                showDay(di);
            });
            tabs.addView(t, margin(lp(0, WRAP, 1f), 0, 0, d < Config.DAYS - 1 ? 6 : 0, 0));
        }
        lc.addView(tabs, margin(lp(MATCH, WRAP), 0, 10, 0, 0));

        lc.addView(text("Звонки в этот день", 13, TXT2, false), margin(lp(WRAP, WRAP), 0, 12, 0, 6));
        LinearLayout setRow = hbox();
        String[] setNames = {"Набор 1: обычные", "Набор 2: сокращённые"};
        for (int s = 0; s < 2; s++) {
            final int si = s;
            TextView t = chip(setNames[s]);
            setBtns[s] = t;
            t.setOnClickListener(v1 -> {
                cfg.days[curDay].set = si;
                refreshSet();
            });
            setRow.addView(t, margin(lp(0, WRAP, 1f), 0, 0, s == 0 ? 6 : 0, 0));
        }
        lc.addView(setRow);

        lessonsBox = vbox();
        lc.addView(lessonsBox, margin(lp(MATCH, WRAP), 0, 12, 0, 0));

        TextView add = chip("+ Добавить урок");
        add.setOnClickListener(v1 -> addLessonRow(new Config.Lesson(nextNumber(), "", "", "")));
        lc.addView(add, margin(lp(MATCH, WRAP), 0, 4, 0, 0));
    }

    private int nextNumber() {
        int max = 0;
        for (LessonRow r : rows) {
            max = Math.max(max, toInt(r.num.getText().toString(), 0));
        }
        return Math.min(max + 1, Config.BELLS);
    }

    private void showDay(int d) {
        curDay = d;
        rows.clear();
        lessonsBox.removeAllViews();
        for (Config.Lesson l : cfg.days[d].lessons) {
            addLessonRow(l);
        }
        for (int i = 0; i < Config.DAYS; i++) {
            mark(tabBtns[i], i == curDay);
        }
        refreshSet();
    }

    private void refreshSet() {
        for (int s = 0; s < 2; s++) {
            mark(setBtns[s], cfg.days[curDay].set == s);
        }
    }

    private void addLessonRow(Config.Lesson l) {
        final LessonRow r = new LessonRow();
        LinearLayout box = vbox();
        box.setBackground(round(0xFF232327, 12));
        box.setPadding(dp(8), dp(8), dp(8), dp(8));

        LinearLayout top = hbox();
        r.num = field(l.number > 0 ? String.valueOf(l.number) : "", "№");
        r.num.setInputType(InputType.TYPE_CLASS_NUMBER);
        r.num.setGravity(Gravity.CENTER);
        r.name = field(l.name, "Предмет");
        TextView del = chip("✕");
        del.setOnClickListener(v1 -> {
            rows.remove(r);
            lessonsBox.removeView(r.view);
        });
        top.addView(r.num, lp(dp(48), WRAP));
        top.addView(r.name, margin(lp(0, WRAP, 1f), 6, 0, 6, 0));
        top.addView(del, lp(WRAP, WRAP));

        LinearLayout bot = hbox();
        r.abbr = field(l.abbr, "Кратко для виджета");
        r.room = field(l.room, "Каб.");
        bot.addView(r.abbr, lp(0, WRAP, 1f));
        bot.addView(r.room, margin(lp(dp(100), WRAP), 6, 0, 0, 0));

        box.addView(top);
        box.addView(bot, margin(lp(MATCH, WRAP), 0, 6, 0, 0));
        r.view = box;
        rows.add(r);
        lessonsBox.addView(box, margin(lp(MATCH, WRAP), 0, 0, 0, 8));
    }

    /** Перенести то, что набрано в строках уроков, в модель выбранного дня. */
    private void commitDay() {
        Config.Day d = cfg.days[curDay];
        d.lessons.clear();
        for (LessonRow r : rows) {
            String name = r.name.getText().toString().trim();
            if (name.isEmpty()) {
                continue;
            }
            d.lessons.add(new Config.Lesson(
                    toInt(r.num.getText().toString(), 0),
                    name,
                    r.abbr.getText().toString().trim(),
                    r.room.getText().toString().trim()));
        }
    }

    private void save() {
        commitDay();

        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < Config.BELLS; i++) {
                String a = bellEdits[s][i][0].getText().toString().trim();
                String b = bellEdits[s][i][1].getText().toString().trim();
                if (a.isEmpty() && b.isEmpty()) {
                    cfg.bells[s][i][0] = "";
                    cfg.bells[s][i][1] = "";
                    continue;
                }
                int x = Config.parseMinutes(a);
                int y = Config.parseMinutes(b);
                if (x < 0 || y <= x) {
                    toast("Проверьте время звонка: набор " + (s + 1) + ", " + (i + 1) + " урок");
                    return;
                }
                cfg.bells[s][i][0] = Config.fmt(x);
                cfg.bells[s][i][1] = Config.fmt(y);
            }
        }

        for (int d = 0; d < Config.DAYS; d++) {
            for (Config.Lesson l : cfg.days[d].lessons) {
                if (l.number < 1 || l.number > Config.BELLS) {
                    toast(Config.DAY_SHORT[d] + ": номер урока «" + l.name + "» должен быть от 1 до 8");
                    return;
                }
            }
        }

        Store.save(this, cfg);
        ScheduleWidget.updateAll(this);
        toast("Сохранено");
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle("Сбросить настройки?")
                .setMessage("Вернутся стандартные расписание, звонки и оформление.")
                .setPositiveButton("Сбросить", (dlg, which) -> {
                    Store.reset(this);
                    ScheduleWidget.updateAll(this);
                    recreate();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
