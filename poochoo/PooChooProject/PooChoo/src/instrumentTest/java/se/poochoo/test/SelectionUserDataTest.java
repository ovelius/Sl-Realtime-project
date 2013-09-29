package se.poochoo.test;

import android.test.AndroidTestCase;

import se.poochoo.db.SelectionUserDataSource;

/**
 * Created by Erik on 2013-09-28.
 */
public class SelectionUserDataTest extends AndroidTestCase {

    private SelectionUserDataSource dataStore;
    @Override
    protected void setUp() throws Exception {
        dataStore = new SelectionUserDataSource(this.getContext());
        dataStore.open();
        dataStore.deleteAllData();
    }

    @Override
    protected void tearDown() throws Exception {
        dataStore.deleteAllData();
    }

    public void testStoreAction() {
        fail("Should fail");
    }
}
