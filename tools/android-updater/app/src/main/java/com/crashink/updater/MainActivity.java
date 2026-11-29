package com.crashink.updater;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.method.DigitsKeyListener;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AutoCompleteTextView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff101216;
    private static final int SURFACE = 0xff1c2028;
    private static final int BORDER = 0xff3b4351;
    private static final int TEXT = 0xfff1f4fa;
    private static final int MUTED = 0xffaab5c6;
    private static final int ACCENT = 0xff8abbff;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ArrayList<String> recent = new ArrayList<>();
    private AutoCompleteTextView address;
    private AddressAdapter addresses;
    private boolean busy;
    private boolean accessRequestInFlight;
    private boolean updateAfterAccess;
    private boolean initialAccessRequested;
    private Button update;
    private TextView status;
    private ProgressBar bar;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            accessRequestInFlight = state.getBoolean("accessRequestInFlight");
            updateAfterAccess = state.getBoolean("updateAfterAccess");
            initialAccessRequested = state.getBoolean("initialAccessRequested");
        }
        recent.addAll(AddressHistory.load(getPreferences(MODE_PRIVATE).getString("recent", "")));
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(0);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(32), dp(24), dp(24));
        layout.setFocusableInTouchMode(true);
        TextView title = label("crASHink Updater", 28, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        layout.addView(title);
        add(layout, label("Connect your phone and reader to the same Wi-Fi.", 15, MUTED), 10);
        add(layout, label("Reader IP address", 13, MUTED), 28);
        address = new AddressField();
        address.setId(R.id.reader_ip);
        address.setHint("192.168.1.51");
        address.setTextColor(TEXT);
        address.setHintTextColor(MUTED);
        address.setTextSize(20);
        address.setSingleLine(true);
        address.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        address.setKeyListener(DigitsKeyListener.getInstance("0123456789."));
        address.setRawInputType(android.text.InputType.TYPE_CLASS_PHONE);
        address.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        address.setSelectAllOnFocus(true);
        address.setPadding(dp(16), dp(12), dp(16), dp(12));
        address.setBackground(shape(SURFACE, BORDER));
        address.setCompoundDrawables(null, null, new Chevron(), null);
        address.setCompoundDrawablePadding(dp(12));
        address.setDropDownBackgroundDrawable(shape(SURFACE, BORDER));
        address.setDropDownVerticalOffset(dp(6));
        addresses = new AddressAdapter();
        addresses.replace(recent);
        address.setAdapter(addresses);
        if (!recent.isEmpty()) address.setText(recent.get(0), false);
        address.setOnFocusChangeListener((view, focused) -> { if (focused) showSavedAddresses(); });
        address.setOnClickListener(view -> showSavedAddresses());
        address.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            startUpdate();
            return true;
        });
        add(layout, address, 8);
        update = new Button(this);
        update.setId(R.id.update);
        update.setText("Update");
        update.setAllCaps(false);
        update.setTextSize(17);
        update.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        update.setTextColor(BACKGROUND);
        update.setBackgroundTintList(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{BORDER, ACCENT}));
        update.setOnClickListener(view -> startUpdate());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(56));
        buttonParams.topMargin = dp(20);
        layout.addView(update, buttonParams);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setId(R.id.progress);
        bar.setMax(100);
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        bar.setIndeterminateTintList(ColorStateList.valueOf(ACCENT));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(BORDER));
        bar.setVisibility(View.GONE);
        add(layout, bar, 24);
        status = label("On the reader, open Settings → System → Wi-Fi firmware update.", 14, MUTED);
        status.setId(R.id.status);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(layout, status, 16);
        scroll.addView(layout);
        setContentView(scroll);
        layout.requestFocus();
        layout.post(() -> {
            if (!initialAccessRequested && !canReadDownloads()) {
                initialAccessRequested = true;
                requestDownloads(false);
            }
        });
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private TextView label(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLineSpacing(dp(3), 1);
        return view;
    }
    private void add(LinearLayout layout, View view, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(margin);
        layout.addView(view, params);
    }
    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), stroke);
        return background;
    }
    private void showSavedAddresses() {
        if (busy || recent.isEmpty()) return;
        addresses.getFilter().filter("", count -> {
            if (count > 0 && address.hasFocus() && !busy) address.showDropDown();
        });
    }
    private void rememberAddress(String value) {
        AddressHistory.remember(recent, value);
        getPreferences(MODE_PRIVATE).edit().putString("recent", String.join(",", recent)).apply();
        addresses.replace(recent);
    }
    private boolean canReadDownloads() {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
    private void requestDownloads(boolean resumeUpdate) {
        if (accessRequestInFlight) return;
        updateAfterAccess = resumeUpdate;
        accessRequestInFlight = true;
        status.setText("Allow file access so the updater can read firmware in Downloads.");
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } catch (ActivityNotFoundException missing) {
                try { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
                catch (ActivityNotFoundException unavailable) {
                    accessRequestInFlight = false;
                    updateAfterAccess = false;
                    status.setText("Enable file access for crASHink Updater in Android Settings, then tap Update.");
                }
            }
        } else requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 2);
    }
    @Override protected void onResume() {
        super.onResume();
        if (accessRequestInFlight && Build.VERSION.SDK_INT >= 30) finishAccessRequest();
    }
    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 2) finishAccessRequest();
    }
    private void finishAccessRequest() {
        accessRequestInFlight = false;
        boolean resumeUpdate = updateAfterAccess;
        updateAfterAccess = false;
        if (!canReadDownloads()) {
            status.setText("Downloads access is needed. Tap Update to allow it.");
        } else if (resumeUpdate) startUpdate();
        else status.setText("Ready. Choose a saved IP or enter the address shown on your reader.");
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("accessRequestInFlight", accessRequestInFlight);
        state.putBoolean("updateAfterAccess", updateAfterAccess);
        state.putBoolean("initialAccessRequested", initialAccessRequested);
        super.onSaveInstanceState(state);
    }
    private void setBusy(boolean value) {
        busy = value;
        update.setEnabled(!value);
        address.setEnabled(!value);
        if (value) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    private void postUi(Runnable action) {
        runOnUiThread(() -> { if (!isFinishing() && !isDestroyed()) action.run(); });
    }
    private void startUpdate() {
        if (busy || accessRequestInFlight) return;
        String ip = AddressHistory.normalize(address.getText().toString());
        if (ip == null) {
            status.setText("Enter the IPv4 address shown on the X4 Pro.");
            address.requestFocus();
            return;
        }
        if (!canReadDownloads()) {
            requestDownloads(true);
            return;
        }
        URL target;
        try { target = new URL("http", ip, 8081, "/"); }
        catch (Exception invalid) { status.setText("Reader IP address is invalid."); return; }
        address.setText(ip, false);
        address.dismissDropDown();
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(address.getWindowToken(), 0);
        setBusy(true);
        bar.setVisibility(View.VISIBLE);
        bar.setIndeterminate(true);
        status.setText("Finding the latest signed firmware in Downloads…");
        executor.execute(() -> {
            try {
                File folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File[] files = folder.listFiles(file -> file.isFile() && file.getName().toLowerCase(Locale.ROOT)
                        .matches("crashink-.*-wifi-x4pro\\.bin"));
                File newest = null;
                if (files != null) {
                    for (File file : files) {
                        if (newest == null || file.lastModified() > newest.lastModified()
                                || (file.lastModified() == newest.lastModified()
                                    && file.getName().compareTo(newest.getName()) > 0)) newest = file;
                    }
                }
                if (newest == null) throw new IllegalStateException("No signed CrASHInk Wi-Fi firmware in Downloads.");
                File selected = newest;
                FirmwareClient.install(target, selected,
                        (stage, done, total, started) -> showProgress(selected.getName(), stage, done, total, started));
                postUi(() -> rememberAddress(ip));
            } catch (Exception error) {
                postUi(() -> {
                    bar.setIndeterminate(false);
                    status.setText(error.getMessage() == null ? "Update failed." : error.getMessage());
                });
            } finally {
                postUi(() -> {
                    setBusy(false);
                });
            }
        });
    }

    private void showProgress(String file, String stage, long done, long total, long started) {
        long elapsed = started <= 0 ? 0 : SystemClock.elapsedRealtime() - started;
        int percent = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
        String estimate = "";
        if (elapsed >= 1000 && done > 0 && done < total) {
            long seconds = Math.max(1, Math.round((total - done) * (elapsed / 1000.0) / done));
            estimate = seconds >= 60
                    ? String.format(Locale.ROOT, " · about %d min %02d sec left", seconds / 60, seconds % 60)
                    : String.format(Locale.ROOT, " · about %d sec left", seconds);
        }
        String details = total > 0 && started > 0 ? " " + percent + "%" + estimate : "";
        postUi(() -> {
            bar.setIndeterminate(total == 0);
            if (total > 0) bar.setProgress(percent);
            status.setText(file + "\n" + stage + details);
        });
    }

    private final class AddressField extends AutoCompleteTextView {
        AddressField() { super(MainActivity.this); }
        @Override public boolean enoughToFilter() { return true; }
    }
    private final class AddressAdapter extends BaseAdapter implements Filterable {
        private List<String> all = new ArrayList<>();
        private List<String> visible = new ArrayList<>();
        synchronized void replace(List<String> values) {
            all = new ArrayList<>(values);
            visible = new ArrayList<>(values);
            notifyDataSetChanged();
        }
        @Override public int getCount() { return visible.size(); }
        @Override public String getItem(int index) { return visible.get(index); }
        @Override public long getItemId(int index) { return index; }
        @Override public View getView(int index, View recycled, ViewGroup parent) {
            TextView row = recycled instanceof TextView ? (TextView) recycled : label("", 18, TEXT);
            row.setText(getItem(index));
            row.setPadding(dp(16), dp(16), dp(16), dp(16));
            StateListDrawable background = new StateListDrawable();
            background.addState(new int[]{android.R.attr.state_pressed}, shape(BORDER, BORDER));
            background.addState(new int[]{android.R.attr.state_selected}, shape(BORDER, BORDER));
            background.addState(new int[]{}, shape(SURFACE, SURFACE));
            row.setBackground(background);
            return row;
        }
        @Override public Filter getFilter() { return filter; }
        private final Filter filter = new Filter() {
            @Override protected FilterResults performFiltering(CharSequence query) {
                List<String> snapshot;
                synchronized (AddressAdapter.this) { snapshot = new ArrayList<>(all); }
                ArrayList<String> matches = AddressHistory.matching(snapshot, query);
                FilterResults result = new FilterResults();
                result.values = matches;
                result.count = matches.size();
                return result;
            }
            @Override protected void publishResults(CharSequence query, FilterResults result) {
                @SuppressWarnings("unchecked") List<String> matches = (List<String>) result.values;
                visible = matches;
                notifyDataSetChanged();
            }
            @Override public CharSequence convertResultToString(Object value) { return value.toString(); }
        };
    }
    private final class Chevron extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Chevron() {
            paint.setColor(MUTED);
            paint.setStrokeWidth(dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
            setBounds(0, 0, dp(20), dp(20));
        }
        @Override public void draw(Canvas canvas) {
            int x = getBounds().centerX(), y = getBounds().centerY();
            canvas.drawLine(x - dp(5), y - dp(2), x, y + dp(3), paint);
            canvas.drawLine(x, y + dp(3), x + dp(5), y - dp(2), paint);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter value) { paint.setColorFilter(value); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    @Override protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
