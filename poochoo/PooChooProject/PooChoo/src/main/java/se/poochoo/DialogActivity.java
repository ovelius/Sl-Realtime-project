package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.protobuf.InvalidProtocolBufferException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import se.poochoo.DepartureDialog.ListAdapter;
import se.poochoo.DepartureDialog.ListViewRow;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.reminder.ReminderHelper;
import se.poochoo.widget.WidgetService;

/**
 * Created by Theo on 2013-09-18.
 */
public class DialogActivity extends Activity implements NetworkInterface.ResponseCallBack {

    public static final String SMART_LIST_DATA_EXTRA = "listData";
    public static final String LIST_SELECTOR = "listSelector";
    public static final String APPLICATION_CALLED = "applicationCalled";

    private SelectionUserDataSource selectedData;
    private SmartListData listDataItem;
    private ArrayList<ListViewRow> listData;
    private Map<String, Integer> timeStringToSecondsLeft = new HashMap<String, Integer>();
    public String stopName;
    public String departureName;
    public int dialogDepartureColor;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dialog_departure);
        selectedData = new SelectionUserDataSource(DialogActivity.this);
        selectedData.open();

        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        try {
            listDataItem = SmartListData.parseFrom(intent.getByteArrayExtra(SMART_LIST_DATA_EXTRA));
            if(!intent.hasExtra(APPLICATION_CALLED)){
                Button dialogDepartureAppButton = (Button) findViewById(R.id.dialogDepartureApp);
                dialogDepartureAppButton.setVisibility(View.VISIBLE);
            }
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
        WidgetService.userAction();
    }

    private void configureBasicViews() {
        ListItem listItem = listDataItem.getDisplayItem();
        ImageView departureDialogHeaderTypeImageView = (ImageView) findViewById(R.id.departureDialogHeaderTypeImageView);
        TextView departureDialogHeaderTextView = (TextView) findViewById(R.id.departureDialogHeaderTextView);
        stopName = listItem.getStopName();
        departureName = listItem.getDepartureName();
        dialogDepartureColor = listItem.getDepartureColor();
        View dialogDepartureColorView = (View) findViewById(R.id.dialogDepartureColor);
        dialogDepartureColorView.setBackgroundColor(dialogDepartureColor);
        departureDialogHeaderTextView.setText(stopName + " → " + departureName);
        int departureTypeIcon = RowItem.TRAFFIC_TYPE_TO_ICON_SMALL.get(listItem.getTrafficType());
        departureDialogHeaderTypeImageView.setImageResource(departureTypeIcon);
    }

    private void configureFavouriteSelector() {
        // Configure our star checkbox.
        boolean isPromoted = selectedData.isPromoted(listDataItem.getSelector());
        final CheckBox starDepartureCheckBox = (CheckBox) findViewById(R.id.starDepartureCheckBox);
        if (isPromoted){
            starDepartureCheckBox.setChecked(true);
        }
        starDepartureCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
            if (b) {
                selectedData.storeAction(listDataItem.getSelector(), SelectionUserDataSource.SelectionType.PROMOTE);
            } else {
                selectedData.deleteAction(listDataItem.getSelector());
            }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        selectedData.close();
    }

    private ArrayList getIntialListDataAndRequestMore() {
        ArrayList<ListViewRow> results = new ArrayList<ListViewRow>();
        results.add(ListViewRow.fromListItemProto(listDataItem.getDisplayItem()));
        SmartRequest.Builder requestBuilder = SmartRequest.newBuilder()
            .addExplicitSelector(listDataItem.getSelector());
        findViewById(R.id.dataLoadProgress).setVisibility(View.VISIBLE);
        NetworkInterface.provider.get(this, true).sendRequest(requestBuilder, 5000, this);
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
                    Toast.makeText(DialogActivity.this, "Failure loading data :(", Toast.LENGTH_SHORT).show();
                }
                findViewById(R.id.dataLoadProgress).setVisibility(View.GONE);
            }
        });
    }

    private void processServerResponse(SmartResponse response) {
        listData.clear();
        timeStringToSecondsLeft.clear();
        for (SmartListData listDataItem :  response.getListDataList()) {
            listData.add(ListViewRow.fromListItemProto(listDataItem.getDisplayItem()));
            timeStringToSecondsLeft.put(
                    listDataItem.getDisplayItem().getDepartureTime(),
                    listDataItem.getDisplayItem().getSecondsLeft());
        }
        ListView listView = (ListView) findViewById(R.id.departureDialogListView);
        listView.setAdapter(new ListAdapter(this, listData));
    }

    public void appClick(View view) {
        startActivity(new Intent(this, MainActivity.class));
    }

    public void okClick(View view) {
        finish();
    }

    private String getDepartureTimeFromParentLayout(View view) {
        RelativeLayout parentLayout = (RelativeLayout)view.getParent().getParent();
        return (((TextView)parentLayout.findViewById(R.id.dialogTimeText)).getText().toString());
    }

    public void showTrackingNotification(View view) {
        String time = getDepartureTimeFromParentLayout(view);
        Integer secondsLeft = timeStringToSecondsLeft.get(time);
        if (secondsLeft == null) {
            secondsLeft = listDataItem.getDisplayItem().getSecondsLeft();
        }
        ReminderHelper.scheduleReminderFor(this, listDataItem, secondsLeft);
    }

    public void shareAction (View view){
        String time = getDepartureTimeFromParentLayout(view);
        String shareString = getString(R.string.shareMessage, departureName, time, stopName);
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareString);
        sendIntent.setType("text/plain");
        startActivity(sendIntent);
    }

    public void dialogActions (View view){
        LinearLayout dialogActionsHolder = (LinearLayout)view.findViewById(R.id.dialogActionsHolder);
        ImageView dialogActionsSwitcher = (ImageView)view.findViewById(R.id.dialogActionsSwitcher);
        if (dialogActionsHolder.getVisibility() == View.GONE){
            dialogActionsHolder.setVisibility(View.VISIBLE);
            dialogActionsSwitcher.setImageResource(R.drawable.toggle_hide);
        } else {
            dialogActionsHolder.setVisibility(View.GONE);
            dialogActionsSwitcher.setImageResource(R.drawable.toggle_show);
        }
    }
}