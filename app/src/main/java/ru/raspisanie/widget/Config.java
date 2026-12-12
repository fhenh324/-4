package ru.raspisanie.widget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Все настройки: оформление, время звонков и уроки по дням. Хранятся как JSON. */
final class Config {

    static final int DAYS = 6;      // Пн..Сб
    static final int BELLS = 8;     // до 8 уроков в день
    static final String[] DAY_SHORT = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
    static final String[] DAY_FULL = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};

    static final class Lesson {
        int number;
        String name;
        String abbr;
        String room;

        Lesson(int number, String name, String abbr, String room) {
            this.number = number;
            this.name = name == null ? "" : name;
            this.abbr = abbr == null ? "" : abbr;
            this.room = room == null ? "" : room;
        }

        /** Короткое название для виджета: своё или обрезанное полное. */
        String shortName() {
            String a = abbr.trim();
            if (!a.isEmpty()) {
                return a;
            }
            String n = name.trim();
            return n.length() <= 9 ? n : n.substring(0, 8) + ".";
        }
    }

    static final class Day {
        int set;    // 0 = первый набор звонков, 1 = второй
        final List<Lesson> lessons = new ArrayList<>();
    }

    int accent = 0xFF2F6BFF;
    int bg = 0xFF0B0B0D;
    int size = 1;           // 0 мелкий, 1 средний, 2 крупный
    boolean showEnd = true;
    final String[][][] bells = new String[2][BELLS][2];
    final Day[] days = new Day[DAYS];

    boolean isLightBg() {
        double lum = (0.299 * ((bg >> 16) & 255) + 0.587 * ((bg >> 8) & 255) + 0.114 * (bg & 255)) / 255.0;
        return lum > 0.6;
    }

    int textPrimary() {
        return isLightBg() ? 0xFF1D1B2F : 0xFFFFFFFF;
    }

    int textSecondary() {
        return isLightBg() ? 0xFF6A6A72 : 0xFF8E8E93;
    }

    int listNormal() {
        return isLightBg() ? 0xFF3A3A42 : 0xFFB4B4BA;
    }

    int listPast() {
        return isLightBg() ? 0xFFA8A8B0 : 0xFF5A5A60;
    }

    /** Минуты от полуночи из строки "8:30", "08.30" и т. п.; -1 если не получилось. */
    static int parseMinutes(String s) {
        if (s == null) {
            return -1;
        }
        String t = s.trim().replace('.', ':').replace(',', ':');
        int i = t.indexOf(':');
        if (i <= 0 || i >= t.length() - 1) {
            return -1;
        }
        try {
            int h = Integer.parseInt(t.substring(0, i).trim());
            int m = Integer.parseInt(t.substring(i + 1).trim());
            if (h < 0 || h > 23 || m < 0 || m > 59) {
                return -1;
            }
            return h * 60 + m;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static String fmt(int minutes) {
        return String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }

    private static void add(Day d, int n, String name, String abbr, String room) {
        d.lessons.add(new Lesson(n, name, abbr, room));
    }

    /** Стандартное расписание (из фото) и звонки. */
    static Config defaults() {
        Config c = new Config();

        String[][] regular = {
                {"08:30", "09:10"}, {"09:20", "10:00"}, {"10:20", "11:00"}, {"11:10", "11:50"},
                {"12:10", "12:50"}, {"13:00", "13:40"}, {"13:50", "14:30"}, {"14:40", "15:20"}
        };
        String[][] shortTimes = {
                {"08:30", "09:00"}, {"09:10", "09:50"}, {"10:00", "10:40"}, {"10:55", "11:35"},
                {"11:45", "12:25"}, {"12:40", "13:20"}, {"13:30", "14:10"}, {"14:15", "14:55"}
        };
        for (int i = 0; i < BELLS; i++) {
            c.bells[0][i] = new String[]{regular[i][0], regular[i][1]};
            c.bells[1][i] = new String[]{shortTimes[i][0], shortTimes[i][1]};
        }

        for (int i = 0; i < DAYS; i++) {
            c.days[i] = new Day();
        }
        c.days[0].set = 1;   // понедельник: сокращённые звонки
        c.days[3].set = 1;   // четверг: сокращённые звонки

        Day d = c.days[0];
        add(d, 2, "Русский язык", "Рус.яз", "217");
        add(d, 3, "История", "Истор.", "218");
        add(d, 4, "Биология", "Биол.", "117");
        add(d, 5, "Вероятность и статистика", "Статист.", "116");
        add(d, 6, "Геометрия", "Геом.", "116");
        add(d, 7, "Разговоры о важном", "Разговоры", "204");
        add(d, 8, "ВН лит-ра", "ВН лит.", "217");

        d = c.days[1];
        add(d, 1, "Алгебра", "Алгебра", "116");
        add(d, 2, "Физкультура", "Физ-ра", "спортзал");
        add(d, 3, "Труд", "Труд", "119");
        add(d, 4, "Геометрия", "Геом.", "116");
        add(d, 5, "Информатика", "Информ.", "309/310");
        add(d, 6, "Английский язык", "Англ.", "215/210");
        add(d, 7, "Химия", "Химия", "313");

        d = c.days[2];
        add(d, 1, "ОБЗР", "ОБЗР", "125");
        add(d, 2, "Английский язык", "Англ.", "215/210");
        add(d, 3, "Физика", "Физика", "318");
        add(d, 4, "История", "Истор.", "218");
        add(d, 5, "Алгебра", "Алгебра", "116");
        add(d, 6, "Музыка", "Музыка", "229");
        add(d, 7, "Севастополеведение", "Севаст.", "218");

        d = c.days[3];
        add(d, 1, "Россия — мои горизонты", "Горизонты", "204");
        add(d, 2, "Химия", "Химия", "313");
        add(d, 3, "Русский язык", "Рус.яз", "217");
        add(d, 4, "Физика", "Физика", "318");
        add(d, 5, "Биология", "Биол.", "117");
        add(d, 6, "Литература", "Лит-ра", "217");
        add(d, 7, "География", "Геогр.", "209");

        d = c.days[4];
        add(d, 1, "Литература", "Лит-ра", "217");
        add(d, 2, "Русский язык", "Рус.яз", "217");
        add(d, 3, "Алгебра", "Алгебра", "116");
        add(d, 4, "История", "Истор.", "218");
        add(d, 5, "Английский язык", "Англ.", "215/210");
        add(d, 6, "География", "Геогр.", "209");
        add(d, 7, "Физкультура", "Физ-ра", "спортзал");

        return c;
    }

    String toJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("accent", accent);
            o.put("bg", bg);
            o.put("size", size);
            o.put("showEnd", showEnd);

            JSONArray b = new JSONArray();
            for (int s = 0; s < 2; s++) {
                JSONArray one = new JSONArray();
                for (int i = 0; i < BELLS; i++) {
                    JSONArray t = new JSONArray();
                    t.put(bells[s][i][0]);
                    t.put(bells[s][i][1]);
                    one.put(t);
                }
                b.put(one);
            }
            o.put("bells", b);

            JSONArray ds = new JSONArray();
            for (int i = 0; i < DAYS; i++) {
                Day d = days[i];
                JSONObject dj = new JSONObject();
                dj.put("set", d.set);
                JSONArray ls = new JSONArray();
                for (Lesson l : d.lessons) {
                    JSONObject lj = new JSONObject();
                    lj.put("n", l.number);
                    lj.put("name", l.name);
                    lj.put("abbr", l.abbr);
                    lj.put("room", l.room);
                    ls.put(lj);
                }
                dj.put("lessons", ls);
                ds.put(dj);
            }
            o.put("days", ds);
            return o.toString();
        } catch (Exception e) {
            return "";
        }
    }

    static Config fromJson(String s) {
        Config c = defaults();
        try {
            JSONObject o = new JSONObject(s);
            c.accent = o.optInt("accent", c.accent);
            c.bg = o.optInt("bg", c.bg);
            c.size = o.optInt("size", c.size);
            c.showEnd = o.optBoolean("showEnd", c.showEnd);

            JSONArray b = o.optJSONArray("bells");
            if (b != null) {
                for (int si = 0; si < 2 && si < b.length(); si++) {
                    JSONArray one = b.optJSONArray(si);
                    if (one == null) {
                        continue;
                    }
                    for (int i = 0; i < BELLS && i < one.length(); i++) {
                        JSONArray t = one.optJSONArray(i);
                        if (t == null || t.length() < 2) {
                            continue;
                        }
                        c.bells[si][i][0] = t.optString(0, "");
                        c.bells[si][i][1] = t.optString(1, "");
                    }
                }
            }

            JSONArray ds = o.optJSONArray("days");
            if (ds != null) {
                for (int i = 0; i < DAYS && i < ds.length(); i++) {
                    JSONObject dj = ds.optJSONObject(i);
                    if (dj == null) {
                        continue;
                    }
                    Day d = new Day();
                    d.set = dj.optInt("set", 0) == 1 ? 1 : 0;
                    JSONArray ls = dj.optJSONArray("lessons");
                    if (ls != null) {
                        for (int k = 0; k < ls.length(); k++) {
                            JSONObject lj = ls.optJSONObject(k);
                            if (lj == null) {
                                continue;
                            }
                            d.lessons.add(new Lesson(
                                    lj.optInt("n", 0),
                                    lj.optString("name", ""),
                                    lj.optString("abbr", ""),
                                    lj.optString("room", "")));
                        }
                    }
                    c.days[i] = d;
                }
            }
        } catch (Exception e) {
            return defaults();
        }
        c.size = Math.max(0, Math.min(2, c.size));
        return c;
    }
}
