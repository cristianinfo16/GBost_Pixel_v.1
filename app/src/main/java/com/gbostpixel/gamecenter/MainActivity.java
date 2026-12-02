package com.gbostpixel.gamecenter;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String PREFS = "gbost_preferences";
    private static final String KEY_OVERLAY = "overlay_enabled";
    private static final int REQUEST_OVERLAY = 30;
    private LinearLayout page;
    private String currentTab = "Juegos";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showDashboard("Juegos");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (page != null) showDashboard(currentTab);
    }

    private void showDashboard(String tab) {
        currentTab = tab;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF11111B);
        root.setPadding(dp(18), dp(12), dp(18), dp(10));

        TextView brand = text("GBost Pixel", 24, Color.WHITE, true);
        root.addView(brand);
        TextView section = text(tab.toUpperCase(Locale.ROOT), 11, 0xFFAAA9BA, true);
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sectionParams.topMargin = dp(3);
        sectionParams.bottomMargin = dp(12);
        root.addView(section, sectionParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);

        if ("Ajustes".equals(tab)) renderSettings();
        else renderGames();

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, dp(8), 0, 0);
        addNavButton(nav, "Juegos", tab);
        addNavButton(nav, "Ajustes", tab);
        root.addView(nav);
        setContentView(root);
    }

    private void renderGames() {
        List<GameItem> games = findGames();
        if (games.isEmpty()) {
            addHeading("Tus juegos", "No se detectaron juegos instalados.");
            return;
        }
        addHeading("Tus juegos", games.size() + " juegos · toca un icono para abrir");
        LinearLayout row = null;
        for (int i = 0; i < games.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.TOP);
                page.addView(row, cardParams());
            }
            addGameTile(row, games.get(i));
        }
        if (games.size() % 2 != 0 && row != null) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(1), 1));
        }
    }

    private void addGameTile(LinearLayout row, GameItem game) {
        LinearLayout tile = new LinearLayout(this);
        tile.setGravity(Gravity.CENTER);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(10), dp(16), dp(10), dp(16));
        tile.setBackground(round(0xFF1D1D2B, 18));
        tile.setClickable(true);
        tile.setFocusable(true);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(game.icon);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(64), dp(64));
        tile.addView(icon, iconParams);

        TextView label = text(game.label, 14, Color.WHITE, true);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = dp(9);
        tile.addView(label, labelParams);

        tile.setOnClickListener(v -> launchGame(game));
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        tileParams.setMargins(0, 0, dp(7), 0);
        row.addView(tile, tileParams);
    }

    private void renderSettings() {
        addHeading("Rendimiento del teléfono", "Ajustes nativos disponibles en tu dispositivo");
        addSettingsButton("Frecuencia de pantalla", Settings.ACTION_DISPLAY_SETTINGS);
        addSettingsButton("Batería y ahorro de energía", Settings.ACTION_BATTERY_SAVER_SETTINGS);

        addHeading("Panel flotante", "Monitor opcional mientras juegas");
        Switch overlaySwitch = new Switch(this);
        overlaySwitch.setText("Mostrar burbuja flotante");
        overlaySwitch.setTextColor(Color.WHITE);
        overlaySwitch.setTextSize(15);
        overlaySwitch.setChecked(preferences().getBoolean(KEY_OVERLAY, false));
        addInCard(overlaySwitch);
        overlaySwitch.setOnCheckedChangeListener((button, checked) -> {
            if (checked && !Settings.canDrawOverlays(this)) {
                preferences().edit().putBoolean(KEY_OVERLAY, false).apply();
                Intent permissionIntent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(permissionIntent, REQUEST_OVERLAY);
            } else {
                preferences().edit().putBoolean(KEY_OVERLAY, checked).apply();
                if (!checked) stopService(new Intent(this, GameOverlayService.class));
            }
        });
        addCardText("Muestra memoria RAM disponible del teléfono y batería. Android no expone a esta app los FPS, la caché ni el consumo exacto de cada juego.");

        addHeading("Caché", "Controlada por Android");
        addCardText("Android no permite borrar desde otra app la caché privada de los juegos ni hacerlo en silencio. Por seguridad, esta app no modifica sus datos.");
    }

    private void addSettingsButton(String label, String action) {
        TextView button = text(label, 15, Color.WHITE, true);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(dp(15), 0, dp(15), 0);
        button.setBackground(round(0xFF493B77, 14));
        page.addView(button, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) button.getLayoutParams();
        params.bottomMargin = dp(9);
        button.setLayoutParams(params);
        button.setOnClickListener(v -> {
            try {
                startActivity(new Intent(action));
            } catch (ActivityNotFoundException exception) {
                Toast.makeText(this, "Este ajuste no está disponible en el teléfono.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private List<GameItem> findGames() {
        ArrayList<GameItem> games = new ArrayList<>();
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> activities = getPackageManager().queryIntentActivities(launcherIntent, 0);
        Set<String> seen = new HashSet<>();
        for (ResolveInfo resolveInfo : activities) {
            if (resolveInfo.activityInfo == null) continue;
            String packageName = resolveInfo.activityInfo.packageName;
            if (packageName.equals(getPackageName()) || !seen.add(packageName)) continue;
            try {
                ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
                CharSequence labelValue = getPackageManager().getApplicationLabel(info);
                String label = labelValue == null ? packageName : labelValue.toString();
                if (isGame(info, packageName, label)) {
                    Drawable icon = resolveInfo.activityInfo.loadIcon(getPackageManager());
                    games.add(new GameItem(packageName, label, icon));
                }
            } catch (PackageManager.NameNotFoundException ignored) {
                // The package may be removed while Android is returning launcher activities.
            }
        }
        Collections.sort(games, Comparator.comparing(game -> game.label.toLowerCase(Locale.ROOT)));
        return games;
    }

    private boolean isGame(ApplicationInfo info, String packageName, String label) {
        String identity = (packageName + " " + label).toLowerCase(Locale.ROOT);
        return info.category == ApplicationInfo.CATEGORY_GAME
                || identity.contains("roblox")
                || identity.contains("pokemon")
                || identity.contains("pokémon")
                || identity.contains("lego")
                || identity.contains("minecraft");
    }

    private void launchGame(GameItem game) {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(game.packageName);
        if (launchIntent == null) {
            Toast.makeText(this, "No se pudo abrir " + game.label, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean overlayEnabled = preferences().getBoolean(KEY_OVERLAY, false);
        if (overlayEnabled && Settings.canDrawOverlays(this)) {
            Intent serviceIntent = new Intent(this, GameOverlayService.class);
            serviceIntent.putExtra(GameOverlayService.EXTRA_GAME_NAME, game.label);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent);
            else startService(serviceIntent);
        }
        try {
            startActivity(launchIntent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No se pudo abrir " + game.label, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OVERLAY) {
            boolean granted = Settings.canDrawOverlays(this);
            preferences().edit().putBoolean(KEY_OVERLAY, granted).apply();
            if (!granted) Toast.makeText(this, "Permiso de burbuja no concedido.", Toast.LENGTH_SHORT).show();
            showDashboard("Ajustes");
        }
    }

    private void addNavButton(LinearLayout nav, String label, String selectedTab) {
        TextView button = text(label, 14,
                label.equals(selectedTab) ? 0xFFD8B4FE : 0xFFAAA9BA, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(round(label.equals(selectedTab) ? 0xFF292343 : 0xFF1D1D2B, 16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(46), 1);
        params.setMargins(dp(3), 0, dp(3), 0);
        nav.addView(button, params);
        button.setOnClickListener(v -> showDashboard(label));
    }

    private void addHeading(String title, String subtitle) {
        TextView heading = text(title, 21, Color.WHITE, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = dp(8);
        page.addView(heading, headingParams);
        TextView details = text(subtitle, 13, 0xFFAAA9BA, false);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        detailsParams.topMargin = dp(4);
        detailsParams.bottomMargin = dp(12);
        page.addView(details, detailsParams);
    }

    private void addCardText(String message) {
        TextView card = text(message, 14, 0xFFC9C6D8, false);
        card.setPadding(dp(15), dp(13), dp(15), dp(13));
        card.setBackground(round(0xFF1D1D2B, 18));
        page.addView(card, cardParams());
    }

    private void addInCard(View child) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(8), dp(12), dp(8));
        card.setBackground(round(0xFF1D1D2B, 18));
        card.addView(child, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(card, cardParams());
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        return params;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private SharedPreferences preferences() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private static class GameItem {
        final String packageName;
        final String label;
        final Drawable icon;

        GameItem(String packageName, String label, Drawable icon) {
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
        }
    }
}
