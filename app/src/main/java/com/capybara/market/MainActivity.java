
package com.capybara.market;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int PICK_IMAGE = 1001;

    private final int BG = Color.rgb(16, 18, 22);
    private final int PANEL = Color.rgb(28, 31, 38);
    private final int ORANGE = Color.rgb(255, 183, 77);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.LTGRAY;

    private LinearLayout root;
    private LinearLayout content;
    private ImageView preview;
    private TextView status;

    private SharedPreferences prefs;
    private JSONArray filters;
    private JSONArray history;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("capybara_market", MODE_PRIVATE);
        loadData();
        showHome();
    }

    private void loadData() {
        try {
            filters = new JSONArray(prefs.getString("filters", "[]"));
            history = new JSONArray(prefs.getString("history", "[]"));
        } catch (Exception e) {
            filters = new JSONArray();
            history = new JSONArray();
        }
    }

    private void saveData() {
        prefs.edit()
            .putString("filters", filters.toString())
            .putString("history", history.toString())
            .apply();
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(4, 8, 4, 8);
        return t;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        return b;
    }

    private void setup(String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 28, 22, 20);
        root.setBackgroundColor(BG);

        TextView title = text("CAPYBARA MARKET", 25, ORANGE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = text(subtitle, 14, GRAY);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);

        addNav(nav, "Главная", this::showHome);
        addNav(nav, "Фильтры", this::showFilters);
        addNav(nav, "История", this::showHistory);

        scroll.addView(nav);
        root.addView(scroll);

        ScrollView body = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 14, 0, 14);
        body.addView(content);

        root.addView(body, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private void addNav(LinearLayout nav, String label, Runnable action) {
        Button b = button(label);
        nav.addView(b);
        b.setOnClickListener(v -> action.run());
    }

    private void addPanel(String title, String description) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(14, 12, 14, 12);
        panel.setBackgroundColor(PANEL);

        TextView heading = text(title, 18, ORANGE);
        panel.addView(heading);

        if (description != null) {
            panel.addView(text(description, 14, GRAY));
        }

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = 12;
        content.addView(panel, p);
    }

    private void showHome() {
        setup("Мониторинг и анализ рынка");

        addPanel("Добро пожаловать!",
            "Capybara Market помогает вести список интересующих предметов и анализировать предложения.");

        Button add = button("＋ Создать фильтр");
        content.addView(add);
        add.setOnClickListener(v -> showAddFilter());

        Button filtersButton = button("Мои фильтры");
        content.addView(filtersButton);
        filtersButton.setOnClickListener(v -> showFilters());

        Button imageButton = button("Выбрать скриншот");
        content.addView(imageButton);
        imageButton.setOnClickListener(v -> chooseImage());

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);

        content.addView(preview, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 400));

        status = text(
            "Реальный рынок пока не подключён. Автоматический поиск лотов не выполняется.",
            14, GRAY);
        content.addView(status);

        TextView count = text(
            "Сохранено фильтров: " + filters.length(),
            16, ORANGE);
        content.addView(count);
    }

    private void chooseImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_IMAGE);
    }

    private void showAddFilter() {
        setup("Создание нового фильтра");

        EditText name = new EditText(this);
        name.setHint("Название предмета или скина");
        name.setTextColor(WHITE);
        name.setHintTextColor(GRAY);
        content.addView(name);

        EditText min = new EditText(this);
        min.setHint("Минимальная цена в голде");
        min.setInputType(2);
        min.setTextColor(WHITE);
        min.setHintTextColor(GRAY);
        content.addView(min);

        EditText max = new EditText(this);
        max.setHint("Максимальная цена в голде");
        max.setInputType(2);
        max.setTextColor(WHITE);
        max.setHintTextColor(GRAY);
        content.addView(max);

        EditText stickers = new EditText(this);
        stickers.setHint("Наклейки через запятую (необязательно)");
        stickers.setTextColor(WHITE);
        stickers.setHintTextColor(GRAY);
        content.addView(stickers);

        Button save = button("Сохранить фильтр");
        content.addView(save);

        save.setOnClickListener(v -> {
            String itemName = name.getText().toString().trim();
            String minText = min.getText().toString().trim();
            String maxText = max.getText().toString().trim();

            if (itemName.isEmpty()) {
                name.setError("Введи название предмета");
                return;
            }

            int minPrice = 0;
            int maxPrice = 0;

            try {
                minPrice = minText.isEmpty() ? 0 : Integer.parseInt(minText);
                maxPrice = maxText.isEmpty() ? 0 : Integer.parseInt(maxText);
            } catch (Exception e) {
                Toast.makeText(this, "Проверь цену", Toast.LENGTH_SHORT).show();
                return;
            }

            if (minPrice < 0 || maxPrice < 0 ||
                (maxPrice > 0 && minPrice > maxPrice)) {
                Toast.makeText(this, "Проверь диапазон цен", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                JSONObject filter = new JSONObject();
                filter.put("name", itemName);
                filter.put("min", minPrice);
                filter.put("max", maxPrice);
                filter.put("stickers", stickers.getText().toString().trim());
                filter.put("created", System.currentTimeMillis());

                filters.put(filter);
                saveData();

                Toast.makeText(this, "Фильтр сохранён!", Toast.LENGTH_SHORT).show();
                showFilters();

            } catch (Exception e) {
                Toast.makeText(this, "Ошибка сохранения", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showFilters() {
        setup("Мои сохранённые фильтры");

        Button add = button("＋ Добавить фильтр");
        content.addView(add);
        add.setOnClickListener(v -> showAddFilter());

        if (filters.length() == 0) {
            addPanel("Пока пусто",
                "Создай первый фильтр, чтобы добавить предмет в список наблюдения.");
            return;
        }

        for (int i = 0; i < filters.length(); i++) {
            final int index = i;
            JSONObject f = filters.optJSONObject(i);
            if (f == null) continue;

            String name = f.optString("name", "Без названия");
            String price = "Цена: " + f.optInt("min") + " — " +
                (f.optInt("max") == 0 ? "без лимита" : f.optInt("max")) + " голды";

            addPanel(name, price + "\nНаклейки: " +
                (f.optString("stickers").isEmpty()
                    ? "не указаны" : f.optString("stickers")));

            Button delete = button("Удалить фильтр");
            content.addView(delete);

            delete.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setTitle("Удалить фильтр?")
                    .setMessage(name)
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Удалить", (d, w) -> {
                        JSONArray updated = new JSONArray();
                        for (int j = 0; j < filters.length(); j++) {
                            if (j != index) updated.put(filters.opt(j));
                        }
                        filters = updated;
                        saveData();
                        showFilters();
                    })
                    .show();
            });
        }
    }

    private void showHistory() {
        setup("История");

        if (history.length() == 0) {
            addPanel("История пока пуста",
                "Здесь будут отображаться записи о найденных предложениях.");
            return;
        }

        for (int i = history.length() - 1; i >= 0; i--) {
            JSONObject entry = history.optJSONObject(i);
            if (entry == null) continue;

            addPanel(
                entry.optString("name"),
                entry.optString("date") + "\n" +
                entry.optString("description"));
        }
    }

    private void addHistory(String name, String description) {
        try {
            JSONObject entry = new JSONObject();
            entry.put("name", name);
            entry.put("description", description);
            entry.put("date", new SimpleDateFormat(
                "dd.MM.yyyy HH:mm", Locale.getDefault())
                .format(new Date()));

            history.put(entry);
            saveData();
        } catch (Exception ignored) {}
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE &&
            resultCode == Activity.RESULT_OK && data != null) {

            Uri uri = data.getData();

            if (uri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {}

                showHome();
                preview.setImageURI(uri);
                status.setText("Изображение загружено. Предпросмотр доступен.");
            }
        }
    }
}
