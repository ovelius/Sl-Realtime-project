package se.poochoo.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

public class SelectionUserDataSource {
    private SelectionUserDataDb selectionUserDataDb;
    private SQLiteDatabase database;

    public SelectionUserDataSource(Context context) {
        selectionUserDataDb = new SelectionUserDataDb(context);
    }

    public void open() {
        database = selectionUserDataDb.getWritableDatabase();
    }

    private DataSelector dataSelectorFromCursor(Cursor cursor) {
        return DataSelector.newBuilder()
            .setSid(cursor.getLong(0))
            .setResourceHash(cursor.getInt(1))
            .setMetro(cursor.getInt(2) == 1)
            .build();
    }

    private SelectionUserData fromCursor(Cursor cursor) {
        return SelectionUserData.newBuilder()
            .setDataSelector(dataSelectorFromCursor(cursor))
            .setSelectionType(SelectionType.valueOf(cursor.getInt(3)))
            .setMultiplier(cursor.getInt(4))
            .build();
    }

    private String whereClause(DataSelector selector) {
        if (!selector.hasSid()) {
            throw new RuntimeException("Invalid DataSelector");
        }
        StringBuilder builder = new StringBuilder(SelectionUserDataDb.SID_COLUMN);
        builder.append("=");
        builder.append(selector.getSid());
        if (selector.hasResourceHash()) {
            builder.append(" AND ");
            builder.append(SelectionUserDataDb.RESOURCE_COLUMN);
            builder.append("=");
            builder.append(selector.getResourceHash());
        }
        boolean metro = selector.hasMetro() && selector.getMetro();
        String metroWhere = metro ? "1" : "0";
        builder.append(" AND ");
        builder.append(SelectionUserDataDb.METRO_COLUMN);
        builder.append("=");
        builder.append(metroWhere);
        return builder.toString();
    }

    private int getCurrentMultiplier(DataSelector selector, SelectionType type) {
        String metroValue = selector.hasMetro() ? "1" : "0";
        Cursor cursor = database.rawQuery("SELECT multiplier, selectionType FROM " +SelectionUserDataDb.TABLE_NAME + " WHERE " +
                SelectionUserDataDb.SID_COLUMN + "= ? AND " +
                SelectionUserDataDb.RESOURCE_COLUMN + "= ? AND "+
                SelectionUserDataDb.METRO_COLUMN + "= ?;",
                new String[] {String.valueOf(selector.getSid()), String.valueOf(selector.getResourceHash()), metroValue });
        if (cursor.moveToFirst()) {
            SelectionType typeFromDb = SelectionType.valueOf(cursor.getInt(1));
            if (typeFromDb == type) {
              return cursor.getInt(0);
            }
        }
        return 0;
    }

    public int storeAction(DataSelector selector, SelectionType type) {
        int multiplier = getCurrentMultiplier(selector, type) + 1;
        String metroValue = selector.hasMetro() ? "1" : "0";
        database.execSQL("INSERT OR REPLACE INTO " + SelectionUserDataDb.TABLE_NAME + "(" +
                    SelectionUserDataDb.SID_COLUMN + "," +
                    SelectionUserDataDb.RESOURCE_COLUMN + "," +
                    SelectionUserDataDb.METRO_COLUMN + "," +
                    SelectionUserDataDb.SELECTION_COLUMN + "," +
                    SelectionUserDataDb.MULTIPLIER_COLUMN +
                    ") VALUES (?, ?, ?, ?, ?)",
                    new Object[] { selector.getSid(), selector.getResourceHash(), metroValue, type.getNumber(), multiplier});
        return multiplier;
    }

    public List<SelectionUserData> getAllStoredUserActions() {
        List<SelectionUserData> selectionDataList = new ArrayList<SelectionUserData>();

        // TODO: Make this nicer. null null null null... ?? Limit ?
        Cursor cursor = database.query(
                SelectionUserDataDb.TABLE_NAME, null, null, null, null, null, null);
        cursor.moveToFirst();
        while (!cursor.isAfterLast()) {
            selectionDataList.add(fromCursor(cursor));
            cursor.moveToNext();
        }
        cursor.close();
        return selectionDataList;
    }

    public void deleteAllData() {
         database.delete(SelectionUserDataDb.TABLE_NAME, null, null);
    }
}
