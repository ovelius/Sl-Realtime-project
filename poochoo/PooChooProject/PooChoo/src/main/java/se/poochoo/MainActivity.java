package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ListView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import se.poochoo.proto.Messages;

public class MainActivity extends Activity  implements
        OnItemClickListener {

    public static final String[] timeTexts = new String[] {
            "4min. ", "5min. ", "10min. ", "12min. " , "15min. " , "20min. " };

    public static final String[] directionTexts = new String[] {
            "163 Karrtorp",
            "163 Bredang", "13 Norsborg", "13 Ropsten" , "14 Morby centrum" , "704 Bjornkulla" };

    public static final String[] stationTexts = new String[] {
            "Lilla sallskapets vag", "Lilla sallskapets vag", "Bredang centrum", "Bredang centrum" , "Fruangen centrum" , "Fruangen centrum" };

    public static final String[] messageTexts = new String[] {
            "Inget meddelande" ,"Inget meddelande","Inget meddelande", "Inget meddelande" , "Forsenad tva minuter pga sjukdom." , "Inget meddelande" };

    public static final Integer[] typeImages = { R.drawable.bus_icon,
            R.drawable.bus_icon, R.drawable.subway_icon, R.drawable.subway_icon, R.drawable.subway_icon, R.drawable.bus_icon };


    ListView listView;
    List<RowItem> rowItems;

    /** Called when the activity is first created. */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rowItems = new ArrayList<RowItem>();
        for (int i = 0; i < timeTexts.length; i++) {
            RowItem item = new RowItem(typeImages[i], timeTexts[i], stationTexts[i], directionTexts[i], messageTexts[i]);
            rowItems.add(item);
        }

        listView = (ListView) findViewById(R.id.list);
        CustomBaseAdapter adapter = new CustomBaseAdapter(this, rowItems);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(this);





        Messages.SmartResponse response = Messages.SmartResponse.getDefaultInstance(); // kommer senare komma från servern.
        List<Messages.SmartListData> listData = response.getListDataList();



        for (Messages.SmartListData listDataItem :  listData) {
            Messages.ListItem listItem = listDataItem.getDisplayItem();

            System.out.println(listItem.getDepartureName() + " avgår " + listItem.getDepartureTime());
        }



    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position,
                            long id) {



        Intent dialogintent = new Intent(this, DialogActivity.class);
        dialogintent.putExtra("stationTexts",stationTexts[position]);
        dialogintent.putExtra("directionTexts",directionTexts[position]);
        dialogintent.putExtra("timeTexts",timeTexts[position]);
        dialogintent.putExtra("messageTexts",messageTexts[position]);
        dialogintent.putExtra("typeImages",typeImages[position]);
        startActivity(dialogintent);




/*
        // custom dialog
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog);

        // set the custom dialog components - text, image and button
        TextView dialogStationText = (TextView) dialog.findViewById(R.id.dialogStationText);
        TextView dialogDirectionText = (TextView) dialog.findViewById(R.id.dialogDirectionText);
        TextView dialogTimeText = (TextView) dialog.findViewById(R.id.dialogTimeText);
        TextView dialogMessageText = (TextView) dialog.findViewById(R.id.dialogMessageText);
        ImageView dialogTypeImage = (ImageView) dialog.findViewById(R.id.dialogTypeImage);

        dialogStationText.setText(stationTexts[position]);

        dialogDirectionText.setText(directionTexts[position]);

        dialogTimeText.setText(timeTexts[position]);

        dialogMessageText.setText(messageTexts[position]);

        dialogTypeImage.setImageResource(typeImages[position]);




        TextView dialogButton = (TextView) dialog.findViewById(R.id.dialogButtonOK);
        // if button is clicked, close the custom dialog
        dialogButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialog.show();




*/


    }















    //NEW
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main, menu);
        return true;
    }

    //NEW
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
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
