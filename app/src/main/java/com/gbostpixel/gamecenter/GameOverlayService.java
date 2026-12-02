package com.gbostpixel.gamecenter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class GameOverlayService extends Service {
    static final String EXTRA_GAME_NAME = "game_name";
    private static final String CHANNEL_ID = "game_overlay";
    private static final int NOTIFICATION_ID = 24;
    private WindowManager windowManager;
    private View bubble;
    private String gameName = "Tu juego";

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.hasExtra(EXTRA_GAME_NAME)) {
            gameName = intent.getStringExtra(EXTRA_GAME_NAME);
        }
        startForeground(NOTIFICATION_ID, buildNotification());
        if (Settings.canDrawOverlays(this)) showBubble();
        else stopSelf();
        return START_NOT_STICKY;
    }

    private void showBubble() {
        if (bubble != null) {
            TextView title = bubble.findViewById(1);
            if (title != null) title.setText("GAME CENTER · " + gameName);
            return;
        }
        LinearLayout panel = new LinearLayout(this);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(12), dp(6), dp(8), dp(6));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xEE27233D);
        background.setCornerRadius(dp(28));
        background.setStroke(dp(1), 0xFF9277D7);
        panel.setBackground(background);

        TextView title = new TextView(this);
        title.setId(1);
        title.setText("GAME CENTER · " + gameName);
        title.setTextColor(Color.WHITE);
        title.setTextSize(12);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setMaxLines(1);
        panel.addView(title);

        TextView close = new TextView(this);
        close.setText("  ×");
        close.setTextColor(0xFFD8B4FE);
        close.setTextSize(20);
        close.setGravity(Gravity.CENTER);
        panel.addView(close);
        close.setOnClickListener(view -> stopSelf());
        panel.setOnTouchListener(new BubbleTouchListener(panel));

        int windowType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = dp(12);
        params.y = dp(120);
        try {
            windowManager.addView(panel, params);
            bubble = panel;
        } catch (WindowManager.BadTokenException exception) {
            stopSelf();
        }
    }

    private Notification buildNotification() {
        Intent appIntent = new Intent(this, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(this, 0, appIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stopIntent = new Intent(this, GameOverlayService.class).setAction("stop_overlay");
        PendingIntent stopPendingIntent = PendingIntent.getService(this, 1, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("GBost Pixel · panel de juego")
                .setContentText("Panel flotante para " + gameName)
                .setContentIntent(openPendingIntent)
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cerrar panel", stopPendingIntent)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "Panel flotante de juego", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        if (bubble != null && windowManager != null) {
            windowManager.removeView(bubble);
            bubble = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private class BubbleTouchListener implements View.OnTouchListener {
        private final View view;
        private int initialX;
        private int initialY;
        private float initialTouchX;
        private float initialTouchY;

        BubbleTouchListener(View view) {
            this.view = view;
        }

        @Override
        public boolean onTouch(View touched, android.view.MotionEvent event) {
            WindowManager.LayoutParams params = (WindowManager.LayoutParams) view.getLayoutParams();
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                initialX = params.x;
                initialY = params.y;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                return true;
            }
            if (event.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                params.x = initialX + (int) (initialTouchX - event.getRawX());
                params.y = initialY + (int) (event.getRawY() - initialTouchY);
                windowManager.updateViewLayout(view, params);
                return true;
            }
            return event.getAction() == android.view.MotionEvent.ACTION_UP;
        }
    }
}
