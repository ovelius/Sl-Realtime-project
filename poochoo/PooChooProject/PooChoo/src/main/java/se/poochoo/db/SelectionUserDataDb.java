package se.poochoo.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SelectionUserDataDb extends SQLiteOpenHelper {

    public static final String TABLE_NAME = "SelectionUserData";

    public static final String SID_COLUMN = "sid";
    public static final String RESOURCE_COLUMN = "resourceHash";
    public static final String METRO_COLUMN = "metro";
    public static final String SELECTION_COLUMN = "selectionType";
    public static final String MULTIPLIER_COLUMN = "multiplier";

    private static final String DATABASE_NAME = "SelectionUserDataDb";
    private static final int DATABASE_VERSION = 1;
    private static final String DATABASE_CREATE =
            "CREATE TABLE " + TABLE_NAME + " (" +
            SID_COLUMN + " INTEGER NOT NULL," + // Column 0
            RESOURCE_COLUMN + " INTEGER NOT NULL," + // Column 1
            METRO_COLUMN + " INTEGER DEFAULT 0," + // Column 2
            SELECTION_COLUMN + " INTEGER NOT NULL," + // Column 3
            MULTIPLIER_COLUMN + " INTEGER DEFAULT 1," + // Column 4
            "PRIMARY KEY (sid, resourceHash, metro));";

    public SelectionUserDataDb(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL(DATABASE_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        throw new RuntimeException("Database upgrade not implement clear app data... oops");
    }
}