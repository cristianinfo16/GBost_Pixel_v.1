package com.gbostpixel.gamecenter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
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
    private static final String KEY_SELECTED_GAMES = "selected_games";
    private static final int REQUEST_OVERLAY = 30;
    private static final int REQUEST_CACHE_SETTINGS = 31;
    private final Handler handler = new Handler();
    private LinearLayout page;
    private String currentTab = "Inicio";
    private boolean showingSplash = true;
    private final ArrayList<GameItem> pendingCacheApps = new ArrayList<>();
    private int cacheAppIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showSplash();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!showingSplash) {
            showDashboard(currentTab);
        }
    }

    private void showSplash() {
        showingSplash = true;
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.rgb(17, 17, 27));
        LinearLayout center = new LinearLayout(this);
        center.setGravity(Gravity.CENTER);
        center.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams centerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        screen.addView(center, centerParams);

        LinearLayout tiles = new LinearLayout(this);
        tiles.setGravity(Gravity.CENTER);
        center.addView(tiles);
        int[] colors = {0xFF8B5CF6, 0xFF22D3EE, 0xFFA3E635, 0xFFF472B6};
        for (int i = 0; i < colors.length; i++) {
            TextView tile = new TextView(this);
            tile.setText(i == 0 ? "G" : "");
            tile.setTextColor(Color.WHITE);
            tile.setTextSize(25);
            tile.setTypeface(Typeface.DEFAULT_BOLD);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(round(colors[i], 18));
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(dp(54), dp(54));
            tileParams.setMargins(dp(5), 0, dp(5), 0);
            tiles.addView(tile, tileParams);
            tile.setAlpha(0f);
            tile.setTranslationY(dp(18));
            tile.animate().alpha(1f).translationY(0).setStartDelay(i * 100L).setDuration(380).start();
        }

        TextView title = text("GBost Pixel", 30, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(22);
        center.addView(title, titleParams);
        TextView subtitle = text("Tu espacio para jugar", 15, 0xFFAAA9BA, false);
        subtitle.setGravity(Gravity.CENTER);
        center.addView(subtitle);
        setContentView(screen);

        handler.postDelayed(() -> {
            showingSplash = false;
            showDashboard("Inicio");
        }, 1550);
    }

    private void showDashboard(String tab) {
        currentTab = tab;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF11111B);
        root.setPadding(dp(18), dp(12), dp(18), dp(10));

        TextView brand = text("GBost Pixel", 24, Color.WHITE, true);
        root.addView(brand);
        TextView section = text("GAME CENTER  •  " + tab.toUpperCase(Locale.ROOT), 11, 0xFFAAA9BA, true);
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

        if ("Juegos".equals(tab)) {
            renderGames();
        } else if ("Ajustes".equals(tab)) {
            renderSettings();
        } else {
            renderHome();
        }

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, dp(8), 0, 0);
        addNavButton(nav, "Inicio", tab);
        addNavButton(nav, "Juegos", tab);
        addNavButton(nav, "Ajustes", tab);
        root.addView(nav);
        setContentView(root);
    }

    private void renderHome() {
        addHero();
        List<GameItem> games = findGames();
        addHeading("Tus juegos", games.isEmpty() ? "No se detectaron juegos instalados" : games.size() + " juegos detectados");
        if (games.isEmpty()) {
            addCardText("Cuando instales juegos compatibles aparecerán aquí. Puedes revisar también la pestaña Juegos.");
        } else {
            int count = Math.min(games.size(), 4);
            for (int i = 0; i < count; i++) {
                addGameCard(games.get(i), true);
            }
        }
        addCardText("El panel flotante es opcional y requiere permiso de superposición. Las sugerencias no cambian los FPS ni modifican los juegos.");
    }

    private void renderGames() {
        addHeading("Biblioteca", "Aplicaciones de juego visibles para Android");
        List<GameItem> games = findGames();
        if (games.isEmpty()) {
            addCardText("No hay juegos detectados. Instala un juego y vuelve a abrir esta pantalla.");
            return;
        }
        for (GameItem game : games) {
            addGameCard(game, false);
        }
    }

    private void renderSettings() {
        addHeading("Panel de juego", "Burbuja opcional al abrir un juego desde aquí");
        Switch overlaySwitch = new Switch(this);
        overlaySwitch.setText("Activar burbuja flotante");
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
                if (!checked) {
                    stopService(new Intent(this, GameOverlayService.class));
                }
            }
        });
        addCardText("La burbuja muestra controles/sugerencias y se cierra con ×. Android la mantiene mientras el juego está abierto; ciérrala al terminar.");

        List<GameItem> games = findGames();
        addHeading("Caché de juegos", "Marca una o varias aplicaciones");
        if (games.isEmpty()) {
            addCardText("No se encontraron juegos para seleccionar.");
        } else {
            Button selectAll = button("Seleccionar todos");
            selectAll.setOnClickListener(v -> {
                Set<String> selected = new HashSet<>();
                for (GameItem game : games) selected.add(game.packageName);
                saveSelectedGames(selected);
                showDashboard("Ajustes");
            });
            page.addView(selectAll, buttonParams());
            for (GameItem game : games) {
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(game.label);
                checkBox.setTextColor(Color.WHITE);
                checkBox.setButtonTintList(android.content.res.ColorStateList.valueOf(0xFFA78BFA));
                checkBox.setChecked(selectedGames().contains(game.packageName));
                addInCard(checkBox);
                checkBox.setOnCheckedChangeListener((button, checked) -> {
                    Set<String> selected = selectedGames();
                    if (checked) selected.add(game.packageName);
                    else selected.remove(game.packageName);
                    saveSelectedGames(selected);
                });
            }

            Button openSelected = button("Gestionar caché de seleccionados");
            openSelected.setOnClickListener(v -> beginCacheManagement(games));
            page.addView(openSelected, buttonParams());
            addCardText("Android no permite que esta app borre la caché de otras apps. Se abrirán sus ajustes del sistema; confirma allí el borrado manualmente. Seleccionar todos no borra nada por sí solo.");
        }

        addHeading("Consejos", "Ajustes seguros, sin tocar los datos del juego");
        addCardText("Roblox: prueba gráficos bajos desde el menú del juego, cierra apps en segundo plano y usa una conexión estable. LEGO y Pokémon TCG Pocket: cierra otras apps y deja espacio libre. Ninguna app externa puede garantizar más FPS.");
    }

    private void addHero() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18), dp(20), dp(18), dp(18));
        hero.setBackground(round(0xFF292343, 22));
        TextView eyebrow = text("LISTO PARA JUGAR", 11, 0xFFD8B4FE, true);
        hero.addView(eyebrow);
        TextView heading = text("Tus juegos,\nen un solo lugar", 27, Color.WHITE, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = dp(8);
        hero.addView(heading, headingParams);
        TextView description = text("Abre tus juegos y consulta consejos sencillos para una partida más fluida.", 14, 0xFFC9C6D8, false);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(8);
        hero.addView(description, descriptionParams);
        page.addView(hero, cardParams());
    }

    private void addGameCard(GameItem game, boolean compact) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(15), dp(13));
        card.setBackground(round(0xFF1D1D2B, 18));

        TextView name = text(game.label, 17, Color.WHITE, true);
        card.addView(name);
        TextView category = text(game.recommendation, 12, 0xFFAAA9BA, false);
        LinearLayout.LayoutParams categoryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        categoryParams.topMargin = dp(4);
        card.addView(category, categoryParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = dp(10);
        card.addView(actions, actionsParams);
        Button launch = button("Jugar");
        actions.addView(launch, new LinearLayout.LayoutParams(0, dp(42), 1));
        launch.setOnClickListener(v -> launchGame(game));
        if (!compact) {
            Button tips = button("Consejos");
            LinearLayout.LayoutParams tipsParams = new LinearLayout.LayoutParams(0, dp(42), 1);
            tipsParams.setMargins(dp(8), 0, 0, 0);
            actions.addView(tips, tipsParams);
            tips.setOnClickListener(v -> showTips(game));
        }
        page.addView(card, cardParams());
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
                    games.add(new GameItem(packageName, label, recommendationFor(packageName, label)));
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

    private String recommendationFor(String packageName, String label) {
        String identity = (packageName + " " + label).toLowerCase(Locale.ROOT);
        if (identity.contains("roblox")) return "Roblox · gráficos bajos desde el juego";
        if (identity.contains("pokemon") || identity.contains("pokémon")) return "Pokémon · cierra apps en segundo plano";
        if (identity.contains("lego")) return "LEGO · libera espacio y cierra otras apps";
        return "Consejos básicos para jugar";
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
        }
        try {
            startActivity(launchIntent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No se pudo abrir " + game.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void showTips(GameItem game) {
        String identity = (game.packageName + " " + game.label).toLowerCase(Locale.ROOT);
        String tips;
        if (identity.contains("roblox")) {
            tips = "En Roblox, abre el menú durante una partida y baja el modo de gráficos. Cierra apps que no uses y comprueba la conexión. Esta app no puede modificar Roblox ni forzar más FPS.";
        } else if (identity.contains("pokemon") || identity.contains("pokémon")) {
            tips = "Cierra apps que no uses antes de jugar y conserva espacio libre en el teléfono. Esta app no cambia la tasa de FPS ni los archivos de Pokémon TCG Pocket.";
        } else if (identity.contains("lego")) {
            tips = "Cierra otras apps y deja almacenamiento libre. Las opciones gráficas disponibles dependen del propio juego y del teléfono.";
        } else {
            tips = "Cierra apps en segundo plano, usa una conexión estable y revisa las opciones gráficas disponibles dentro del juego.";
        }
        new AlertDialog.Builder(this)
                .setTitle(game.label + " · consejos")
                .setMessage(tips)
                .setPositiveButton("Entendido", null)
                .show();
    }

    private void beginCacheManagement(List<GameItem> games) {
        Set<String> selected = selectedGames();
        pendingCacheApps.clear();
        for (GameItem game : games) {
            if (selected.contains(game.packageName)) pendingCacheApps.add(game);
        }
        if (pendingCacheApps.isEmpty()) {
            Toast.makeText(this, "Selecciona al menos un juego.", Toast.LENGTH_SHORT).show();
            return;
        }
        cacheAppIndex = 0;
        openNextCacheSettings();
    }

    private void openNextCacheSettings() {
        if (cacheAppIndex >= pendingCacheApps.size()) {
            pendingCacheApps.clear();
            Toast.makeText(this, "Terminaste de revisar los ajustes seleccionados.", Toast.LENGTH_LONG).show();
            return;
        }
        GameItem game = pendingCacheApps.get(cacheAppIndex);
        Intent settingsIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + game.packageName));
        try {
            startActivityForResult(settingsIntent, REQUEST_CACHE_SETTINGS);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No se pudieron abrir los ajustes de " + game.label, Toast.LENGTH_SHORT).show();
            cacheAppIndex++;
            openNextCacheSettings();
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
        } else if (requestCode == REQUEST_CACHE_SETTINGS && cacheAppIndex < pendingCacheApps.size()) {
            cacheAppIndex++;
            if (cacheAppIndex < pendingCacheApps.size()) {
                GameItem nextGame = pendingCacheApps.get(cacheAppIndex);
                new AlertDialog.Builder(this)
                        .setTitle("Siguiente juego")
                        .setMessage("Cuando termines en los ajustes del sistema, puedes revisar " + nextGame.label + ". El borrado de caché siempre es manual.")
                        .setNegativeButton("Terminar", (dialog, which) -> pendingCacheApps.clear())
                        .setPositiveButton("Continuar", (dialog, which) -> openNextCacheSettings())
                        .show();
            } else {
                openNextCacheSettings();
            }
        }
    }

    private void addNavButton(LinearLayout nav, String label, String selectedTab) {
        Button button = button(label);
        button.setTextColor(label.equals(selectedTab) ? 0xFFD8B4FE : 0xFFAAA9BA);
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
        headingParams.topMargin = dp(15);
        page.addView(heading, headingParams);
        TextView details = text(subtitle, 13, 0xFFAAA9BA, false);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        detailsParams.topMargin = dp(4);
        detailsParams.bottomMargin = dp(10);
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

    private Button button(String label) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setBackground(round(0xFF493B77, 14));
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(0, 0, 0, dp(10));
        return params;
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

    private Set<String> selectedGames() {
        return new HashSet<>(preferences().getStringSet(KEY_SELECTED_GAMES, Collections.emptySet()));
    }

    private void saveSelectedGames(Set<String> selected) {
        preferences().edit().putStringSet(KEY_SELECTED_GAMES, new HashSet<>(selected)).apply();
    }

    private static class GameItem {
        final String packageName;
        final String label;
        final String recommendation;

        GameItem(String packageName, String label, String recommendation) {
            this.packageName = packageName;
            this.label = label;
            this.recommendation = recommendation;
        }
    }
}
