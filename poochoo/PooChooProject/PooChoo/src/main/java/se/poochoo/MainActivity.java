package se.poochoo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.UdpProtoSocket;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequestHeader;

public class MainActivity extends Activity  implements
        OnItemClickListener, AdapterView.OnItemLongClickListener {

    // Mock data.
    private static final String[] timeTexts = new String[] {
            "4min. ", "5min. ", "10min. ", "12min. " , "15min. " , "20min. " };
    private static final String[] directionTexts = new String[] {
            "163 Karrtorp",
            "163 Bredang", "13 Norsborg", "13 Ropsten" , "14 Morby centrum" , "704 Bjornkulla" };
    private static final String[] stationTexts = new String[] {
            "Lilla sallskapets vag", "Lilla sallskapets vag", "Bredang centrum", "Bredang centrum" , "Fruangen centrum" , "Fruangen centrum" };
    private static final String[] messageTexts = new String[] {
            "Inget meddelande" ,"Inget meddelande","Inget meddelande", "Inget meddelande" , "Forsenad tva minuter pga sjukdom." , "Inget meddelande" };
    private static final Integer[] typeImages = { R.drawable.bus_icon,
            R.drawable.bus_icon, R.drawable.subway_icon, R.drawable.subway_icon, R.drawable.subway_icon, R.drawable.bus_icon };
    private static final String[] rowDebugTexts = new String[] {
            "No score" ,"No score","No score", "No score" , "No score" , "No score" };


    private ListView listView;
    private List<RowItem> rowItems;
    private List<SmartListData> listItems;
    private UdpProtoSocket socket;
    private ProgressDialog progressDialog;

    private SelectionUserDataSource selectedData;

    /** Called when the activity is first created. */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        createSocket();

        selectedData = new SelectionUserDataSource(this);
        selectedData.open();
    }

    private void createSocket() {
        new Thread() {
            public void run() {
                try {
                    socket = new UdpProtoSocket();
                    socket.start();
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    "Unable to create server connection " + e.getMessage() + ". Kill me.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                    e.printStackTrace();
                }
            }
        }.start();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (socket != null) {
          loadDataFromServer();
        } else {
            showToast("No socket");
        }
        // Or populateWithMockData();
    }

    private void loadDataFromServer() {
        //progressDialog = ProgressDialog.show(this, "Loading server data", "Boogie boogie hedgehog", true);
        LinearLayout dataLoadProgress = (LinearLayout) findViewById(R.id.dataLoadProgress);
        dataLoadProgress.setVisibility(View.VISIBLE);
        new Thread(new Runnable() {
            @Override
            public void run()
            {
                showToast("Requesting data");
                // Build a static request.
                SmartRequest.Builder request = SmartRequest.newBuilder()
                        .setDebug(true) // Always return debug data for now.
                        .addAllUserSelection(selectedData.getAllStoredUserActions())
                        .setRequestHeader(SmartRequestHeader.newBuilder()
                                .setApi(999) // Should be APK version.
                                .setId(22)) // Unique per request.
                        .setDeviceData(SelectionDeviceData.newBuilder()
                                .setPosition(SelectionDeviceData.Position.newBuilder()
                                        // Static position in the middle of Stockholm.
                                        //TODO: THEO: fix the stupid position asap. :-@
                                        .setLat(59.327585)
                                        .setLng(18.064957)));
                // Wait 20s for a reply.
                final SmartResponse response = socket.sendRequest(request.build(), 60000);
                // Dismiss the dialog.
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (response != null) {
                            processServerResponse(response);
                        } else {
                            showToast("Response is null :*(");
                        }
                        //progressDialog.dismiss();
                        LinearLayout dataLoadProgress = (LinearLayout) findViewById(R.id.dataLoadProgress);
                        dataLoadProgress.setVisibility(View.GONE);
                    }
                });
            }
        }).start();
    }

    private void processServerResponse(SmartResponse response) {
        rowItems = new ArrayList<RowItem>();

        for (SmartListData listDataItem :  response.getListDataList()) {
            listDataItem.getSelector();
            ListItem item = listDataItem.getDisplayItem();
            RowItem row = RowItem.fromListItemProto(item);
            rowItems.add(row);
        }
        this.listItems = response.getListDataList();
        listView = (ListView) findViewById(R.id.list);
        CustomBaseAdapter adapter = new CustomBaseAdapter(this, rowItems);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(this);
        listView.setOnItemLongClickListener(this);
        showToast("Loaded " + response.getListDataCount() + " items from server");
    }
    private void populateWithMockData() {
        rowItems = new ArrayList<RowItem>();
        for (int i = 0; i < timeTexts.length; i++) {
            RowItem item = new RowItem(
                    typeImages[i], timeTexts[i], stationTexts[i], directionTexts[i], messageTexts[i], rowDebugTexts[i]);
            rowItems.add(item);
        }


        listView = (ListView) findViewById(R.id.list);
        CustomBaseAdapter adapter = new CustomBaseAdapter(this, rowItems);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(this);
    }

    private void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(
                    MainActivity.this, message, Toast.LENGTH_LONG)
                    .show();
            }
        });
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position,
                            long id) {
        Intent dialogintent = new Intent(this, DialogActivity.class);
        // TODO: Theo: Break out to shared constants.
        dialogintent.putExtra("listItem", this.listItems.get(position).toByteArray());
    //    dialogintent.putExtra("directionTexts",directionTexts[position]);
      //  dialogintent.putExtra("timeTexts",timeTexts[position]);
 //       dialogintent.putExtra("messageTexts",messageTexts[position]);
      //  dialogintent.putExtra("typeImages",typeImages[position]);
      //  dialogintent.putExtra("rowDebugTexts",rowDebugTexts[position]);
        startActivity(dialogintent);
    }

    @Override
    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
        showToast("Swype that shit");
        return false;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.action_beta:
                //TODO: send context of application to BetaActivity
                Toast.makeText(this, "Action beta selected", Toast.LENGTH_SHORT)
                        .show();
                Intent betaintent = new Intent(this, BetaActivity.class);
                startActivity(betaintent);
                break;
            case R.id.action_search:
                Toast.makeText(this, "Action search selected", Toast.LENGTH_SHORT)
                        .show();
                Intent searchintent = new Intent(this, SearchActivity.class);
                startActivity(searchintent);
                break;
            case R.id.action_settings:
                Toast.makeText(this, "Action Settings selected", Toast.LENGTH_SHORT)
                        .show();
                Intent settingsintent = new Intent(this, SettingsActivity.class);
                startActivity(settingsintent);
                break;

            case R.id.action_about:
                Toast.makeText(this, "Action action_about selected", Toast.LENGTH_SHORT)
                        .show();
                Intent aboutintent = new Intent(this, AboutActivity.class);
                startActivity(aboutintent);
                break;

            case R.id.action_help:
                Toast.makeText(this, "Action action_help selected", Toast.LENGTH_SHORT)
                        .show();
                Intent helpintent = new Intent(this, HelpActivity.class);
                startActivity(helpintent);
                break;

            case R.id.action_community:
                Toast.makeText(this, "action_community selected", Toast.LENGTH_SHORT)
                        .show();

                String url = "https://plus.google.com/communities/115624354906222791380";
                Intent communityintent = new Intent(Intent.ACTION_VIEW);
                communityintent.setData(Uri.parse(url));
                startActivity(communityintent);

                break;

            case R.id.action_share:
                Toast.makeText(this, "Action action_share_app selected", Toast.LENGTH_SHORT)
                        .show();
                break;

            default:
                break;
        }

        return true;
    }


}
