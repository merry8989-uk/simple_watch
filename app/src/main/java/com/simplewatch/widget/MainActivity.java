package com.simplewatch.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault());

    private Prefs prefs;

    private FrameLayout previewCard;
    private LinearLayout previewLabelRow;
    private TextView previewLabel;
    private TextView previewTime;
    private TextView previewDate;
    private TextView transparencyValue;
    private TextView sizeValue;
    private EditText labelInput;
    private RadioGroup fontGroup;
    private RadioGroup formatGroup;
    private CheckBox secondsBox;
    private CheckBox dateBox;

    private final int[] swatchIds = {
            R.id.sw_0, R.id.sw_1, R.id.sw_2, R.id.sw_3,
            R.id.sw_4, R.id.sw_5, R.id.sw_6, R.id.sw_7
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            renderPreviewTime();
            handler.postDelayed(this, 1000 - (System.currentTimeMillis() % 1000));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = Prefs.load(this);

        previewCard = findViewById(R.id.preview_card);
        previewLabelRow = findViewById(R.id.preview_label_row);
        previewLabel = findViewById(R.id.preview_label);
        previewTime = findViewById(R.id.preview_time);
        previewDate = findViewById(R.id.preview_date);
        transparencyValue = findViewById(R.id.tv_transparency);
        sizeValue = findViewById(R.id.tv_size);
        labelInput = findViewById(R.id.et_label);
        fontGroup = findViewById(R.id.rg_font);
        formatGroup = findViewById(R.id.rg_format);
        secondsBox = findViewById(R.id.cb_seconds);
        dateBox = findViewById(R.id.cb_date);

        final SeekBar transparency = findViewById(R.id.sb_transparency);
        final SeekBar size = findViewById(R.id.sb_size);

        transparency.setProgress(prefs.alphaStep);
        size.setProgress(prefs.textSize - 24);
        labelInput.setText(prefs.label);
        fontGroup.check(prefs.mono ? R.id.rb_mono : R.id.rb_sans);
        formatGroup.check(prefs.h24 ? R.id.rb_24 : R.id.rb_12);
        secondsBox.setChecked(prefs.showSeconds);
        dateBox.setChecked(prefs.showDate);

        transparency.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                prefs.alphaStep = value;
                apply();
            }
        });

        size.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                prefs.textSize = value + 24;
                apply();
            }
        });

        for (int i = 0; i < swatchIds.length; i++) {
            final int index = i;
            findViewById(swatchIds[i]).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    prefs.textColor = Prefs.COLORS[index];
                    apply();
                }
            });
        }

        fontGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                prefs.mono = checkedId == R.id.rb_mono;
                apply();
            }
        });

        formatGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                prefs.h24 = checkedId == R.id.rb_24;
                apply();
            }
        });

        secondsBox.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                prefs.showSeconds = isChecked;
                apply();
            }
        });

        dateBox.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                prefs.showDate = isChecked;
                apply();
            }
        });

        labelInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                prefs.label = s.toString();
                apply();
            }
        });

        Button pin = findViewById(R.id.pin_button);
        pin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pinWidget();
            }
        });

        TextView footer = findViewById(R.id.footer);
        footer.setText(getString(R.string.footer));

        apply();
    }

    private void apply() {
        prefs.save(this);
        updateControls();
        renderPreviewBackground();
        renderPreviewText();
        WatchWidgetProvider.refreshAll(this);
        WatchWidgetProvider.schedule(this);
    }

    private void updateControls() {
        transparencyValue.setText(transparencyText(prefs.alphaStep));
        sizeValue.setText(prefs.textSize + " sp");

        for (int i = 0; i < swatchIds.length; i++) {
            ImageView swatch = findViewById(swatchIds[i]);
            boolean selected = Prefs.COLORS[i] == prefs.textColor;
            swatch.setBackgroundResource(selected ? R.drawable.swatch_ring : 0);
        }
    }

    private String transparencyText(int step) {
        int percent = step * 10;
        if (percent == 0) {
            return "0% — poora transparent";
        }
        if (percent == 100) {
            return "100% — solid card";
        }
        return percent + "% parda";
    }

    private void renderPreviewBackground() {
        int alpha = (int) Math.round(prefs.alphaStep * 25.5);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(26));
        bg.setColor(Color.argb(alpha, 0x12, 0x15, 0x1C));
        if (alpha > 0) {
            bg.setStroke(dp(1), Color.argb(Math.min(255, alpha + 40), 0x23, 0x2A, 0x38));
        }
        previewCard.setBackground(bg);
    }

    private void renderPreviewText() {
        boolean hasLabel = prefs.label != null && prefs.label.trim().length() > 0;
        previewLabelRow.setVisibility(hasLabel ? View.VISIBLE : View.GONE);
        if (hasLabel) {
            previewLabel.setText(prefs.label.trim().toUpperCase(Locale.getDefault()));
        }
        previewLabel.setTextColor(prefs.softColor());
        previewDate.setTextColor(prefs.softColor());

        Typeface face = prefs.mono
                ? Typeface.MONOSPACE
                : Typeface.create("sans-serif-condensed", Typeface.BOLD);
        previewTime.setTypeface(face, Typeface.BOLD);
        previewLabel.setTypeface(face);
        previewDate.setTypeface(prefs.mono ? Typeface.MONOSPACE : Typeface.SANS_SERIF);

        previewTime.setTextColor(prefs.textColor);
        previewTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.textSize);
        previewDate.setVisibility(prefs.showDate ? View.VISIBLE : View.GONE);
        previewDate.setText(dateFormat.format(new Date()));

        renderPreviewTime();
    }

    private void renderPreviewTime() {
        java.util.Calendar now = java.util.Calendar.getInstance();
        int hour = now.get(java.util.Calendar.HOUR_OF_DAY);
        int minute = now.get(java.util.Calendar.MINUTE);
        int second = now.get(java.util.Calendar.SECOND);

        String text;
        if (prefs.h24) {
            text = prefs.showSeconds
                    ? String.format(Locale.ENGLISH, "%02d:%02d:%02d", hour, minute, second)
                    : String.format(Locale.ENGLISH, "%02d:%02d", hour, minute);
        } else {
            int h12 = hour % 12;
            if (h12 == 0) {
                h12 = 12;
            }
            String suffix = hour < 12 ? "AM" : "PM";
            text = prefs.showSeconds
                    ? String.format(Locale.ENGLISH, "%d:%02d:%02d %s", h12, minute, second, suffix)
                    : String.format(Locale.ENGLISH, "%d:%02d %s", h12, minute, suffix);
        }
        previewTime.setText(text);
    }

    private void pinWidget() {
        if (Build.VERSION.SDK_INT < 26) {
            Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show();
            return;
        }
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        ComponentName provider = new ComponentName(this, WatchWidgetProvider.class);
        if (manager != null && manager.isRequestPinAppWidgetSupported()) {
            manager.requestPinAppWidget(provider, null, null);
        } else {
            Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    /** SeekBar ka sirf wahi method chahiye jo hum use karte hain. */
    private abstract static class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }
}
