
package com.capybara.market;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Color;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int PICK_IMAGE = 1001;

    private final int BG = Color.rgb(16,18,22);
    private final int PANEL = Color.rgb(28,31,38);
    private final int ORANGE = Color.rgb(255,183,77);

    private LinearLayout root, content;
    private ImageView preview;
    private TextView status, result;
    private SharedPreferences prefs;
    private JSONArray filters, history;
    private TextRecognizer recognizer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("capybara_market", MODE_PRIVATE);
        loadData();

        recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        );

        showHome();
    }

    private void loadData() {
        try {
            filters = new JSONArray(prefs.getString("filters","[]"));
            history = new JSONArray(prefs.getString("history","[]"));
        } catch(Exception e) {
            filters = new JSONArray();
            history = new JSONArray();
        }
    }

    private void saveData() {
        prefs.edit()
            .putString("filters",filters.toString())
            .putString("history",history.toString())
            .apply();
    }

    private TextView text(String value,int size,int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(5,8,5,8);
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
        root.setPadding(20,25,20,15);
        root.setBackgroundColor(BG);

        TextView title = text("CAPYBARA MARKET",25,ORANGE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = text(subtitle,14,Color.LTGRAY);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);

        addNav(nav,"Главная",this::showHome);
        addNav(nav,"Фильтры",this::showFilters);
        addNav(nav,"История",this::showHistory);

        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.addView(nav);
        root.addView(horizontal);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);

        root.addView(scroll,new LinearLayout.LayoutParams(
            -1,0,1f));

        setContentView(root);
    }

    private void addNav(LinearLayout nav,String name,Runnable action) {
        Button b = button(name);
        nav.addView(b);
        b.setOnClickListener(v -> action.run());
    }

    private void panel(String title,String description) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(14,12,14,12);
        box.setBackgroundColor(PANEL);

        box.addView(text(title,18,ORANGE));
        box.addView(text(description,14,Color.LTGRAY));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            -1,-2);
        p.bottomMargin = 12;
        content.addView(box,p);
    }

    private void showHome() {
        setup("Сканер и анализ рынка");

        panel("Добро пожаловать",
            "Загрузи скриншот рынка Standoff 2 для распознавания текста.");

        Button choose = button("Выбрать скриншот");
        content.addView(choose);
        choose.setOnClickListener(v -> chooseImage());

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);

        content.addView(preview,new LinearLayout.LayoutParams(-1,400));

        Button filtersButton = button("Мои фильтры");
        content.addView(filtersButton);
        filtersButton.setOnClickListener(v -> showFilters());

        Button historyButton = button("История");
        content.addView(historyButton);
        historyButton.setOnClickListener(v -> showHistory());

        status = text("Реальный рынок не подключён.",14,Color.LTGRAY);
        content.addView(status);

        result = text("",14,Color.WHITE);
        content.addView(result);
    }

    private void chooseImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent,PICK_IMAGE);
    }

    private void analyzeImage(Uri uri) {
        try {
            InputImage image = InputImage.fromFilePath(this,uri);

            status.setText("Распознавание текста...");

            recognizer.process(image)
                .addOnSuccessListener(this, this::showRecognition)
                .addOnFailureListener(this, e ->
                    status.setText("Ошибка распознавания: " + e.getMessage()));

        } catch(Exception e) {
            status.setText("Не удалось открыть изображение.");
        }
    }

    private void showRecognition(Text visionText) {
        String recognized = visionText.getText();

        if(recognized.trim().isEmpty()) {
            status.setText("Текст на изображении не найден.");
            return;
        }

        status.setText("Распознавание завершено!");

        result.setText("РЕЗУЛЬТАТ АНАЛИЗА:\n\n" + recognized);

        addHistory(
            "Анализ изображения",
            recognized
        );

        StringBuilder matches = new StringBuilder();

        for(int i=0;i<filters.length();i++) {
            JSONObject f = filters.optJSONObject(i);
            if(f == null) continue;

            String name = f.optString("name","");
            if(!name.isEmpty() &&
                recognized.toLowerCase(Locale.ROOT)
                    .contains(name.toLowerCase(Locale.ROOT))) {

                matches.append("\n✓ Совпадение: ")
                    .append(name);
            }
        }

        if(matches.length()>0) {
            result.append("\n\nСОВПАДЕНИЯ:\n" + matches);
        } else {
            result.append("\n\nСовпадений по названиям не найдено.");
        }
    }

    private void showFilters() {
        setup("Мои фильтры");

        Button add = button("Добавить фильтр");
        content.addView(add);
        add.setOnClickListener(v -> showAddFilter());

        for(int i=0;i<filters.length();i++) {
            JSONObject f = filters.optJSONObject(i);
            if(f == null) continue;

            panel(
                f.optString("name"),
                "Цена: " + f.optInt("min") + " — " +
                (f.optInt("max")==0 ? "без лимита" : f.optInt("max")) +
                " голды\nНаклейки: " + f.optString("stickers")
            );
        }
    }

    private void showAddFilter() {
        setup("Новый фильтр");

        EditText name = new EditText(this);
        name.setHint("Название предмета");
        content.addView(name);

        EditText min = new EditText(this);
        min.setHint("Минимальная цена");
        min.setInputType(2);
        content.addView(min);

        EditText max = new EditText(this);
        max.setHint("Максимальная цена");
        max.setInputType(2);
        content.addView(max);

        EditText stickers = new EditText(this);
        stickers.setHint("Наклейки через запятую");
        content.addView(stickers);

        Button save = button("Сохранить");
        content.addView(save);

        save.setOnClickListener(v -> {
            String n = name.getText().toString().trim();

            if(n.isEmpty()) {
                name.setError("Введи название");
                return;
            }

            try {
                int minimum = min.getText().toString().isEmpty()
                    ? 0 : Integer.parseInt(min.getText().toString());

                int maximum = max.getText().toString().isEmpty()
                    ? 0 : Integer.parseInt(max.getText().toString());

                if(minimum < 0 || maximum < 0 ||
                    (maximum > 0 && minimum > maximum)) {
                    Toast.makeText(this,"Проверь цены",Toast.LENGTH_SHORT).show();
                    return;
                }

                JSONObject f = new JSONObject();
                f.put("name",n);
                f.put("min",minimum);
                f.put("max",maximum);
                f.put("stickers",stickers.getText().toString());

                filters.put(f);
                saveData();
                showFilters();

            } catch(Exception e) {
                Toast.makeText(this,"Ошибка сохранения",Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showHistory() {
        setup("История анализов");

        for(int i=history.length()-1;i>=0;i--) {
            JSONObject h = history.optJSONObject(i);
            if(h == null) continue;

            panel(
                h.optString("name"),
                h.optString("date") + "\n" +
                h.optString("description")
            );
        }

        if(history.length()==0) {
            panel("История пуста","Пока нет результатов анализа.");
        }
    }

    private void addHistory(String name,String description) {
        try {
            JSONObject h = new JSONObject();
            h.put("name",name);
            h.put("description",description);
            h.put("date",new SimpleDateFormat(
                "dd.MM.yyyy HH:mm",Locale.getDefault())
                .format(new Date()));

            history.put(h);
            saveData();
        } catch(Exception ignored) {}
    }

    @Override
    protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if(requestCode==PICK_IMAGE &&
            resultCode==RESULT_OK && data!=null) {

            Uri uri = data.getData();

            if(uri!=null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                        uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch(Exception ignored) {}

                showHome();
                preview.setImageURI(uri);
                analyzeImage(uri);
            }
        }
    }

    @Override
    protected void onDestroy() {
        if(recognizer!=null) recognizer.close();
        super.onDestroy();
    }
}
