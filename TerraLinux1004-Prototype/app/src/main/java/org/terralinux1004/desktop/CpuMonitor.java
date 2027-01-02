
package org.terralinux1004.desktop;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.view.View;
import java.io.RandomAccessFile;
import java.util.ArrayDeque;

public class CpuMonitor extends View {

    private final Paint paint = new Paint(3);
    private final ArrayDeque<Float> history = new ArrayDeque<>();

    private long previousTotal = 0;
    private long previousIdle = 0;
    private float usage = 0;

    public CpuMonitor(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public float getUsage() {
        return usage;
    }

    public void updateCpu() {
        try {
            RandomAccessFile reader =
                new RandomAccessFile("/proc/stat", "r");

            String line = reader.readLine();
            reader.close();

            String[] values = line.trim().split("\\s+");

            long idle = Long.parseLong(values[4]);
            long total = 0;

            for (int i = 1; i < values.length; i++) {
                total += Long.parseLong(values[i]);
            }

            if (previousTotal != 0) {
                long totalDiff = total - previousTotal;
                long idleDiff = idle - previousIdle;

                if (totalDiff > 0) {
                    usage = 100f *
                        (totalDiff - idleDiff) / totalDiff;
                }
            }

            previousTotal = total;
            previousIdle = idle;

            if (history.size() >= 60) history.removeFirst();
            history.addLast(usage);

        } catch (Exception e) {
            usage = 0;
        }

        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();

        canvas.drawColor(Color.rgb(17, 28, 42));

        paint.setColor(Color.rgb(65, 80, 100));
        paint.setStrokeWidth(1);

        for (int i = 1; i < 4; i++) {
            float y = h * i / 4f;
            canvas.drawLine(0, y, w, y, paint);
        }

        paint.setColor(Color.rgb(33, 201, 154));
        paint.setStrokeWidth(3);
        paint.setStyle(Paint.Style.STROKE);

        float step = history.size() > 1
            ? w / (history.size() - 1) : w;

        float x = 0;
        float previousY = h;

        for (float value : history) {
            float y = h - (value / 100f * h);

            if (x == 0) {
                previousY = y;
            } else {
                canvas.drawLine(x - step, previousY, x, y, paint);
                previousY = y;
            }

            x += step;
        }

        paint.setStyle(Paint.Style.FILL);
    }
}
