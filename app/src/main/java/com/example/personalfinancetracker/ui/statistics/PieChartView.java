package com.example.personalfinancetracker.ui.statistics;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class PieChartView extends View {

    private final List<CategoryStatItem> items = new ArrayList<>();
    private final Paint slicePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerHolePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ovalRect = new RectF();

    public PieChartView(Context context) {
        super(context);
        init();
    }

    public PieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PieChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        slicePaint.setStyle(Paint.Style.FILL);

        emptyPaint.setStyle(Paint.Style.FILL);
        emptyPaint.setColor(Color.parseColor("#E2E8F0"));

        centerHolePaint.setStyle(Paint.Style.FILL);
        centerHolePaint.setColor(Color.WHITE);
    }

    public void setData(List<CategoryStatItem> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int size = Math.min(width, height);
        if (size <= 0) {
            size = 300;
        }
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        float radius = Math.min(width, height) / 2f;
        float padding = 8f;

        ovalRect.set(padding, padding, width - padding, height - padding);

        if (items.isEmpty()) {
            canvas.drawArc(ovalRect, 0, 360, true, emptyPaint);
            canvas.drawCircle(width / 2f, height / 2f, radius * 0.6f, centerHolePaint);
            return;
        }

        float startAngle = -90f;
        for (CategoryStatItem item : items) {
            float sweepAngle = (float) (item.getPercentage() / 100.0 * 360.0);
            if (sweepAngle <= 0) continue;

            int color = parseColor(item.getColorHex());
            slicePaint.setColor(color);

            canvas.drawArc(ovalRect, startAngle, sweepAngle, true, slicePaint);
            startAngle += sweepAngle;
        }

        // Draw center hole to create a Donut Chart
        canvas.drawCircle(width / 2f, height / 2f, radius * 0.6f, centerHolePaint);
    }

    private int parseColor(String hexColor) {
        try {
            if (hexColor != null && !hexColor.isEmpty()) {
                return Color.parseColor(hexColor);
            }
        } catch (Exception ignored) {
        }
        return Color.parseColor("#3B82F6");
    }
}
