package com.crashink.updater;

import android.content.Intent;
import android.os.Environment;
import android.content.Context;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Filterable;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implements;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Resetter;
import org.robolectric.shadows.ShadowEnvironment;
import org.robolectric.shadows.ShadowLooper;
import static org.robolectric.Shadows.shadowOf;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, shadows = MainActivityTest.StorageAccessShadow.class)
public final class MainActivityTest {
    // Robolectric has no mounted primary storage volume. Model only Android's
    // permission answer; the Activity's request/resume flow runs unchanged.
    @Implements(Environment.class)
    public static final class StorageAccessShadow extends ShadowEnvironment {
        static boolean allowed;
        @Implementation(minSdk = 30)
        protected static boolean isExternalStorageManager() { return allowed; }
        @Resetter public static void resetAccess() { allowed = false; ShadowEnvironment.reset(); }
    }
    private void setAccess(boolean allowed) { StorageAccessShadow.allowed = allowed; }
    private int buttons(View view) {
        int count = view instanceof Button ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) count += buttons(group.getChildAt(i));
        }
        return count;
    }
    @Test public void firstLaunchRequestsMissingAccessWithoutAnotherButton() {
        setAccess(false);
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            ShadowLooper.idleMainLooper();
            Intent intent = shadowOf(activity).getNextStartedActivity();
            assertNotNull(intent);
            assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, intent.getAction());
            assertEquals("package:com.crashink.updater", intent.getDataString());
            assertEquals(1, buttons(activity.findViewById(android.R.id.content)));
            controller.pause().resume();
            ShadowLooper.idleMainLooper();
            assertNull(shadowOf(activity).getNextStartedActivity());
            assertTrue(((TextView) activity.findViewById(R.id.status)).getText().toString().contains("Tap Update"));
        }
    }
    @Test public void existingAccessSkipsRequestAndUsesDarkSingleActionScreen() {
        setAccess(true);
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            ShadowLooper.idleMainLooper();
            assertNull(shadowOf(activity).getNextStartedActivity());
            assertEquals(1, buttons(activity.findViewById(android.R.id.content)));
            assertEquals(0xff101216, activity.getWindow().getStatusBarColor());
            assertEquals(0xfff1f4fa, ((TextView) activity.findViewById(R.id.reader_ip)).getCurrentTextColor());
            assertTrue(((AutoCompleteTextView) activity.findViewById(R.id.reader_ip)).enoughToFilter());
        }
    }
    @Test public void deniedAccessCanBeRetriedWithTheSameUpdateButton() {
        setAccess(false);
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            ShadowLooper.idleMainLooper();
            assertNotNull(shadowOf(activity).getNextStartedActivity());
            controller.pause().resume();
            ((TextView) activity.findViewById(R.id.reader_ip)).setText("192.168.1.51");
            activity.findViewById(R.id.update).performClick();
            assertNotNull(shadowOf(activity).getNextStartedActivity());
        }
    }
    @Test public void grantingInitialAccessReturnsReadyWithoutAnotherPrompt() {
        setAccess(false);
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            ShadowLooper.idleMainLooper();
            assertNotNull(shadowOf(activity).getNextStartedActivity());
            setAccess(true);
            controller.pause().resume();
            ShadowLooper.idleMainLooper();
            assertNull(shadowOf(activity).getNextStartedActivity());
            assertTrue(((TextView) activity.findViewById(R.id.status)).getText().toString().startsWith("Ready."));
            assertTrue(activity.findViewById(R.id.update).isEnabled());
        }
    }
    @Test public void existingAddressesAreRetainedAndDropdownFiltersPartialInput() throws Exception {
        setAccess(true);
        RuntimeEnvironment.getApplication().getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
                .edit().putString("recent", "192.168.1.51,192.168.1.70,10.0.0.51").commit();
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            AutoCompleteTextView field = controller.get().findViewById(R.id.reader_ip);
            assertEquals("192.168.1.51", field.getText().toString());
            ((Filterable) field.getAdapter()).getFilter().filter("70");
            for (int attempt = 0; attempt < 100 && field.getAdapter().getCount() != 1; attempt++) {
                Thread.sleep(10);
                ShadowLooper.idleMainLooper();
            }
            assertEquals(1, field.getAdapter().getCount());
            assertEquals("192.168.1.70", field.getAdapter().getItem(0));
            TextView row = (TextView) field.getAdapter().getView(0, null, (ViewGroup) field.getParent());
            assertEquals(0xfff1f4fa, row.getCurrentTextColor());
        }
    }
}
