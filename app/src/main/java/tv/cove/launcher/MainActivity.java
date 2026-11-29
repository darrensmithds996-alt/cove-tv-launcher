package tv.cove.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private static final String PREFERENCES = "cove_preferences";
    private static final String FAVORITES_KEY = "favorites";
    private static final int COLOR_BACKGROUND = Color.rgb(11, 17, 24);
    private static final int COLOR_CARD = Color.rgb(24, 34, 46);
    private static final int COLOR_CARD_FOCUSED = Color.rgb(28, 54, 72);
    private static final int COLOR_TEXT = Color.rgb(240, 245, 250);
    private static final int COLOR_MUTED = Color.rgb(157, 174, 191);
    private static final int COLOR_ACCENT = Color.rgb(114, 226, 194);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable clockUpdater = new Runnable() {
        @Override
        public void run() {
            if (clockView != null) {
                clockView.setText(new SimpleDateFormat(
                        "EEE, d MMM  |  h:mm a", Locale.getDefault()).format(new Date()));
                handler.postDelayed(this, 60_000);
            }
        }
    };

    private LinearLayout content;
    private TextView clockView;
    private Set<String> favorites;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        favorites = new HashSet<>(getPreferences(MODE_PRIVATE)
                .getStringSet(FAVORITES_KEY, Collections.emptySet()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderHome(null);
        handler.removeCallbacks(clockUpdater);
        handler.post(clockUpdater);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(clockUpdater);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(clockUpdater);
        super.onDestroy();
    }

    private void renderHome(String focusPackage) {
        List<AppEntry> apps = loadApps();
        Set<String> installedPackages = new HashSet<>();
        for (AppEntry app : apps) {
            installedPackages.add(app.packageName);
        }
        favorites.retainAll(installedPackages);
        saveFavorites();

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(COLOR_BACKGROUND);
        page.setPadding(dp(56), dp(28), dp(56), dp(24));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView profilesButton = text("Profiles", 14, COLOR_TEXT, true);
        profilesButton.setGravity(Gravity.CENTER);
        profilesButton.setPadding(dp(16), dp(10), dp(16), dp(10));
        profilesButton.setFocusable(true);
        profilesButton.setClickable(true);
        profilesButton.setContentDescription("Open Google TV to switch profiles");
        profilesButton.setBackground(cardBackground(false));
        profilesButton.setOnFocusChangeListener((view, hasFocus) ->
                view.setBackground(cardBackground(hasFocus)));
        profilesButton.setOnClickListener(view -> openGoogleTvHome());
        LinearLayout.LayoutParams profilesParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(42));
        profilesParams.rightMargin = dp(20);
        header.addView(profilesButton, profilesParams);

        TextView brand = new TextView(this);
        brand.setText("C O V E");
        brand.setTextColor(COLOR_ACCENT);
        brand.setTextSize(15);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        clockView = new TextView(this);
        clockView.setTextColor(COLOR_MUTED);
        clockView.setTextSize(14);
        header.addView(clockView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(header);

        TextView title = text("Your TV, your way", 34, COLOR_TEXT, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(34);
        page.addView(title, titleParams);

        TextView subtitle = text("A quieter home for the apps you actually use.", 16, COLOR_MUTED, false);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(8);
        page.addView(subtitle, subtitleParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        scrollParams.topMargin = dp(30);
        page.addView(scroll, scrollParams);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        List<AppEntry> pinnedApps = new ArrayList<>();
        for (AppEntry app : apps) {
            if (favorites.contains(app.packageName)) {
                pinnedApps.add(app);
            }
        }

        addSectionTitle("PINNED APPS", "Hold OK on an app to pin or unpin it.");
        if (pinnedApps.isEmpty()) {
            TextView empty = text("Your pinned apps will appear here.", 15, COLOR_MUTED, false);
            LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            emptyParams.topMargin = dp(10);
            content.addView(empty, emptyParams);
        } else {
            addHorizontalApps(pinnedApps, focusPackage);
        }

        addSectionTitle("ALL APPS", apps.isEmpty()
                ? "No TV apps were found on this device."
                : "Select an app to open it. Hold OK to pin it above.");
        addAppGrid(apps, focusPackage);

        setContentView(page);
    }

    private void openGoogleTvHome() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.setComponent(new ComponentName(
                "com.google.android.apps.tv.launcherx",
                "com.google.android.apps.tv.launcherx.home.HomeActivity"));
        try {
            startActivity(home);
        } catch (android.content.ActivityNotFoundException exception) {
            Toast.makeText(this, "Google TV profile switching is unavailable on this device.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void addSectionTitle(String title, String subtitle) {
        TextView heading = text(title, 14, COLOR_ACCENT, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = dp(8);
        content.addView(heading, headingParams);

        TextView helper = text(subtitle, 13, COLOR_MUTED, false);
        LinearLayout.LayoutParams helperParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        helperParams.topMargin = dp(5);
        helperParams.bottomMargin = dp(12);
        content.addView(helper, helperParams);
    }

    private void addHorizontalApps(List<AppEntry> apps, String focusPackage) {
        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (AppEntry app : apps) {
            row.addView(createAppCard(app, focusPackage), cardLayoutParams());
        }
        horizontal.addView(row);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(24);
        content.addView(horizontal, params);
    }

    private void addAppGrid(List<AppEntry> apps, String focusPackage) {
        if (apps.isEmpty()) {
            return;
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int screenWidthDp = Math.round(metrics.widthPixels / metrics.density);
        int columns = Math.max(3, (screenWidthDp - 112) / 210);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = null;
        int itemCount = 0;
        for (AppEntry app : apps) {
            if (itemCount % columns == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row);
            }
            row.addView(createAppCard(app, focusPackage), cardLayoutParams());
            itemCount++;
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        content.addView(grid, params);
    }

    private LinearLayout.LayoutParams cardLayoutParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(184), dp(142));
        params.setMargins(0, 0, dp(14), dp(14));
        return params;
    }

    private View createAppCard(AppEntry app, String focusPackage) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(12), dp(12), dp(12), dp(10));
        card.setFocusable(true);
        card.setClickable(true);
        card.setBackground(cardBackground(false));
        card.setContentDescription(app.label
                + (favorites.contains(app.packageName) ? ", pinned" : ""));
        card.setOnFocusChangeListener((view, hasFocus) ->
                view.setBackground(cardBackground(hasFocus)));
        card.setOnClickListener(view -> launchApp(app));
        card.setOnLongClickListener(view -> {
            toggleFavorite(app);
            return true;
        });
        card.setOnKeyListener((view, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_INFO)) {
                toggleFavorite(app);
                return true;
            }
            return false;
        });

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(icon, new LinearLayout.LayoutParams(dp(64), dp(64)));

        TextView label = text(app.label, 14, COLOR_TEXT, true);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(1);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = dp(10);
        card.addView(label, labelParams);

        if (app.packageName.equals(focusPackage)) {
            card.post(card::requestFocus);
        }
        return card;
    }

    private GradientDrawable cardBackground(boolean focused) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(focused ? COLOR_CARD_FOCUSED : COLOR_CARD);
        background.setCornerRadius(dp(18));
        background.setStroke(dp(focused ? 3 : 1),
                focused ? COLOR_ACCENT : Color.rgb(43, 58, 73));
        return background;
    }

    private List<AppEntry> loadApps() {
        TreeMap<String, AppEntry> appsByPackage = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        PackageManager packageManager = getPackageManager();

        addResolvedApps(packageManager, Intent.CATEGORY_LEANBACK_LAUNCHER, appsByPackage);
        addResolvedApps(packageManager, Intent.CATEGORY_LAUNCHER, appsByPackage);

        List<AppEntry> apps = new ArrayList<>(appsByPackage.values());
        Collator collator = Collator.getInstance();
        apps.sort((first, second) -> collator.compare(first.label, second.label));
        return apps;
    }

    private void addResolvedApps(
            PackageManager packageManager,
            String category,
            TreeMap<String, AppEntry> appsByPackage) {
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(category);
        List<ResolveInfo> activities = packageManager.queryIntentActivities(query, 0);

        for (ResolveInfo resolved : activities) {
            ActivityInfo activity = resolved.activityInfo;
            if (activity == null || activity.packageName.equals(getPackageName())
                    || appsByPackage.containsKey(activity.packageName)) {
                continue;
            }

            AppEntry app = new AppEntry();
            app.packageName = activity.packageName;
            app.label = resolved.loadLabel(packageManager).toString();
            app.icon = resolved.loadIcon(packageManager);
            app.component = new ComponentName(activity.packageName, activity.name);
            app.category = category;
            appsByPackage.put(app.packageName, app);
        }
    }

    private void launchApp(AppEntry app) {
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(app.category);
        launch.setComponent(app.component);
        try {
            startActivity(launch);
        } catch (android.content.ActivityNotFoundException exception) {
            Toast.makeText(this, "Couldn't open " + app.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleFavorite(AppEntry app) {
        String focusedPackage = app.packageName;
        boolean pinned;
        if (favorites.contains(app.packageName)) {
            favorites.remove(app.packageName);
            pinned = false;
        } else {
            favorites.add(app.packageName);
            pinned = true;
        }
        saveFavorites();
        Toast.makeText(this, pinned ? "Pinned " + app.label : "Unpinned " + app.label,
                Toast.LENGTH_SHORT).show();
        renderHome(focusedPackage);
    }

    private void saveFavorites() {
        SharedPreferences preferences = getPreferences(MODE_PRIVATE);
        preferences.edit().putStringSet(FAVORITES_KEY, new HashSet<>(favorites)).apply();
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class AppEntry {
        String packageName;
        String label;
        Drawable icon;
        ComponentName component;
        String category;
    }
}
