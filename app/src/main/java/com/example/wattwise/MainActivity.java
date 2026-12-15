package com.example.wattwise;

import android.content.Intent;
import android.os.Bundle;
import android.database.sqlite.SQLiteException;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MainActivity extends AppCompatActivity {

    private Spinner spinnerMonth;
    private EditText etUnits;
    private SeekBar seekBarRebate;
    private TextView tvRebate;
    private TextView tvTotalCharges;
    private TextView tvFinalCost;
    private Button btnCalculate;
    private Button btnSave;

    // Local database
    private DataHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom);

                    return insets;
                });

        // Initialize database
        dbHelper = new DataHelper(this);

        // Connect Java variables to XML components
        spinnerMonth = findViewById(R.id.spinnerMonth);
        etUnits = findViewById(R.id.etUnits);
        seekBarRebate = findViewById(R.id.seekBarRebate);
        tvRebate = findViewById(R.id.tvRebate);
        tvTotalCharges = findViewById(R.id.tvTotalCharges);
        tvFinalCost = findViewById(R.id.tvFinalCost);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnSave = findViewById(R.id.btnSave);

        // Month options for Spinner
        String[] months = {
                "Select Month",
                "January",
                "February",
                "March",
                "April",
                "May",
                "June",
                "July",
                "August",
                "September",
                "October",
                "November",
                "December"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                months
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerMonth.setAdapter(adapter);

        // Rebate slider
        seekBarRebate.setMax(5);

        seekBarRebate.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser) {

                        tvRebate.setText(progress + "%");
                    }

                    @Override
                    public void onStartTrackingTouch(
                            SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(
                            SeekBar seekBar) {
                    }
                });

        // Calculate without saving
        btnCalculate.setOnClickListener(
                v -> calculateBill(false));

        // Calculate and save to database
        btnSave.setOnClickListener(
                v -> calculateBill(true));

        // Open Bill History page
        Button btnHistory = findViewById(R.id.btnHistory);

        btnHistory.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    HistoryActivity.class
            );

            startActivity(intent);
        });


        // Open About Page
        Button btnAbout = findViewById(R.id.btnAbout);

            btnAbout.setOnClickListener(v -> {

                Intent intent = new Intent(
                        MainActivity.this,
                        AboutActivity.class
                );

                startActivity(intent);
        });

    }

    private void calculateBill(boolean saveToDatabase) {

        // Clear previous results
        tvTotalCharges.setText("RM 0.00");
        tvFinalCost.setText("RM 0.00");

        // Validate month selection
        if (spinnerMonth.getSelectedItemPosition() <= 0) {

            Toast.makeText(
                    this,
                    "Please select a billing month",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String month = spinnerMonth
                .getSelectedItem().toString();

        // Get electricity usage
        String input = etUnits.getText()
                .toString().trim();

        // Check if input is empty
        if (input.isEmpty()) {

            etUnits.setError(
                    "Please enter electricity usage");

            etUnits.requestFocus();
            return;
        }

        int units;

        // Prevent invalid number errors
        try {

            units = Integer.parseInt(input);

        } catch (NumberFormatException e) {

            etUnits.setError(
                    "Please enter a valid number");

            etUnits.requestFocus();
            return;
        }

        // Validate electricity usage range
        if (units < 1 || units > 1000) {

            etUnits.setError(
                    "Units must be between 1 and 1000");

            etUnits.requestFocus();
            return;
        }

        etUnits.setError(null);

        // Get current rebate percentage
        int rebate = seekBarRebate.getProgress();

        // Calculate total electricity charges
        BigDecimal totalCharges = calculateCharges(units);

        // Calculate final cost after rebate
        BigDecimal finalCost = totalCharges
                .multiply(BigDecimal.valueOf(100 - rebate))
                .movePointLeft(2);

        // Display calculation results
        tvTotalCharges.setText(
                formatMoney(totalCharges));

        tvFinalCost.setText(
                formatMoney(finalCost));

        // Save information into SQLite database
        if (saveToDatabase) {

            try {

                long result = dbHelper.insertBill(
                        month,
                        units,
                        rebate,
                        toCents(totalCharges),
                        toCents(finalCost)
                );

                if (result != -1) {

                    Toast.makeText(
                            this,
                            "Bill saved successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                } else {

                    Toast.makeText(
                            this,
                            "Failed to save bill",
                            Toast.LENGTH_SHORT
                    ).show();
                }

            } catch (SQLiteException e) {

                android.util.Log.e(
                        "WattWise",
                        "Database save failed",
                        e
                );

                Toast.makeText(
                        this,
                        "Database error. Unable to save bill.",
                        Toast.LENGTH_LONG
                ).show();
            }

        } else {

            Toast.makeText(
                    this,
                    "Calculation successful",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private BigDecimal calculateCharges(int units) {

        // Rates stored in thousandths of RM
        long total;

        if (units <= 200) {

            total = units * 218L;

        } else if (units <= 300) {

            total = (200 * 218L)
                    + ((units - 200) * 334L);

        } else if (units <= 600) {

            total = (200 * 218L)
                    + (100 * 334L)
                    + ((units - 300) * 516L);

        } else {

            total = (200 * 218L)
                    + (100 * 334L)
                    + (300 * 516L)
                    + ((units - 600) * 546L);
        }

        return BigDecimal.valueOf(total, 3);
    }

    // Convert RM to cents for database storage
    private long toCents(BigDecimal amount) {

        return amount
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact();
    }

    // Format monetary amount in RM
    private String formatMoney(BigDecimal amount) {

        return "RM " + amount
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    // Close database connection
    @Override
    protected void onDestroy() {

        if (dbHelper != null) {
            dbHelper.close();
        }

        super.onDestroy();
    }
}
