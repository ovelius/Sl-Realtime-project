package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.protobuf.InvalidProtocolBufferException;

import java.util.ArrayList;

import se.poochoo.DepartureDialog.ListAdapter;
import se.poochoo.DepartureDialog.ListViewRow;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.ListItem;

/**
 * Created by Theo on 2013-09-18.
 */
public class DialogActivity extends Activity implements NetworkInterface.ResponseCallBack {

    public static final String SMART_LIST_DATA_EXTRA = "listData";
    public static final String LIST_SELECTOR = "listSelector";

    private SelectionUserDataSource selectedData;
    private SmartListData listDataItem;
    private NetworkInterface network;
    private ArrayList<ListViewRow> listData;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.departure_dialog);
        selectedData = new SelectionUserDataSource(DialogActivity.this);
        selectedData.open();
        network = NetworkInterface.getInstance(this, true);
        Intent intent = getIntent();
        try {
            listDataItem = SmartListData.parseFrom(intent.getByteArrayExtra(SMART_LIST_DATA_EXTRA));
        } catch (InvalidProtocolBufferException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }

        configureBasicViews();
        configureFavouriteSelector();

        listData = getIntialListDataAndRequestMore();
        ListView listView = (ListView) findViewById(R.id.departureDialogListView);
        listView.setAdapter(new ListAdapter(this, listData));

        Intent result = new Intent();
        result.putExtra(LIST_SELECTOR, listDataItem.getSelector().toByteArray());
        setResult(RESULT_OK, result);
    }

    private void configureBasicViews() {
        ListItem listItem = listDataItem.getDisplayItem();
        ImageView departureDialogHeaderTypeImageView = (ImageView) findViewById(R.id.departureDialogHeaderTypeImageView);
        TextView departureDialogHeaderTextView = (TextView) findViewById(R.id.departureDialogHeaderTextView);
        // TODO Theo break out to two interface items? "for" needs to go away.
        String stopName = listItem.getStopName();
        String departureName = listItem.getDepartureName();
        departureDialogHeaderTextView.setText(stopName + " for " + departureName);

        int departureTypeIcon = RowItem.TRAFFIC_TYPE_TO_ICON.get(listItem.getTrafficType());
        departureDialogHeaderTypeImageView.setImageResource(departureTypeIcon);
    }

    private void configureFavouriteSelector() {
        // Configure our star checkbox.
        boolean isPromoted = selectedData.isPromoted(listDataItem.getSelector());
        int checkBoxDrawable = isPromoted ? R.drawable.rating_important : R.drawable.rating_not_important;
        final CheckBox starDepartureCheckBox = (CheckBox) findViewById(R.id.starDepartureCheckBox);
        starDepartureCheckBox.setButtonDrawable(checkBoxDrawable);
        starDepartureCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                if (b) {
                    selectedData.storeAction(listDataItem.getSelector(), SelectionUserDataSource.SelectionType.PROMOTE);
                } else {
                    selectedData.deleteAction(listDataItem.getSelector());
                }
                int checkBoxDrawable = b ? R.drawable.rating_important : R.drawable.rating_not_important;
                starDepartureCheckBox.setButtonDrawable(checkBoxDrawable);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        selectedData.close();
        network.close();
    }

    private ArrayList getIntialListDataAndRequestMore() {
        ArrayList<ListViewRow> results = new ArrayList<ListViewRow>();
        results.add(ListViewRow.fromListItemProto(listDataItem.getDisplayItem()));
        SmartRequest.Builder requestBuilder = SmartRequest.newBuilder()
            .addExplicitSelector(listDataItem.getSelector());
        findViewById(R.id.dataLoadProgress).setVisibility(View.VISIBLE);
        network.sendRequest(requestBuilder, 5000, this);
        return results;
    }

    @Override
    public void handleResponse(final SmartResponse response, final NetworkInterface.Status status) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (status == NetworkInterface.Status.SUCCESS) {
                    processServerResponse(response);
                } else {
                    Toast.makeText(DialogActivity.this, "Response status != Success", Toast.LENGTH_SHORT).show();
                }
                findViewById(R.id.dataLoadProgress).setVisibility(View.GONE);
            }
        });
    }

    private void processServerResponse(SmartResponse response) {
        listData.clear();
        for (SmartListData listDataItem :  response.getListDataList()) {
            listData.add(ListViewRow.fromListItemProto(listDataItem.getDisplayItem()));
        }
        ListView listView = (ListView) findViewById(R.id.departureDialogListView);
        listView.setAdapter(new ListAdapter(this, listData));
    }

    public void cancelClick(View view) {
        finish();
    }

    public void okClick(View view) {
        finish();
    }

    public void shareAction (View view){
        RelativeLayout parentLayout = (RelativeLayout)view.getParent();
        //Toast.makeText(
                //DialogActivity.this,
                //(((TextView)parentLayout.findViewById(R.id.dialogTimeText)).getText().toString()) +
                //Debug and message:
                //(((TextView)parentLayout.findViewById(R.id.dialogMessageText)).getText().toString()) +
                //(((TextView)parentLayout.findViewById(R.id.dialogDebugText)).getText().toString()) +
                //(((TextView)findViewById(R.id.departureDialogHeaderTextView)).getText().toString()),
                //Toast.LENGTH_SHORT).show();

                Intent sendIntent = new Intent();
                sendIntent.setAction(Intent.ACTION_SEND);
                sendIntent.putExtra(Intent.EXTRA_TEXT,
                        (((TextView)parentLayout.findViewById(R.id.dialogTimeText)).getText().toString()) +
                        //Debug and message:
                        //(((TextView)parentLayout.findViewById(R.id.dialogMessageText)).getText().toString()) +
                        //(((TextView)parentLayout.findViewById(R.id.dialogDebugText)).getText().toString()) +
                        (((TextView)findViewById(R.id.departureDialogHeaderTextView)).getText().toString())
                );
        sendIntent.setType("text/plain");
        startActivity(sendIntent);

    }

}
