package com.example.wattwise;

import android.content.Intent;
import android.os.Bundle;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.math.BigDecimal;

public class DetailActivity extends AppCompatActivity {

    private DataHelper dbHelper;

    private TextView tvSummaryMonth;
    private TextView tvDetailMonth;
    private TextView tvDetailUnits;
    private TextView tvDetailTotal;
    private TextView tvDetailRebate;
    private TextView tvDetailFinalCost;

    private long billId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_detail);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.detailRoot), (v, insets) -> {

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
        tvSummaryMonth = findViewById(R.id.tvSummaryMonth);
        tvDetailMonth = findViewById(R.id.tvDetailMonth);
        tvDetailUnits = findViewById(R.id.tvDetailUnits);
        tvDetailTotal = findViewById(R.id.tvDetailTotal);
        tvDetailRebate = findViewById(R.id.tvDetailRebate);
        tvDetailFinalCost = findViewById(R.id.tvDetailFinalCost);

        Button btnBackHistory = findViewById(R.id.btnBackHistory);
        Button btnEditBill = findViewById(R.id.btnEditBill);
        Button btnDeleteBill = findViewById(R.id.btnDeleteBill);

        // Receive selected bill ID
        billId = getIntent().getLongExtra("bill_id", -1);

        if (billId == -1) {

            Toast.makeText(this,
                    "Invalid bill record",
                    Toast.LENGTH_SHORT).show();

            finish();
            return;
        }

        // Back to History button
        btnBackHistory.setOnClickListener(v -> finish());

        // Edit Bill button
        btnEditBill.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DetailActivity.this,
                    EditActivity.class
            );

            intent.putExtra("bill_id", billId);

            startActivity(intent);
        });

        // Delete Bill button
            btnDeleteBill.setOnClickListener(v -> {
            showDeleteDialog();
            });

    }

    @Override
    protected void onResume() {
        super.onResume();

        if (billId != -1) {
            loadBillDetails();
        }
    }

    // Retrieve saved bill information
    private void loadBillDetails() {

        try {

            SQLiteDatabase db =
                    dbHelper.getReadableDatabase();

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

                    long totalCharges = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                    "total_charges_cents"));

                    long finalCost = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                    "final_cost_cents"));

                    // Display bill information
                    tvSummaryMonth.setText(month);

                    tvDetailMonth.setText(
                            "Billing Month: " + month);

                    tvDetailUnits.setText(
                            "Electricity Usage: " + units + " kWh");

                    tvDetailTotal.setText(
                            "Total Charges: " + formatMoney(totalCharges));

                    tvDetailRebate.setText(
                            "Rebate: " + rebate + "%");

                    tvDetailFinalCost.setText(
                            formatMoney(finalCost));

                } else {

                    Toast.makeText(this,
                            "Bill record not found",
                            Toast.LENGTH_SHORT).show();

                    finish();
                }
            }

        } catch (SQLiteException e) {

            android.util.Log.e(
                    "WattWise",
                    "Unable to load bill details",
                    e
            );

            Toast.makeText(this,
                    "Unable to load bill details",
                    Toast.LENGTH_LONG).show();

            finish();
        }
    }

    // Display delete confirmation dialog
    private void showDeleteDialog() {

        AlertDialog.Builder builder =
                new AlertDialog.Builder(DetailActivity.this);

        builder.setTitle("Delete Bill?");

        builder.setMessage(
                "Are you sure you want to delete this bill? "
                        + "This action cannot be undone."
        );

        builder.setPositiveButton("Delete",
                (dialog, which) -> deleteBill());

        builder.setNegativeButton("Cancel",
                (dialog, which) -> dialog.dismiss());

        builder.show();
    }

    // Delete selected bill from SQLite
    private void deleteBill() {

        try {

            SQLiteDatabase db =
                    dbHelper.getWritableDatabase();

            int result = db.delete(
                    "bills",
                    "id = ?",
                    new String[]{String.valueOf(billId)}
            );

            if (result > 0) {

                Toast.makeText(this,
                        "Bill deleted successfully!",
                        Toast.LENGTH_SHORT).show();

                finish();

            } else {

                Toast.makeText(this,
                        "Failed to delete bill",
                        Toast.LENGTH_SHORT).show();
            }

        } catch (SQLiteException e) {

            android.util.Log.e(
                    "WattWise",
                    "Unable to delete bill",
                    e
            );

            Toast.makeText(this,
                    "Database error. Unable to delete bill.",
                    Toast.LENGTH_LONG).show();
        }
    }

    // Convert sen back to RM
    private String formatMoney(long cents) {

        return "RM " + BigDecimal
                .valueOf(cents, 2)
                .toPlainString();
    }

    @Override
    protected void onDestroy() {

        if (dbHelper != null) {
            dbHelper.close();
        }

        super.onDestroy();
    }
}
