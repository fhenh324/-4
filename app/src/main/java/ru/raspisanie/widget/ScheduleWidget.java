package ru.raspisanie.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ScheduleWidget extends AppWidgetProvider {

    static final String ACTION_TICK = "ru.raspisanie.widget.TICK";

    private static final int[] LINES = {
            R.id.l0, R.id.l1, R.id.l2, R.id.l3, R.id.l4, R.id.l5, R.id.l6, R.id.l7
    };
    private static final int[] BIG_SP = {22, 26, 30};
    private static final int[] LIST_SP = {10, 11, 12};

    private static final class Item {
        int n;
        String abbr;
        String room;
        int start;   // минуты от полуночи
        int end;
    }

    /** Перерисовать все виджеты (после сохранения настроек). */
    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidget.class));
        render(context, manager, ids);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        render(context, manager, ids);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(tickIntent(context));
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent.getAction();
        if (ACTION_TICK.equals(a)
                || Intent.ACTION_DATE_CHANGED.equals(a)
                || Intent.ACTION_TIME_CHANGED.equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
            updateAll(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    private static void render(Context context, AppWidgetManager manager, int[] ids) {
        if (ids == null || ids.length == 0) {
            return;
        }
        long[] wake = new long[1];
        RemoteViews views = build(context, wake);
        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
        scheduleNext(context, wake[0]);
    }

    private static PendingIntent tickIntent(Context context) {
        Intent in = new Intent(context, ScheduleWidget.class);
        in.setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(
                context, 1, in,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Следующее обновление: к ближайшему звонку. */
    private static void scheduleNext(Context context, long atMillis) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, tickIntent(context));
    }

    /** Уроки выбранного дня (0 = Пн ... 6 = Вс) с временем начала и конца. */
    private static List<Item> items(Config c, int wd) {
        List<Item> out = new ArrayList<>();
        if (wd < 0 || wd >= Config.DAYS) {
            return out;
        }
        Config.Day d = c.days[wd];
        List<Config.Lesson> ls = new ArrayList<>(d.lessons);
        Collections.sort(ls, new Comparator<Config.Lesson>() {
            @Override
            public int compare(Config.Lesson a, Config.Lesson b) {
                return a.number - b.number;
            }
        });
        for (Config.Lesson l : ls) {
            if (l.number < 1 || l.number > Config.BELLS) {
                continue;
            }
            String[] t = c.bells[d.set == 1 ? 1 : 0][l.number - 1];
            int s = Config.parseMinutes(t[0]);
            int e = Config.parseMinutes(t[1]);
            if (s < 0 || e <= s) {
                continue;
            }
            Item it = new Item();
            it.n = l.number;
            it.abbr = l.shortName();
            it.room = l.room.trim();
            it.start = s;
            it.end = e;
            out.add(it);
            if (out.size() >= LINES.length) {
                break;
            }
        }
        return out;
    }

    private static String describe(Item it) {
        return it.room.isEmpty() ? it.abbr : it.abbr + " (" + it.room + ")";
    }

    private static String roomFull(String room) {
        if (room.isEmpty()) {
            return "";
        }
        return Character.isDigit(room.charAt(0)) ? "каб. " + room : room;
    }

    private static RemoteViews build(Context ctx, long[] wake) {
        Config c = Store.load(ctx);
        Calendar cal = Calendar.getInstance();
        int wd = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;   // 0 = Пн ... 6 = Вс
        long nowMs = (((cal.get(Calendar.HOUR_OF_DAY) * 60L) + cal.get(Calendar.MINUTE)) * 60L
                + cal.get(Calendar.SECOND)) * 1000L + cal.get(Calendar.MILLISECOND);

        List<Item> today = items(c, wd);
        int n = today.size();

        // 0 до начала, 1 идёт урок, 2 перемена, 3 уроки закончились, 4 выходной
        int kind = 4;
        int idx = -1;
        long target = 0;
        if (n > 0) {
            kind = 3;
            for (int i = 0; i < n; i++) {
                long s = today.get(i).start * 60000L;
                long e = today.get(i).end * 60000L;
                if (nowMs < s) {
                    kind = (i == 0) ? 0 : 2;
                    idx = i;
                    target = s - nowMs;
                    break;
                }
                if (nowMs < e) {
                    kind = 1;
                    idx = i;
                    target = e - nowMs;
                    break;
                }
            }
        }

        long now = System.currentTimeMillis();
        if (kind <= 2) {
            wake[0] = now + target + 500L;
        } else {
            wake[0] = now + (86400000L - nowMs) + 60000L;   // сразу после полуночи
        }

        List<Item> listItems = today;
        String room = "";
        String label;
        String big;
        String endLine = "";
        String nextWord = "Далее:";
        String nextValue;

        if (kind <= 2) {
            Item cur = today.get(idx);
            room = roomFull(cur.room);
            big = cur.abbr;
            label = (kind == 1 ? "УРОК " : "ДО УРОКА ") + cur.n;
            if (kind == 1) {
                endLine = c.showEnd ? "Конец в " + Config.fmt(cur.end) : "";
            } else {
                endLine = "Начало в " + Config.fmt(cur.start);
            }
            nextValue = (idx + 1 < n) ? describe(today.get(idx + 1)) : "конец уроков";
        } else {
            label = (kind == 3) ? "УРОКИ ЗАКОНЧИЛИСЬ" : "ВЫХОДНОЙ";
            big = (kind == 3) ? "Свободен" : "Отдыхаем";
            listItems = new ArrayList<>();
            nextValue = "расписание пустое";
            for (int off = 1; off <= 7; off++) {
                int w = (wd + off) % 7;
                List<Item> it = items(c, w);
                if (!it.isEmpty()) {
                    listItems = it;
                    nextWord = (off == 1) ? "Завтра:" : Config.DAY_SHORT[w] + ":";
                    nextValue = Config.fmt(it.get(0).start) + " " + describe(it.get(0));
                    break;
                }
            }
        }

        int tp = c.textPrimary();
        int ts = c.textSecondary();
        int sz = Math.max(0, Math.min(2, c.size));

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_schedule);
        v.setInt(R.id.bgImg, "setColorFilter", c.bg);
        v.setInt(R.id.ring, "setColorFilter", c.accent);
        v.setInt(R.id.icon, "setColorFilter", c.accent);

        v.setTextViewText(R.id.room, room);
        v.setTextColor(R.id.room, ts);
        v.setTextViewText(R.id.label, label);
        v.setTextColor(R.id.label, c.accent);
        v.setTextViewText(R.id.big, big);
        v.setTextColor(R.id.big, tp);
        v.setTextViewTextSize(R.id.big, TypedValue.COMPLEX_UNIT_SP, BIG_SP[sz]);
        v.setTextColor(R.id.timer, tp);

        if (endLine.isEmpty()) {
            v.setViewVisibility(R.id.endText, View.GONE);
        } else {
            v.setViewVisibility(R.id.endText, View.VISIBLE);
            v.setTextViewText(R.id.endText, endLine);
            v.setTextColor(R.id.endText, ts);
        }

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(nextWord);
        sb.setSpan(new ForegroundColorSpan(ts), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(" ");
        int st = sb.length();
        sb.append(nextValue);
        sb.setSpan(new ForegroundColorSpan(tp), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        v.setTextViewText(R.id.nextText, sb);

        if (kind <= 2) {
            v.setViewVisibility(R.id.ringBox, View.VISIBLE);
            v.setChronometer(R.id.timer, SystemClock.elapsedRealtime() + target, null, true);
            v.setChronometerCountDown(R.id.timer, true);
        } else {
            v.setViewVisibility(R.id.ringBox, View.GONE);
        }

        int hi = (kind <= 2) ? idx : -1;
        for (int i = 0; i < LINES.length; i++) {
            if (i >= listItems.size()) {
                v.setViewVisibility(LINES[i], View.GONE);
                continue;
            }
            Item it = listItems.get(i);
            String text = it.n + ". " + describe(it);
            CharSequence shown = text;
            int color;
            if (i == hi) {
                SpannableStringBuilder b = new SpannableStringBuilder(text);
                b.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                shown = b;
                color = c.accent;
            } else if (kind <= 2 && i < idx) {
                color = c.listPast();
            } else {
                color = c.listNormal();
            }
            v.setViewVisibility(LINES[i], View.VISIBLE);
            v.setTextViewText(LINES[i], shown);
            v.setTextColor(LINES[i], color);
            v.setTextViewTextSize(LINES[i], TypedValue.COMPLEX_UNIT_SP, LIST_SP[sz]);
        }

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.root, pi);
        return v;
    }
}
