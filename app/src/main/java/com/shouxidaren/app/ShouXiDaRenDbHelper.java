package com.shouxidaren.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 收息达人 原生 SQLite 数据库（shouxidaren.db）
 * 三张核心表：app_meta（偏好与年度目标）、holdings（持仓）、dividends（实际收息记录）
 */
public class ShouXiDaRenDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "shouxidaren.db";
    public static final int DB_VERSION = 3;

    public ShouXiDaRenDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS app_meta (" +
                "key TEXT PRIMARY KEY, " +
                "value TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS holdings (" +
                "id TEXT PRIMARY KEY, " +
                "sort_order INTEGER, " +
                "name TEXT, " +
                "code TEXT, " +
                "market TEXT, " +
                "shares REAL, " +
                "cost REAL, " +
                "price REAL, " +
                "annual_div_per_share REAL, " +
                "pay_months_json TEXT, " +
                "fx_rate REAL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS dividends (" +
                "id TEXT PRIMARY KEY, " +
                "sort_order INTEGER, " +
                "holding_id TEXT, " +
                "holding_name TEXT, " +
                "amount REAL, " +
                "date TEXT, " +
                "note TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS liabilities (" +
                "id TEXT PRIMARY KEY, " +
                "sort_order INTEGER, " +
                "name TEXT, " +
                "category TEXT, " +
                "principal REAL, " +
                "monthly_cost REAL, " +
                "pay_months_json TEXT, " +
                "note TEXT, " +
                "repay_years REAL DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS liabilities (" +
                    "id TEXT PRIMARY KEY, " +
                    "sort_order INTEGER, " +
                    "name TEXT, " +
                    "category TEXT, " +
                    "principal REAL, " +
                    "monthly_cost REAL, " +
                    "pay_months_json TEXT, " +
                    "note TEXT, " +
                    "repay_years REAL DEFAULT 0)");
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE liabilities ADD COLUMN repay_years REAL DEFAULT 0");
            } catch (Exception ignored) {}
        }
    }

    public synchronized void clearAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("app_meta", null, null);
            db.delete("holdings", null, null);
            db.delete("dividends", null, null);
            db.delete("liabilities", null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public synchronized boolean saveFullState(String json) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            JSONObject root = new JSONObject(json);
            db.beginTransaction();

            db.delete("app_meta", null, null);
            String[] metaKeys = {"tab", "annualGoal", "sortBy", "marketFilter", "activeMonthlyIncome", "monthlyInvest", "expectedYieldPct", "hkTaxEnabled"};
            for (String k : metaKeys) {
                if (root.has(k) && !root.isNull(k)) {
                    ContentValues cv = new ContentValues();
                    cv.put("key", k);
                    cv.put("value", String.valueOf(root.get(k)));
                    db.insertWithOnConflict("app_meta", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }

            if (root.has("holdings")) {
                JSONArray arr = root.getJSONArray("holdings");
                db.delete("holdings", null, null);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject h = arr.getJSONObject(i);
                    ContentValues cv = new ContentValues();
                    cv.put("id", h.optString("id"));
                    cv.put("sort_order", i);
                    cv.put("name", h.optString("name"));
                    cv.put("code", h.optString("code"));
                    cv.put("market", h.optString("market"));
                    cv.put("shares", h.optDouble("shares", 0));
                    cv.put("cost", h.optDouble("cost", 0));
                    cv.put("price", h.optDouble("price", 0));
                    cv.put("annual_div_per_share", h.optDouble("annualDivPerShare", 0));
                    cv.put("pay_months_json", h.has("payMonths") ? h.getJSONArray("payMonths").toString() : "[6,12]");
                    cv.put("fx_rate", h.optDouble("fxRate", 1));
                    db.insertWithOnConflict("holdings", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }

            if (root.has("dividends")) {
                JSONArray arr = root.getJSONArray("dividends");
                db.delete("dividends", null, null);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject d = arr.getJSONObject(i);
                    ContentValues cv = new ContentValues();
                    cv.put("id", d.optString("id"));
                    cv.put("sort_order", i);
                    cv.put("holding_id", d.optString("holdingId"));
                    cv.put("holding_name", d.optString("holdingName"));
                    cv.put("amount", d.optDouble("amount", 0));
                    cv.put("date", d.optString("date"));
                    cv.put("note", d.optString("note"));
                    db.insertWithOnConflict("dividends", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }

            if (root.has("liabilities")) {
                JSONArray arr = root.getJSONArray("liabilities");
                db.delete("liabilities", null, null);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject l = arr.getJSONObject(i);
                    ContentValues cv = new ContentValues();
                    cv.put("id", l.optString("id"));
                    cv.put("sort_order", i);
                    cv.put("name", l.optString("name"));
                    cv.put("category", l.optString("category"));
                    cv.put("principal", l.optDouble("principal", 0));
                    cv.put("monthly_cost", l.optDouble("monthlyCost", 0));
                    cv.put("pay_months_json", l.has("payMonths") ? l.getJSONArray("payMonths").toString() : "[1,2,3,4,5,6,7,8,9,10,11,12]");
                    cv.put("note", l.optString("note"));
                    cv.put("repay_years", l.optDouble("repayYears", 0));
                    db.insertWithOnConflict("liabilities", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }

            db.setTransactionSuccessful();
            return true;
        } catch (JSONException e) {
            return false;
        } finally {
            if (db.inTransaction()) db.endTransaction();
        }
    }

    public synchronized String loadFullState() {
        SQLiteDatabase db = getReadableDatabase();
        try {
            Cursor cCheck = db.rawQuery("SELECT COUNT(*) FROM app_meta", null);
            int count = 0;
            if (cCheck.moveToFirst()) count = cCheck.getInt(0);
            cCheck.close();
            if (count == 0) return "";

            JSONObject root = new JSONObject();

            Cursor cMeta = db.rawQuery("SELECT key, value FROM app_meta", null);
            while (cMeta.moveToNext()) {
                String k = cMeta.getString(0);
                String v = cMeta.getString(1);
                if ("annualGoal".equals(k) || "activeMonthlyIncome".equals(k) || "monthlyInvest".equals(k) || "expectedYieldPct".equals(k)) {
                    try { root.put(k, Double.parseDouble(v)); } catch (NumberFormatException ignored) { root.put(k, 12000); }
                } else if ("hkTaxEnabled".equals(k)) {
                    root.put(k, "true".equalsIgnoreCase(v));
                } else {
                    root.put(k, v);
                }
            }
            cMeta.close();

            JSONArray holdings = new JSONArray();
            Cursor cH = db.rawQuery("SELECT id, name, code, market, shares, cost, price, annual_div_per_share, pay_months_json, fx_rate FROM holdings ORDER BY sort_order ASC", null);
            while (cH.moveToNext()) {
                JSONObject h = new JSONObject();
                h.put("id", cH.getString(0));
                h.put("name", cH.getString(1));
                h.put("code", cH.getString(2));
                h.put("market", cH.getString(3));
                h.put("shares", cH.getDouble(4));
                h.put("cost", cH.getDouble(5));
                h.put("price", cH.getDouble(6));
                h.put("annualDivPerShare", cH.getDouble(7));
                h.put("payMonths", new JSONArray(cH.getString(8)));
                h.put("fxRate", cH.getDouble(9));
                holdings.put(h);
            }
            cH.close();
            root.put("holdings", holdings);

            JSONArray divs = new JSONArray();
            Cursor cD = db.rawQuery("SELECT id, holding_id, holding_name, amount, date, note FROM dividends ORDER BY sort_order ASC", null);
            while (cD.moveToNext()) {
                JSONObject d = new JSONObject();
                d.put("id", cD.getString(0));
                d.put("holdingId", cD.getString(1));
                d.put("holdingName", cD.getString(2));
                d.put("amount", cD.getDouble(3));
                d.put("date", cD.getString(4));
                d.put("note", cD.getString(5));
                divs.put(d);
            }
            cD.close();
            root.put("dividends", divs);

            JSONArray liabs = new JSONArray();
            Cursor cL = db.rawQuery("SELECT id, name, category, principal, monthly_cost, pay_months_json, note, repay_years FROM liabilities ORDER BY sort_order ASC", null);
            while (cL.moveToNext()) {
                JSONObject l = new JSONObject();
                l.put("id", cL.getString(0));
                l.put("name", cL.getString(1));
                l.put("category", cL.getString(2));
                l.put("principal", cL.getDouble(3));
                l.put("monthlyCost", cL.getDouble(4));
                l.put("payMonths", new JSONArray(cL.getString(5)));
                l.put("note", cL.getString(6));
                l.put("repayYears", cL.getDouble(7));
                liabs.put(l);
            }
            cL.close();
            root.put("liabilities", liabs);

            return root.toString();
        } catch (JSONException e) {
            return "";
        }
    }
}
