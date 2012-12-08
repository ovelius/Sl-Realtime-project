package se.locutus.sl.realtidhem.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class ActionDatabaseHelper extends SQLiteOpenHelper {

  public static final String TABLE_COMMENTS = "actions";
  private static final String DATABASE_NAME = "actions.db";
  private static final int DATABASE_VERSION = 1;

  private static final String DATABASE_CREATE = "create table actions"
      + "( _id integer primary key autoincrement," 
      + " actionName text not null, "
      + " delay float not null, "
      + " updated float not null);";

  public ActionDatabaseHelper(Context context) {
    super(context, DATABASE_NAME, null, DATABASE_VERSION);
  }

  @Override
  public void onCreate(SQLiteDatabase database) {
    database.execSQL(DATABASE_CREATE);
  }

  @Override
  public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    Log.w(ActionDatabaseHelper.class.getName(),
        "Upgrading database from version " + oldVersion + " to "
            + newVersion + ", destroying all data");
    db.execSQL("DROP TABLE IF EXISTS " + TABLE_COMMENTS);
    onCreate(db);
  }

} 