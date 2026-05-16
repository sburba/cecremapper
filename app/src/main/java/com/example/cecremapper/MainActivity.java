package com.example.cecremapper;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.provider.Settings;
import android.content.Intent;
import android.view.View;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);
        layout.setBackgroundColor(0xFF121212); // Dark theme

        TextView title = new TextView(this);
        title.setTextSize(32);
        title.setTextColor(0xFF00E5FF);
        title.setText("CEC REMAPPER DEBUG\n");
        layout.addView(title);

        TextView info = new TextView(this);
        info.setTextSize(18);
        info.setTextColor(0xFFFFFFFF);
        info.setText("1. Regular remote: Should trigger 'onKeyEvent' logs.\n" +
                    "2. CEC remote: Should trigger 'dumpsys' polling logs.\n" +
                    "3. If nothing happens, check permissions (DUMP, READ_LOGS).\n\n" +
                    "POLLING HISTORY:\n" +
                    "The app is currently polling 'hdmi_control' every 250ms " +
                    "looking for '44:0D' (Back/Exit).");
        layout.addView(info);
        
        setContentView(layout);
    }

}
