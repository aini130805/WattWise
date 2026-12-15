package com.example.wattwise;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class AboutActivity extends AppCompatActivity {

    private static final String GITHUB_URL = "https://github.com/aini130805/WattWise";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_about);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.aboutRoot), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom);

                    return insets;
                });

        Button btnGithub = findViewById(R.id.btnGithub);
        Button btnBackAbout = findViewById(R.id.btnBackAbout);

        // Open GitHub repository
        btnGithub.setOnClickListener(v -> {

            if (GITHUB_URL.isEmpty()) {

                Toast.makeText(
                        this,
                        "GitHub repository is not available yet.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            try {

                Intent intent = new Intent(Intent.ACTION_VIEW);

                intent.setData(Uri.parse(GITHUB_URL));

                startActivity(intent);

            } catch (Exception e) {

                Toast.makeText(
                        this,
                        "Unable to open website.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // Return to calculator
        btnBackAbout.setOnClickListener(v -> finish());
    }
}
