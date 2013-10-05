package se.poochoo.test;

import android.test.AndroidTestCase;

import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.db.SelectionUserDataSource.SelectionType;
import se.poochoo.proto.Messages.StopDataSelector;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.SelectionUserData;

/**
 * Created by Erik on 2013-09-28.
 */
public class SelectionUserDataTest extends AndroidTestCase {

    private static final long TEST_SID = 222;
    private static final int TEST_HASH = 2000;
    private SelectionUserDataSource dataStore;
    private DataSelector testSelector = DataSelector.newBuilder()
            .setSid(TEST_SID)
            .setResourceHash(TEST_HASH)
            .build();
    private DataSelector testMetroSelector = DataSelector.newBuilder()
            .setSid(TEST_SID)
            .setResourceHash(TEST_HASH)
            .setMetro(true)
            .build();

    @Override
    protected void setUp() throws Exception {
        dataStore = new SelectionUserDataSource(this.getContext());
        dataStore.open();
        dataStore.deleteAllData();
    }

    @Override
    protected void tearDown() throws Exception {
        dataStore.deleteAllData();
        dataStore.close();
    }

    public void testStoreAction() {
        dataStore.storeAction(testSelector, SelectionType.DEMOTE);
        dataStore.storeAction(testSelector, SelectionType.DEMOTE);

        assertEquals(2, dataStore.getCurrentMultiplier(testSelector, SelectionType.DEMOTE));
        assertEquals(0, dataStore.getCurrentMultiplier(testSelector, SelectionType.PROMOTE));
        assertEquals(0, dataStore.getCurrentMultiplier(testMetroSelector, SelectionType.DEMOTE));

        dataStore.storeAction(testSelector, SelectionType.PROMOTE, 3);
        assertEquals(3, dataStore.getCurrentMultiplier(testSelector, SelectionType.PROMOTE));
        assertTrue(dataStore.isPromoted(testSelector));
        dataStore.storeAction(testSelector, SelectionType.DEMOTE);
        dataStore.storeAction(testSelector, SelectionType.DEMOTE);
        assertFalse(dataStore.isPromoted(testSelector));
        assertEquals(2, dataStore.getCurrentMultiplier(testSelector, SelectionType.DEMOTE));

        dataStore.storeAction(testMetroSelector, SelectionType.DEMOTE);
        assertEquals(1, dataStore.getCurrentMultiplier(testMetroSelector, SelectionType.DEMOTE));
        dataStore.storeAction(testMetroSelector, SelectionType.PROMOTE);
        assertEquals(1, dataStore.getCurrentMultiplier(testMetroSelector, SelectionType.PROMOTE));

        SelectionUserData expected = SelectionUserData.newBuilder()
                .addPromotions(StopDataSelector.newBuilder()
                        .setSid(TEST_SID)
                        .addDepartureDataSelector(StopDataSelector.DepartureDataSelector.newBuilder()
                        .setResourceHash(TEST_HASH)
                        .setMetro(true)))
                .addDemotions(StopDataSelector.newBuilder()
                        .setSid(TEST_SID)
                        .addDepartureDataSelector(StopDataSelector.DepartureDataSelector.newBuilder()
                                .setResourceHash(TEST_HASH)
                                .setMultiplier(2)))
                .build();
        SelectionUserData userData = dataStore.getAllStoredUserActions();
        assertEquals(expected, userData);
    }

    public void testDeleteAction() {
        dataStore.storeAction(testSelector, SelectionType.DEMOTE);
        dataStore.storeAction(testSelector, SelectionType.DEMOTE);
        assertEquals(2, dataStore.getCurrentMultiplier(testSelector, SelectionType.DEMOTE));
        dataStore.deleteAction(testSelector);
        assertEquals(0, dataStore.getCurrentMultiplier(testSelector, SelectionType.DEMOTE));

        SelectionUserData expected = SelectionUserData.newBuilder()
                .build();
        SelectionUserData userData = dataStore.getAllStoredUserActions();
        assertEquals(expected, userData);

        dataStore.storeAction(testSelector, SelectionType.DEMOTE);
        dataStore.storeAction(testMetroSelector, SelectionType.PROMOTE);
        assertEquals(1, dataStore.getCurrentMultiplier(testMetroSelector, SelectionType.PROMOTE));
        assertEquals(1, dataStore.getCurrentMultiplier(testSelector, SelectionType.DEMOTE));
        dataStore.deleteAllActions(SelectionType.DEMOTE);
        assertEquals(1, dataStore.getCurrentMultiplier(testMetroSelector, SelectionType.PROMOTE));
        assertEquals(0, dataStore.getCurrentMultiplier(testSelector, SelectionType.DEMOTE));
    }
}
