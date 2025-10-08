package com.flashden.kursachmobilebd;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.graphics.drawable.DrawableKt;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SunMoonArcView extends View {

    private Paint dashedPaint;
    private Path arcPath;
    private RectF arcRect;
    private Bitmap sunBitmap, moonBitmap;

    private float iconX, iconY;
    private float progress = 0.0f;
    private boolean isDay = true;

    public SunMoonArcView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        dashedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dashedPaint.setColor(Color.WHITE);
        dashedPaint.setStyle(Paint.Style.STROKE);
        dashedPaint.setStrokeWidth(3f);
        dashedPaint.setPathEffect(new DashPathEffect(new float[]{10, 10}, 0));

        arcPath = new Path();
        arcRect = new RectF();

        int iconColor = Color.parseColor("#FFDD44");
        int iconSize = 60;

        Drawable sunDrawable = ContextCompat.getDrawable(getContext(), R.drawable.ic_sun);
        if (sunDrawable != null) {
            Drawable mutableSunDrawable = DrawableCompat.wrap(sunDrawable).mutate();
            DrawableCompat.setTint(mutableSunDrawable, iconColor);
            sunBitmap = DrawableKt.toBitmap(mutableSunDrawable, iconSize, iconSize, null);
        }

        Drawable moonDrawable = ContextCompat.getDrawable(getContext(), R.drawable.ic_moon);
        if (moonDrawable != null) {
            Drawable mutableMoonDrawable = DrawableCompat.wrap(moonDrawable).mutate();
            DrawableCompat.setTint(mutableMoonDrawable, iconColor);
            moonBitmap = DrawableKt.toBitmap(mutableMoonDrawable, iconSize, iconSize, null);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float padding = 40f;
        arcRect.set(padding, padding, w - padding, h + (h - 2 * padding));
        arcPath.reset();
        arcPath.addArc(arcRect, 180, 180);
        updateIconPosition();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawPath(arcPath, dashedPaint);

        Bitmap currentIcon = isDay ? sunBitmap : moonBitmap;
        if (currentIcon != null) {
            canvas.drawBitmap(currentIcon, iconX - currentIcon.getWidth() / 2f, iconY - currentIcon.getHeight() / 2f, null);
        }
    }

    public void updateData(String sunriseStr, String sunsetStr) {
        long sunriseTime = parseTimeToMillis(sunriseStr);
        long sunsetTime = parseTimeToMillis(sunsetStr);
        long currentTime = System.currentTimeMillis();

        if (sunriseTime == -1 || sunsetTime == -1) {
            isDay = true;
            progress = 0;
        } else if (currentTime > sunriseTime && currentTime < sunsetTime) {
            isDay = true;
            long totalDaylight = sunsetTime - sunriseTime;
            long elapsed = currentTime - sunriseTime;
            progress = (float) elapsed / totalDaylight;
        } else {
            isDay = false;
            progress = 0.5f;
        }

        updateIconPosition();
        invalidate();
    }

    private void updateIconPosition() {
        if (arcRect.width() <= 0) return;
        double angle = Math.PI * progress;
        float radiusX = arcRect.width() / 2f;
        float radiusY = arcRect.height() / 2f;
        float centerX = arcRect.centerX();
        float centerY = arcRect.centerY();

        iconX = centerX - (float) (Math.cos(angle) * radiusX);
        iconY = centerY - (float) (Math.sin(angle) * radiusY);
    }

    private long parseTimeToMillis(String timeStr) {
        // ... Этот метод без изменений ...
        SimpleDateFormat apiFormat = new SimpleDateFormat("hh:mm a", Locale.US);
        try {
            Date date = apiFormat.parse(timeStr);
            Date today = new Date();
            if (date != null) {
                date.setYear(today.getYear());
                date.setMonth(today.getMonth());
                date.setDate(today.getDate());
            }
            return date != null ? date.getTime() : -1;
        } catch (ParseException e) {
            return -1;
        }
    }

    // --- ИЗМЕНЕННЫЙ МЕТОД ---
    public static String formatTo24h(String timeStr) {
        // Если API прислало null или текст "No ..." (например, "No moonset")
        if (timeStr == null || timeStr.contains("No")) {
            return "—"; // Возвращаем красивый прочерк
        }

        SimpleDateFormat apiFormat = new SimpleDateFormat("hh:mm a", Locale.US);
        SimpleDateFormat displayFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        try {
            Date date = apiFormat.parse(timeStr);
            return date != null ? displayFormat.format(date) : "—";
        } catch (ParseException e) {
            return "—"; // В случае любой другой ошибки тоже возвращаем прочерк
        }
    }
}