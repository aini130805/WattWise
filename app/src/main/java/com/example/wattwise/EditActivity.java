package com.example.wattwise;

import android.os.Bundle;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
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

public class EditActivity extends AppCompatActivity {

    private DataHelper dbHelper;

    private Spinner spinnerEditMonth;
    private EditText etEditUnits;
    private SeekBar seekBarEditRebate;
    private TextView tvEditRebate;

    private long billId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.editRoot), (v, insets) -> {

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

        // Connect Java to XML components
        spinnerEditMonth = findViewById(R.id.spinnerEditMonth);
        etEditUnits = findViewById(R.id.etEditUnits);
        seekBarEditRebate = findViewById(R.id.seekBarEditRebate);
        tvEditRebate = findViewById(R.id.tvEditRebate);

        Button btnUpdateBill = findViewById(R.id.btnUpdateBill);
        Button btnCancelEdit = findViewById(R.id.btnCancelEdit);

        // Receive selected bill ID
        billId = getIntent().getLongExtra("bill_id", -1);

        if (billId == -1) {
            Toast.makeText(this,
                    "Invalid bill record",
                    Toast.LENGTH_SHORT).show();

            finish();
            return;
        }

        // Month options
        String[] months = {
                "January", "February", "March",
                "April", "May", "June",
                "July", "August", "September",
                "October", "November", "December"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                months
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerEditMonth.setAdapter(adapter);

        // Rebate slider
        seekBarEditRebate.setMax(5);

        seekBarEditRebate.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser) {

                        tvEditRebate.setText(progress + "%");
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

        // Load existing bill information
        if (!loadBill(adapter)) {
            finish();
            return;
        }

        // Update button
        btnUpdateBill.setOnClickListener(v -> updateBill());

        // Cancel without changing database
        btnCancelEdit.setOnClickListener(v -> finish());
    }

    private boolean loadBill(ArrayAdapter<String> adapter) {

        try {

            SQLiteDatabase db = dbHelper.getReadableDatabase();

            String sql = "SELECT * FROM bills WHERE id = ?";

            String[] selectionArgs = {
                    String.valueOf(billId)
            };

            try (Cursor cursor =
                         db.rawQuery(sql, selectionArgs)) {

                if (cursor.moveToFirst()) {

                    String month = cursor.getString(
                            cursor.getColumnIndexOrThrow("month"));

                    int units = cursor.getInt(
                            cursor.getColumnIndexOrThrow("units"));

                    int rebate = cursor.getInt(
                            cursor.getColumnIndexOrThrow("rebate"));

                    // Display original values
                    int position = adapter.getPosition(month);

                    if (position < 0) {
                        Toast.makeText(this,
                                "Invalid saved month",
                                Toast.LENGTH_SHORT).show();

                        return false;
                    }

                    spinnerEditMonth.setSelection(position);

                    etEditUnits.setText(String.valueOf(units));

                    seekBarEditRebate.setProgress(rebate);

                    tvEditRebate.setText(rebate + "%");

                    return true;
                }
            }

            Toast.makeText(this,
                    "Bill record not found",
                    Toast.LENGTH_SHORT).show();

        } catch (SQLiteException e) {

            Toast.makeText(this,
                    "Unable to load bill",
                    Toast.LENGTH_SHORT).show();
        }

        return false;
    }

    private void updateBill() {

        String month = spinnerEditMonth
                .getSelectedItem().toString();

        String input = etEditUnits.getText()
                .toString().trim();

        // Validate electricity usage
        if (input.isEmpty()) {
            etEditUnits.setError(
                    "Please enter electricity usage");

            etEditUnits.requestFocus();
            return;
        }

        int units;

        try {
            units = Integer.parseInt(input);

        } catch (NumberFormatException e) {

            etEditUnits.setError(
                    "Please enter a valid number");

            return;
        }

        if (units < 1 || units > 1000) {

            etEditUnits.setError(
                    "Units must be between 1 and 1000");

            etEditUnits.requestFocus();
            return;
        }

        etEditUnits.setError(null);

        int rebate = seekBarEditRebate.getProgress();

        // Recalculate electricity bill
        BigDecimal totalCharges = calculateCharges(units);

        BigDecimal finalCost = totalCharges
                .multiply(BigDecimal.valueOf(100 - rebate))
                .movePointLeft(2);

        // Update the existing record
        try {

            SQLiteDatabase db =
                    dbHelper.getWritableDatabase();

            ContentValues values = new ContentValues();

            values.put("month", month);
            values.put("units", units);
            values.put("rebate", rebate);

            values.put("total_charges_cents",
                    toCents(totalCharges));

            values.put("final_cost_cents",
                    toCents(finalCost));

            int result = db.update(
                    "bills",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(billId)}
            );

            if (result > 0) {

                Toast.makeText(this,
                        "Bill updated successfully!",
                        Toast.LENGTH_SHORT).show();

                finish();

            } else {

                Toast.makeText(this,
                        "Failed to update bill",
                        Toast.LENGTH_SHORT).show();
            }

        } catch (SQLiteException e) {

            Toast.makeText(this,
                    "Database error. Unable to update bill.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private BigDecimal calculateCharges(int units) {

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

    private long toCents(BigDecimal amount) {

        return amount
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact();
    }

    @Override
    protected void onDestroy() {

        if (dbHelper != null) {
            dbHelper.close();
        }

        super.onDestroy();
    }
}
