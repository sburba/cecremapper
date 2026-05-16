package com.example.cecremapper;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CecAccessibilityService extends AccessibilityService {
    private static final String TAG = "CecRemapperService";
    private volatile boolean isPolling = false;
    private long lastBackPressTime = 0;
    private static final long DOUBLE_PRESS_THRESHOLD = 600; // ms

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "Service Created");
        startCecPolling();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isPolling = false;
    }

    private void startCecPolling() {
        isPolling = true;
        startLogcatMonitor();
    }

    private void startLogcatMonitor() {
        new Thread(() -> {
            Log.i(TAG, "Starting Logcat Monitor (WindowManager handleComboKeys)...");
            try {
                // Read from main and system buffers where WindowManager logs usually live
                Process process = Runtime.getRuntime().exec(new String[]{"logcat", "-v", "brief", "-b", "main", "-b", "system"});
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                
                String line;
                // Pattern for: handleComboKeys keyCode: 4, keyAction: 1
                Pattern pattern = Pattern.compile("handleComboKeys keyCode: (\\d+), keyAction: (\\d+)");
                
                while (isPolling && (line = reader.readLine()) != null) {
                    // Skip our own logs to prevent infinite loop
                    if (line.contains(TAG)) {
                        continue;
                    }

                    if (line.contains("WindowManager") && line.contains("handleComboKeys")) {
                        Matcher matcher = pattern.matcher(line);
                        if (matcher.find()) {
                            try {
                                int keyCode = Integer.parseInt(matcher.group(1));
                                int keyAction = Integer.parseInt(matcher.group(2));
                                
                                // Reason with the parsed values:
                                // keyCode 4 = KEYCODE_BACK
                                // keyAction 1 = ACTION_UP (usually safer to trigger on UP)
                                if (keyCode == 4 && keyAction == 1) {
                                    long currentTime = System.currentTimeMillis();
                                    if (currentTime - lastBackPressTime < DOUBLE_PRESS_THRESHOLD) {
                                        Log.i(TAG, "Double back press detected! Launching Projectivy Launcher...");
                                        launchProjectivyLauncher();
                                        lastBackPressTime = 0; // Reset to avoid triple-press triggering twice
                                    } else {
                                        Log.i(TAG, "Successfully intercepted BACK key (UP action)");
                                        triggerBackAction();
                                        lastBackPressTime = currentTime;
                                    }
                                    
                                    // Small delay to prevent multiple detections of the same sequence
                                    Thread.sleep(300);
                                }
                            } catch (NumberFormatException e) {
                                Log.w(TAG, "Failed to parse codes from line: " + line);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Logcat monitor error: " + e.getMessage());
            }
        }).start();
    }

    private void launchProjectivyLauncher() {
        new Handler(Looper.getMainLooper()).post(() -> {
            // Logged already in startLogcatMonitor
            Intent intent = getPackageManager().getLaunchIntentForPackage("com.spocky.projengmenu");
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } else {
                Log.e(TAG, "Projectivy Launcher not found (com.spocky.projengmenu)");
            }
        });
    }

    private void triggerBackAction() {
        // Reserved for future action (e.g. performing Global Action Back if remapping is disabled)
    }

    @Override
    protected void onServiceConnected() {
        Log.i(TAG, "Service Connected");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used
    }

    @Override
    public void onInterrupt() {
        // Not used
    }
}
