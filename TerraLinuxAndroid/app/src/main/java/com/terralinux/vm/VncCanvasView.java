package com.terralinux.vm;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;

public class VncCanvasView extends View {
    private Bitmap screenBitmap;
    private volatile boolean running = false;
    private DataOutputStream out;
    private int fbWidth = 800, fbHeight = 600;
    private float scaleFactor = 1.0f, panX = 0f, panY = 0f, lastPanX = 0f, lastPanY = 0f;
    private boolean isPanning = false;
    private float cursorX = -1f, cursorY = -1f;
    private final Paint cursorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    public VncCanvasView(Context context) {
        super(context);
        setBackgroundColor(0xFF000000);
        cursorPaint.setStyle(Paint.Style.STROKE);
        cursorPaint.setStrokeWidth(3f);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                float prev = scaleFactor;
                scaleFactor = Math.max(1.0f, Math.min(scaleFactor * d.getScaleFactor(), 4.0f));
                panX = d.getFocusX() - (d.getFocusX() - panX) * (scaleFactor / prev);
                panY = d.getFocusY() - (d.getFocusY() - panY) * (scaleFactor / prev);
                clampPan();
                invalidate();
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapUp(MotionEvent e) {
                int[] c = screenToFb(e.getX(), e.getY());
                sendMouseClick(c[0], c[1], 1);
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e) {
                int[] c = screenToFb(e.getX(), e.getY());
                sendDoubleClick(c[0], c[1]);
                return true;
            }
            @Override public void onLongPress(MotionEvent e) {
                int[] c = screenToFb(e.getX(), e.getY());
                sendMouseClick(c[0], c[1], 4);
            }
        });
    }

    private void clampPan() {
        panX = Math.max(getWidth() - getWidth() * scaleFactor, Math.min(0f, panX));
        panY = Math.max(getHeight() - getHeight() * scaleFactor, Math.min(0f, panY));
    }

    private int[] screenToFb(float sx, float sy) {
        if (getWidth() == 0 || getHeight() == 0) return new int[]{0, 0};
        int vx = Math.max(0, Math.min(fbWidth - 1, (int) (((sx - panX) / scaleFactor) * fbWidth / getWidth())));
        int vy = Math.max(0, Math.min(fbHeight - 1, (int) (((sy - panY) / scaleFactor) * fbHeight / getHeight())));
        cursorX = vx; cursorY = vy;
        postInvalidate();
        return new int[]{vx, vy};
    }
    public void connectLocal() {
        running = true;
        new Thread(() -> {
            Socket socket = null;
            for (int i = 0; i < 25 && running; i++) {
                try { socket = new Socket("127.0.0.1", 5900); break; }
                catch (Exception e) { try { Thread.sleep(300); } catch (InterruptedException ignored) {} }
            }
            if (socket == null) return;
            try {
                DataInputStream in = new DataInputStream(socket.getInputStream());
                out = new DataOutputStream(socket.getOutputStream());
                byte[] ver = new byte[12]; in.readFully(ver);
                out.write("RFB 003.008\n".getBytes("US-ASCII")); out.flush();
                int numSec = in.readUnsignedByte(); byte[] secTypes = new byte[numSec]; in.readFully(secTypes);
                out.writeByte(1); out.flush(); in.readInt();
                out.writeByte(1); out.flush();
                fbWidth = in.readUnsignedShort(); fbHeight = in.readUnsignedShort();
                byte[] pixFmt = new byte[16]; in.readFully(pixFmt);
                int nameLen = in.readInt(); byte[] nameBytes = new byte[nameLen]; in.readFully(nameBytes);
                screenBitmap = Bitmap.createBitmap(fbWidth, fbHeight, Bitmap.Config.ARGB_8888);
                out.writeByte(0); out.write(new byte[3]); out.writeByte(32); out.writeByte(24);
                out.writeByte(0); out.writeByte(1); out.writeShort(255); out.writeShort(255); out.writeShort(255);
                out.writeByte(16); out.writeByte(8); out.writeByte(0); out.write(new byte[3]);
                out.writeByte(2); out.writeByte(0); out.writeShort(2); out.writeInt(0); out.writeInt(-223);
                out.flush();
                requestUpdate(false);
                while (running) {
                    if (in.readUnsignedByte() == 0) {
                        in.readUnsignedByte();
                        int rects = in.readUnsignedShort();
                        for (int r = 0; r < rects; r++) {
                            int x = in.readUnsignedShort(), y = in.readUnsignedShort();
                            int w = in.readUnsignedShort(), h = in.readUnsignedShort(), enc = in.readInt();
                            if (enc == -223) {
                                fbWidth = w; fbHeight = h;
                                screenBitmap = Bitmap.createBitmap(fbWidth, fbHeight, Bitmap.Config.ARGB_8888);
                            } else if (enc == 0 && w > 0 && h > 0) {
                                byte[] raw = new byte[w * h * 4]; in.readFully(raw);
                                int[] pixels = new int[w * h];
                                for (int i = 0; i < pixels.length; i++) {
                                    pixels[i] = 0xFF000000 | ((raw[i * 4 + 2] & 0xFF) << 16) | ((raw[i * 4 + 1] & 0xFF) << 8) | (raw[i * 4] & 0xFF);
                                }
                                if (screenBitmap != null && x + w <= screenBitmap.getWidth() && y + h <= screenBitmap.getHeight()) {
                                    screenBitmap.setPixels(pixels, 0, w, x, y, w, h);
                                }
                            }
                        }
                        postInvalidate();
                        requestUpdate(true);
                    }
                }
            } catch (Exception ignored) {}
        }).start();
    }

    private void requestUpdate(boolean inc) throws Exception {
        if (out == null) return;
        synchronized (this) { out.writeByte(3); out.writeByte(inc ? 1 : 0); out.writeShort(0); out.writeShort(0); out.writeShort(fbWidth); out.writeShort(fbHeight); out.flush(); }
    }

    public void sendKey(int keysym) {
        new Thread(() -> {
            try { if (out == null) return; synchronized (this) { out.writeByte(4); out.writeByte(1); out.writeShort(0); out.writeInt(keysym); out.writeByte(4); out.writeByte(0); out.writeShort(0); out.writeInt(keysym); out.flush(); } } catch (Exception ignored) {}
        }).start();
    }

    private void sendPtr(int mask, int x, int y) throws Exception {
        if (out == null) return;
        synchronized (this) { out.writeByte(5); out.writeByte(mask); out.writeShort(x); out.writeShort(y); out.flush(); }
    }

    private void sendMouseClick(int x, int y, int mask) {
        new Thread(() -> { try { sendPtr(0, x, y); Thread.sleep(20); sendPtr(mask, x, y); Thread.sleep(40); sendPtr(0, x, y); } catch (Exception ignored) {} }).start();
    }

    private void sendDoubleClick(int x, int y) {
        new Thread(() -> { try { sendPtr(0, x, y); Thread.sleep(15); sendPtr(1, x, y); Thread.sleep(30); sendPtr(0, x, y); Thread.sleep(60); sendPtr(1, x, y); Thread.sleep(30); sendPtr(0, x, y); } catch (Exception ignored) {} }).start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        scaleDetector.onTouchEvent(e);
        gestureDetector.onTouchEvent(e);
        int action = e.getActionMasked();
        if (e.getPointerCount() >= 2) {
            if (action == MotionEvent.ACTION_POINTER_DOWN) {
                lastPanX = (e.getX(0) + e.getX(1)) / 2f; lastPanY = (e.getY(0) + e.getY(1)) / 2f; isPanning = true;
            } else if (action == MotionEvent.ACTION_MOVE && isPanning && !scaleDetector.isInProgress()) {
                float cx = (e.getX(0) + e.getX(1)) / 2f, cy = (e.getY(0) + e.getY(1)) / 2f;
                panX += (cx - lastPanX); panY += (cy - lastPanY); lastPanX = cx; lastPanY = cy;
                clampPan(); invalidate();
            } else if (action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_UP) { isPanning = false; }
            return true;
        }
        if (!scaleDetector.isInProgress() && !isPanning) {
            final int[] c = screenToFb(e.getX(), e.getY());
            if (action == MotionEvent.ACTION_MOVE) new Thread(() -> { try { sendPtr(1, c[0], c[1]); } catch (Exception ignored) {} }).start();
            else if (action == MotionEvent.ACTION_UP) new Thread(() -> { try { sendPtr(0, c[0], c[1]); } catch (Exception ignored) {} }).start();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (screenBitmap != null) {
            canvas.save(); canvas.translate(panX, panY); canvas.scale(scaleFactor, scaleFactor);
            canvas.drawBitmap(screenBitmap, null, new RectF(0, 0, getWidth(), getHeight()), null);
            if (cursorX >= 0 && cursorY >= 0 && fbWidth > 0 && fbHeight > 0) {
                float sx = cursorX * getWidth() / (float) fbWidth, sy = cursorY * getHeight() / (float) fbHeight;
                cursorPaint.setColor(0xFF000000); canvas.drawCircle(sx, sy, 8f / scaleFactor, cursorPaint);
                cursorPaint.setColor(0xFFFFFFFF); canvas.drawCircle(sx, sy, 6f / scaleFactor, cursorPaint);
            }
            canvas.restore();
        }
    }

    public void disconnect() { running = false; }
}
