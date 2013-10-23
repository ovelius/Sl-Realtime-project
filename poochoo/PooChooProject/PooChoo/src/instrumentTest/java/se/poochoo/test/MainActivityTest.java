package se.poochoo.test;

import android.content.Intent;
import android.test.ActivityInstrumentationTestCase2;
import android.view.View;
import android.widget.EditText;
import android.widget.SearchView;

import se.poochoo.MainActivity;
import se.poochoo.R;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.test.util.MockNetworkInterface;
import se.poochoo.test.util.ProtoUtil;

import com.jayway.android.robotium.solo.Solo;


import static android.test.ViewAsserts.assertOnScreen;

/**
 * Created by Erik on 2013-10-05.
 */
public class MainActivityTest extends ActivityInstrumentationTestCase2<MainActivity> {

    private Solo solo;

    public MainActivityTest() {
        super(MainActivity.class);
    }

    protected void setUp() throws Exception {
        super.setUp();
    }

    public void tearDown() throws Exception {
        solo.finishOpenedActivities();
        MockNetworkInterface.useRealInterface();
    }

    public void testDialogPopup() {
        // Mock the server response before creating the activity.
        MockNetworkInterface.useMockInterface();
        MockNetworkInterface.addMockResponse(ProtoUtil.buildInitialServerResponse());
        // Create the activity and give it some time to load.
        solo = new Solo(getInstrumentation(), getActivity());
        solo.sleep(2000);
        solo.searchText("11 Testland");

        // The dialog will come up and load additional data, make sure we return some.
        MockNetworkInterface.addMockResponse(SmartResponse.newBuilder()
                .addListData(ProtoUtil.listItemWithName("11 Testland", "11 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "12 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "13 min"))
                .build(), 3000); // Three second delay to load data.
        solo.clickOnText("11 Testland");

        // Wait for dialog to open.
        solo.waitForActivity(se.poochoo.DialogActivity.class);
        solo.searchText("13 min");
        solo.searchText("13 min");
        solo.searchText("11 Testland");
        // Star mark the departure.
        solo.clickOnCheckBox(0);
        //share the departure doesn't work since it seems to be in another activity :/
        /*solo.clickOnImageButton(0);
        solo.sleep(5000);
        solo.clickOnText("Bluetooth");*/

        // Click OK, and we're finished.
        solo.clickOnButton("OK");
        solo.sleep(3000);
        // We should now see the star.
        View starView = solo.getView(R.id.stardeparture);
        assertTrue(starView.isShown());

        //Start taxitest
        solo.scrollListToBottom(0);
        solo.clickOnText("Order a cab from Taxi Stockholm");
        solo.sleep(1000);
        solo.searchText("Do you really want to call a cab");
        solo.clickOnText("No");
        //End taxitest

        /*//searchactivitytest
        solo.sleep(1000);
        solo.clickOnView(getActivity().findViewById(R.id.action_search));
        solo.sleep(1000);

        solo.sleep(2000);
        solo.hideSoftKeyboard();
        solo.sleep(1000);
        solo.searchText("T-Centralen");
        solo.sleep(2000);*/
    }

    public void testSwipe() {
        // Mock the server response before creating the activity.
        MockNetworkInterface.useMockInterface();
        MockNetworkInterface.addMockResponse(SmartResponse.newBuilder()
                .addListData(ProtoUtil.listItemWithName("11 Testland", "11 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "12 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "13 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "15 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "16 min"))
                .addListData(ProtoUtil.listItemWithName("11 Testland", "17 min"))
                .build());
        // Create the activity and give it some time to load.
        solo = new Solo(getInstrumentation(), getActivity());
        solo.searchText("11 Testland");
        solo.sleep(2000);
        int screenWidth = getActivity().getWindowManager().getDefaultDisplay().getWidth();
        int screenHeight = getActivity().getWindowManager().getDefaultDisplay().getHeight();
        int offset = 20;
        int y = screenHeight / 2;
        // Doesn't work :(
        // for (int i = 0; i < 5; i++) {
          // solo.drag(offset, screenWidth-offset, i*10 + y, i*10 + y,  screenWidth-offset);
        // }
    }
}
