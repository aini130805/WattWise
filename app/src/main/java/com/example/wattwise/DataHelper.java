package com.example.wattwise;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DataHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "wattwise.db";
    private static final int DATABASE_VERSION = 1;

    public DataHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String sql = "CREATE TABLE bills ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "month TEXT NOT NULL, "
                + "units INTEGER NOT NULL, "
                + "rebate INTEGER NOT NULL, "
                + "total_charges_cents INTEGER NOT NULL, "
                + "final_cost_cents INTEGER NOT NULL"
                + ")";

        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion,
                          int newVersion) {
        // No migration required for version 1.
    }

    public long insertBill(String month,
                           int units,
                           int rebate,
                           long totalCharges,
                           long finalCost) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("month", month);
        values.put("units", units);
        values.put("rebate", rebate);
        values.put("total_charges_cents", totalCharges);
        values.put("final_cost_cents", finalCost);

        return db.insert("bills", null, values);
    }
}
