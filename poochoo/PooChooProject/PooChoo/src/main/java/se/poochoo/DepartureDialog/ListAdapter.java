package se.poochoo.DepartureDialog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;

import se.poochoo.R;

/**
 * Created by Theo on 2013-10-02.
 */

public class ListAdapter extends BaseAdapter {

    private ArrayList listData;

    private LayoutInflater layoutInflater;

    public ListAdapter(Context context, ArrayList listData) {
        this.listData = listData;
        layoutInflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return listData.size();
    }

    @Override
    public Object getItem(int position) {
        return listData.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = layoutInflater.inflate(R.layout.departure_dialog_row, null);
            holder = new ViewHolder();
            holder.dialogTimeTextView = (TextView) convertView.findViewById(R.id.dialogTimeText);
            holder.dialogMessageTextView = (TextView) convertView.findViewById(R.id.dialogMessageText);
            holder.dialogDebugTextView = (TextView) convertView.findViewById(R.id.dialogDebugText);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        ListViewRow listViewRow = (ListViewRow)listData.get(position);
        holder.dialogTimeTextView.setText(listViewRow.getdialogTimeTextString());
        holder.dialogMessageTextView.setText("By, " + listViewRow.getdialogMessageTextString());
        holder.dialogDebugTextView.setText(listViewRow.getdialogDebugTextString());


        return convertView;
    }

    static class ViewHolder {
        TextView dialogTimeTextView;
        TextView dialogMessageTextView;
        TextView dialogDebugTextView;
    }

}