package com.example.wattwise;

import android.content.Intent;
import android.os.Bundle;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;

public class HistoryActivity extends AppCompatActivity {

    private DataHelper dbHelper;
    private ListView listViewBills;
    private TextView tvEmpty;

    private final ArrayList<HashMap<String, String>> billList =
            new ArrayList<>();

    private final ArrayList<Long> billIds =
            new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.historyRoot), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom);

                    return insets;
                });

        // Connect to SQLite database
        dbHelper = new DataHelper(this);

        // Connect Java to XML components
        listViewBills = findViewById(R.id.listViewBills);
        tvEmpty = findViewById(R.id.tvEmpty);

        Button btnBack = findViewById(R.id.btnBack);

        // Display message when list is empty
        listViewBills.setEmptyView(tvEmpty);


        // Open selected bill details
        listViewBills.setOnItemClickListener(
                (parent, view, position, id) -> {

                    long selectedBillId = billIds.get(position);

                    Intent intent = new Intent(
                            HistoryActivity.this,
                            DetailActivity.class
                    );

                    intent.putExtra("bill_id", selectedBillId);

                    startActivity(intent);
                });


        // Return to calculator page
        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Refresh the saved bills
        loadBills();
    }

    private void loadBills() {

        billList.clear();
        billIds.clear();

        try {

            SQLiteDatabase db =
                    dbHelper.getReadableDatabase();

            // Retrieve bills in calendar month order
            String sql = "SELECT id, month, final_cost_cents "
                    + "FROM bills ORDER BY CASE month "
                    + "WHEN 'January' THEN 1 "
                    + "WHEN 'February' THEN 2 "
                    + "WHEN 'March' THEN 3 "
                    + "WHEN 'April' THEN 4 "
                    + "WHEN 'May' THEN 5 "
                    + "WHEN 'June' THEN 6 "
                    + "WHEN 'July' THEN 7 "
                    + "WHEN 'August' THEN 8 "
                    + "WHEN 'September' THEN 9 "
                    + "WHEN 'October' THEN 10 "
                    + "WHEN 'November' THEN 11 "
                    + "WHEN 'December' THEN 12 "
                    + "ELSE 13 END, id DESC";

            try (Cursor cursor = db.rawQuery(sql, null)) {

                while (cursor.moveToNext()) {

                    long id = cursor.getLong(
                            cursor.getColumnIndexOrThrow("id"));

                    String month = cursor.getString(
                            cursor.getColumnIndexOrThrow("month"));

                    long finalCost = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                    "final_cost_cents"));

                    // Convert sen back to RM
                    String formattedCost = "RM "
                            + BigDecimal.valueOf(finalCost, 2)
                            .toPlainString();

                    HashMap<String, String> bill =
                            new HashMap<>();

                    bill.put("month", month);
                    bill.put("cost", formattedCost);

                    billList.add(bill);
                    billIds.add(id);
                }
            }

        } catch (SQLiteException e) {

            android.util.Log.e(
                    "WattWise",
                    "Unable to load bills",
                    e
            );

            Toast.makeText(
                    this,
                    "Unable to load saved bills",
                    Toast.LENGTH_LONG
            ).show();
        }

        // Connect database records to ListView
        SimpleAdapter adapter = new SimpleAdapter(
                this,
                billList,
                R.layout.item_bill,
                new String[]{"month", "cost"},
                new int[]{
                        R.id.tvItemMonth,
                        R.id.tvItemCost
                }
        );

        listViewBills.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {

        if (dbHelper != null) {
            dbHelper.close();
        }

        super.onDestroy();
    }
}
