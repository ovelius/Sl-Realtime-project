package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.Toast;

import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData.SelectionType;

/**
 * Created by Theo on 2013-09-18.
 */
public class SearchActivity extends Activity {

    private SelectionUserDataSource selectedData;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_search);


        selectedData = new SelectionUserDataSource(this);
        selectedData.open();
        selectedData.storeAction(DataSelector.newBuilder()
                .setSid(1002)
                .setResourceHash(42)
                .build(),
                SelectionType.BINARY_PROMOTE);

        Toast.makeText(this, "Saved selected data", Toast.LENGTH_SHORT)
                .show();

        final Button button = (Button) findViewById(R.id.testLoadButton);
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {


                Toast.makeText(SearchActivity.this,
                        "Saved selected data"+ selectedData.getAllStoredUserActions().toString(),
                        Toast.LENGTH_SHORT).show();

                // Perform action on click
            }
        });

    }
    @Override
    protected void onStart() {
        super.onStart();
        // The activity is about to become visible.
    }
    @Override
    protected void onResume() {
        super.onResume();
        // The activity has become visible (it is now "resumed").
    }
    @Override
    protected void onPause() {
        super.onPause();
        // Another activity is taking focus (this activity is about to be "paused").
    }
    @Override
    protected void onStop() {
        super.onStop();
        // The activity is no longer visible (it is now "stopped")
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // The activity is about to be destroyed.
    }




    //NEW
    @Override
    public boolean onCreateOptionsMenu(Menu searchmenu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.search, searchmenu);

        MenuItem searchViewItem = searchmenu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchViewItem.getActionView();
        searchView.setQueryHint("Station name?");
        searchView.setIconifiedByDefault(false);

        return true;
    }







}
