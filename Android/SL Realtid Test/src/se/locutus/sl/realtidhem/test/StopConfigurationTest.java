package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.activity.StopConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.ActivityInstrumentationTestCase2;
import com.jayway.android.robotium.solo.Solo;

public class StopConfigurationTest extends ActivityInstrumentationTestCase2<StopConfiguration> {
	private Solo solo;
	
	public StopConfigurationTest() {
		super("se.locutus.sl.realtidhem", StopConfiguration.class);
	}
	@Override
	protected void setUp() throws Exception {
		super.setUp();
		solo = new Solo(getInstrumentation(), getActivity());
	}

	public void testWelcome() {
		assertTrue(solo.searchText("The basics"));
	}
	public void testNoActivity() {
		SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(solo.getCurrentActivity());
		Editor editor = settings.edit();
		editor.putBoolean("showIntro", false);
        editor.commit();
        assertTrue(solo.searchText("No activity"));
        solo.clickOnButton("OK");
        assertTrue(solo.getCurrentActivity().isFinishing());
	}
	public void testBasicAddSubway() {
		Intent i = new Intent();
		i.putExtra("widgetSize", WidgetConfiguration.WIDGET_SIZE_NORMAL);
		i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 1);
		setActivityIntent(i);
		
		solo.clickOnText("Choose one");
		assertTrue(solo.searchText("Metro"));
		solo.clickOnText("Metro");
		assertTrue(solo.searchText("Metro"));
		
		solo.clickOnText("Choose a stop");
		
	}
	

}
