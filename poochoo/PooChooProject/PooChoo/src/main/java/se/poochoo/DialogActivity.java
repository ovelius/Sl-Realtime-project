package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.LayoutInflater;

import com.google.protobuf.InvalidProtocolBufferException;

import java.util.ArrayList;

import se.poochoo.DepartureDialog.ListAdapter;
import se.poochoo.DepartureDialog.ListViewRow;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.DataSelector;
/**
 * Created by Theo on 2013-09-18.
 */
public class DialogActivity extends Activity {

    public static final String SMART_LIST_DATA_EXTRA = "listData";
    private SelectionUserDataSource selectedData;
    private Messages.SmartListData listData;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.departure_dialog);
        selectedData = new SelectionUserDataSource(DialogActivity.this);
        selectedData.open();
        Intent dialogintent = getIntent();
        try {
            listData = Messages.SmartListData.parseFrom(dialogintent.getByteArrayExtra(SMART_LIST_DATA_EXTRA));
        } catch (InvalidProtocolBufferException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
        Messages.ListItem listItem = listData.getDisplayItem();

        LayoutInflater departureDialogTitleInflater = this.getLayoutInflater();
        final View dialog_title = departureDialogTitleInflater.inflate(R.layout.departure_dialog_header, null);
        ImageView departureDialogHeaderTypeImageView = (ImageView) dialog_title.findViewById(R.id.departureDialogHeaderTypeImageView);
        TextView departureDialogHeaderTextView = (TextView) dialog_title.findViewById(R.id.departureDialogHeaderTextView);

        // Configure our star checkbox.
        boolean isPromoted = selectedData.isPromoted(listData.getSelector());
        int checkBoxDrawable = isPromoted ? R.drawable.rating_important : R.drawable.rating_not_important;
        final CheckBox starDepartureCheckBox = (CheckBox) dialog_title.findViewById(R.id.starDepartureCheckBox);
        starDepartureCheckBox.setButtonDrawable(checkBoxDrawable);

        starDepartureCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (b) {
                    selectedData.storeAction(listData.getSelector(), SelectionUserDataSource.SelectionType.PROMOTE);
                } else {
                    selectedData.deleteAction(listData.getSelector());
                }
                int checkBoxDrawable = b ? R.drawable.rating_important : R.drawable.rating_not_important;
                starDepartureCheckBox.setButtonDrawable(checkBoxDrawable);
            }
        });

        final String stopAndDepartureName = listItem.getStopName() + " for " + listItem.getDepartureName();
        departureDialogHeaderTextView.setText(stopAndDepartureName);

        int departureType = RowItem.TRAFFIC_TYPE_TO_ICON.get(listItem.getTrafficType());
        departureDialogHeaderTypeImageView.setImageResource(departureType);

        final AlertDialog.Builder departureDialogBuilder = new AlertDialog.Builder(this);
        LayoutInflater departureDialogInflater = this.getLayoutInflater();
        final View view = departureDialogInflater.inflate(R.layout.dialog, null);

        ((TextView)view.findViewById(R.id.dialogTimeTextFirst)).setText(listItem.getDepartureTime());
        //TODO: Implement text share intent of departure
        final ImageButton shareDepartureFirst = (ImageButton)view.findViewById(R.id.shareDepartureFirst);
        ((TextView)view.findViewById(R.id.dialogMessageTextFirst)).setText("Message from listitem...");
        ((TextView)view.findViewById(R.id.dialogDebugTextFirst)).setText(listItem.getScore().toString());

        departureDialogBuilder
                .setIcon(R.drawable.action_beta)
                .setCustomTitle(dialog_title)
                .setView(view)
                .setCancelable(true)
                .setPositiveButton(R.string.departureDialogButtonRight, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {

                        DialogActivity.this.finish();
                    }
                })
                .setNeutralButton(R.string.departureDialogButtonMiddle, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        //DialogActivity.this.finish();
                    }
                })
                .setNegativeButton(R.string.departureDialogButtonLeft, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        Intent searchintent = new Intent(DialogActivity.this, SearchActivity.class);
                        searchintent.putExtra("stopAndDepartureName", stopAndDepartureName);
                        startActivity(searchintent);
                        DialogActivity.this.finish();
                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener(){
                public void onCancel(DialogInterface dialog){
                    DialogActivity.this.finish();
                }
                });

        AlertDialog alertDialog = departureDialogBuilder.create();
        alertDialog.show();


        //TODO: new!

        ArrayList image_details = getListData();
        final ListView lv1 = (ListView) findViewById(R.id.departureDialogListView);
        lv1.setAdapter(new ListAdapter(this, image_details));
        lv1.setOnItemClickListener(new AdapterView.OnItemClickListener() {

            @Override
            public void onItemClick(AdapterView<?> a, View v, int position, long id) {
                Object o = lv1.getItemAtPosition(position);
                ListViewRow rowData = (ListViewRow) o;
                Toast.makeText(DialogActivity.this, "Selected :" + " " + rowData, Toast.LENGTH_LONG).show();
            }

        });

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        selectedData.close();
    }


    private ArrayList getListData() {
        ArrayList results = new ArrayList();

        ListViewRow rowData = new ListViewRow();
        rowData.setdialogTimeTextString("10min");
        rowData.setdialogMessageTextString("No message");
        rowData.setdialogDebugTextString("No debug");
        results.add(rowData);

        rowData = new ListViewRow();
        rowData.setdialogTimeTextString("14min");
        rowData.setdialogMessageTextString("No message");
        rowData.setdialogDebugTextString("No debug");
        results.add(rowData);

        rowData = new ListViewRow();
        rowData.setdialogTimeTextString("20min");
        rowData.setdialogMessageTextString("No message");
        rowData.setdialogDebugTextString("No debug");
        results.add(rowData);



        return results;
    }


}
