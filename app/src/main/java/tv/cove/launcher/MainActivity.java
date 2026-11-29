package tv.cove.launcher;

import android.app.Activity;
import android.app.AlertDialog;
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
import android.net.Uri;
import android.os.Bundle;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private static final String PREFERENCES = "cove_preferences";
    private static final String FAVORITES_KEY = "favorites";
    private static final String FAVORITES_ORDER_KEY = "favorites_order";
    private static final String ALL_APPS_ORDER_KEY = "all_apps_order";
    private static final String PROFILE_PICKER_ACTION =
            "com.google.android.gms.account.ProfilePickerDelegation";
    private static final String GOOGLE_TV_PACKAGE = "com.google.android.apps.tv.launcherx";
    private static final int COLOR_BACKGROUND = Color.rgb(11, 17, 24);
    private static final int COLOR_CARD = Color.rgb(24, 34, 46);
    private static final int COLOR_CARD_FOCUSED = Color.rgb(28, 54, 72);
    private static final int COLOR_TEXT = Color.rgb(240, 245, 250);
    private static final int COLOR_MUTED = Color.rgb(157, 174, 191);
    private static final int COLOR_ACCENT = Color.rgb(114, 226, 194);

    private LinearLayout content;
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
    }

    private void renderHome(String focusPackage) {
        List<AppEntry> apps = loadApps();
        Set<String> installedPackages = new HashSet<>();
        for (AppEntry app : apps) {
            installedPackages.add(app.packageName);
        }
        favorites.retainAll(installedPackages);
        saveFavorites();
        applySavedOrder(apps, ALL_APPS_ORDER_KEY);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(COLOR_BACKGROUND);
        page.setPadding(dp(48), dp(24), dp(48), dp(24));

        TextView profilesButton = text("Profiles", 14, COLOR_TEXT, true);
        profilesButton.setGravity(Gravity.CENTER);
        profilesButton.setPadding(dp(16), dp(10), dp(16), dp(10));
        profilesButton.setFocusable(true);
        profilesButton.setClickable(true);
        profilesButton.setContentDescription("Open profile selector");
        profilesButton.setBackground(cardBackground(false));
        profilesButton.setOnFocusChangeListener((view, hasFocus) ->
                view.setBackground(cardBackground(hasFocus)));
        profilesButton.setOnClickListener(view -> openProfilePicker());
        LinearLayout.LayoutParams profilesParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(42));
        page.addView(profilesButton, profilesParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        scrollParams.topMargin = dp(20);
        page.addView(scroll, scrollParams);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        List<AppEntry> favoriteApps = new ArrayList<>();
        for (AppEntry app : apps) {
            if (favorites.contains(app.packageName)) {
                favoriteApps.add(app);
            }
        }
        String favoriteFocus = focusPackage != null && favorites.contains(focusPackage)
                ? focusPackage : null;
        if (!favoriteApps.isEmpty()) {
            addSectionTitle("FAVORITES");
            applySavedOrder(favoriteApps, FAVORITES_ORDER_KEY);
            addHorizontalApps(favoriteApps, favoriteFocus);
        }

        addSectionTitle("ALL APPS");
        if (apps.isEmpty()) {
            TextView empty = text("No apps found.", 15, COLOR_MUTED, false);
            content.addView(empty);
        } else {
            addAppGrid(apps, favoriteFocus == null ? focusPackage : null);
        }

        setContentView(page);
    }

    private void openProfilePicker() {
        Intent picker = new Intent(PROFILE_PICKER_ACTION);
        picker.setComponent(new ComponentName(
                GOOGLE_TV_PACKAGE,
                GOOGLE_TV_PACKAGE + ".profile.chooser.ProfileChooserActivity"));
        try {
            startActivity(picker);
        } catch (android.content.ActivityNotFoundException exception) {
            Toast.makeText(this, "The profile selector is unavailable on this device.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void addSectionTitle(String title) {
        TextView heading = text(title, 14, COLOR_ACCENT, true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        params.bottomMargin = dp(12);
        content.addView(heading, params);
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
        params.bottomMargin = dp(20);
        content.addView(horizontal, params);
    }

    private void addAppGrid(List<AppEntry> apps, String focusPackage) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int screenWidthDp = Math.round(metrics.widthPixels / metrics.density);
        int columns = Math.max(3, (screenWidthDp - 96) / 210);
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

        content.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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
                + (favorites.contains(app.packageName) ? ", favorite" : ""));
        card.setOnFocusChangeListener((view, hasFocus) ->
                view.setBackground(cardBackground(hasFocus)));
        card.setOnClickListener(view -> launchApp(app));
        boolean[] selectKeyDown = {false};
        boolean[] menuOpenedFromKey = {false};
        card.setOnLongClickListener(view -> {
            if (!menuOpenedFromKey[0]) {
                menuOpenedFromKey[0] = selectKeyDown[0];
                showAppMenu(app);
            }
            return true;
        });

        card.setOnKeyListener((view, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_INFO) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    showAppMenu(app);
                    return true;
                }
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    selectKeyDown[0] = true;
                    if (event.isLongPress() || event.getRepeatCount() > 0) {
                        if (!menuOpenedFromKey[0]) {
                            menuOpenedFromKey[0] = true;
                            showAppMenu(app);
                        }
                        return true;
                    }
                } else if (event.getAction() == KeyEvent.ACTION_UP) {
                    boolean menuWasOpened = menuOpenedFromKey[0];
                    selectKeyDown[0] = false;
                    menuOpenedFromKey[0] = false;
                    return menuWasOpened;
                }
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

    private void showAppMenu(AppEntry app) {
        List<String> options = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        addMenuOption(options, actions, "Open", () -> launchApp(app));
        addMenuOption(options, actions,
                favorites.contains(app.packageName)
                        ? "Remove from Favorites" : "Add to Favorites",
                () -> toggleFavorite(app));
        addMenuOption(options, actions, "Move to top of All Apps",
                () -> movePackageTo(app, ALL_APPS_ORDER_KEY, true));
        addMenuOption(options, actions, "Move earlier in All Apps",
                () -> movePackage(app, ALL_APPS_ORDER_KEY, -1));
        addMenuOption(options, actions, "Move later in All Apps",
                () -> movePackage(app, ALL_APPS_ORDER_KEY, 1));
        addMenuOption(options, actions, "Move to bottom of All Apps",
                () -> movePackageTo(app, ALL_APPS_ORDER_KEY, false));
        if (favorites.contains(app.packageName)) {
            addMenuOption(options, actions, "Move to top of Favorites",
                    () -> movePackageTo(app, FAVORITES_ORDER_KEY, true));
            addMenuOption(options, actions, "Move earlier in Favorites",
                    () -> movePackage(app, FAVORITES_ORDER_KEY, -1));
            addMenuOption(options, actions, "Move later in Favorites",
                    () -> movePackage(app, FAVORITES_ORDER_KEY, 1));
            addMenuOption(options, actions, "Move to bottom of Favorites",
                    () -> movePackageTo(app, FAVORITES_ORDER_KEY, false));
        }
        addMenuOption(options, actions, "App info", () -> openAppInfo(app));

        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setItems(options.toArray(new String[0]),
                        (dialog, which) -> actions.get(which).run())
                .setNegativeButton("Close", null)
                .show();
    }

    private void addMenuOption(
            List<String> options, List<Runnable> actions, String label, Runnable action) {
        options.add(label);
        actions.add(action);
    }

    private void movePackage(AppEntry app, String orderKey, int direction) {
        List<String> order = getPackageOrder(orderKey);
        int current = order.indexOf(app.packageName);
        int target = current + direction;
        if (current < 0 || target < 0 || target >= order.size()) {
            return;
        }
        Collections.swap(order, current, target);
        savePackageOrder(orderKey, order);
        renderHome(app.packageName);
    }

    private void movePackageTo(AppEntry app, String orderKey, boolean first) {
        List<String> order = getPackageOrder(orderKey);
        int current = order.indexOf(app.packageName);
        if (current < 0 || order.size() < 2) {
            return;
        }
        order.remove(current);
        order.add(first ? 0 : order.size(), app.packageName);
        savePackageOrder(orderKey, order);
        renderHome(app.packageName);
    }

    private List<String> getPackageOrder(String orderKey) {
        List<AppEntry> apps = loadApps();
        applySavedOrder(apps, ALL_APPS_ORDER_KEY);
        if (FAVORITES_ORDER_KEY.equals(orderKey)) {
            List<AppEntry> favoriteApps = new ArrayList<>();
            for (AppEntry app : apps) {
                if (favorites.contains(app.packageName)) {
                    favoriteApps.add(app);
                }
            }
            applySavedOrder(favoriteApps, FAVORITES_ORDER_KEY);
            apps = favoriteApps;
        }

        List<String> order = new ArrayList<>();
        for (AppEntry app : apps) {
            order.add(app.packageName);
        }
        return order;
    }

    private void applySavedOrder(List<AppEntry> apps, String orderKey) {
        List<String> savedOrder = readPackageOrder(orderKey);
        TreeMap<String, AppEntry> remaining = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (AppEntry app : apps) {
            remaining.put(app.packageName, app);
        }

        List<AppEntry> ordered = new ArrayList<>();
        List<String> normalizedOrder = new ArrayList<>();
        for (String packageName : savedOrder) {
            AppEntry app = remaining.remove(packageName);
            if (app != null) {
                ordered.add(app);
                normalizedOrder.add(packageName);
            }
        }
        for (AppEntry app : apps) {
            if (remaining.remove(app.packageName) != null) {
                ordered.add(app);
                normalizedOrder.add(app.packageName);
            }
        }
        apps.clear();
        apps.addAll(ordered);
        savePackageOrder(orderKey, normalizedOrder);
    }

    private List<String> readPackageOrder(String orderKey) {
        String serialized = getPreferences(MODE_PRIVATE).getString(orderKey, "");
        if (serialized.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(serialized.split("\\|")));
    }

    private void savePackageOrder(String orderKey, List<String> packageNames) {
        SharedPreferences.Editor editor = getPreferences(MODE_PRIVATE).edit();
        if (packageNames.isEmpty()) {
            editor.remove(orderKey);
        } else {
            editor.putString(orderKey, String.join("|", packageNames));
        }
        editor.apply();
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

    private void openAppInfo(AppEntry app) {
        Intent appInfo = new Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + app.packageName));
        try {
            startActivity(appInfo);
        } catch (android.content.ActivityNotFoundException exception) {
            Toast.makeText(this, "App info is unavailable for " + app.label,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleFavorite(AppEntry app) {
        List<String> favoriteOrder = readPackageOrder(FAVORITES_ORDER_KEY);
        if (favorites.remove(app.packageName)) {
            favoriteOrder.remove(app.packageName);
        } else {
            favorites.add(app.packageName);
            if (!favoriteOrder.contains(app.packageName)) {
                favoriteOrder.add(app.packageName);
            }
        }
        saveFavorites();
        savePackageOrder(FAVORITES_ORDER_KEY, favoriteOrder);
        renderHome(app.packageName);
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
