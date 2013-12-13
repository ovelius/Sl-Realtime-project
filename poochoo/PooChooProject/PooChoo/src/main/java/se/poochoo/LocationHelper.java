package se.poochoo;

import android.location.Location;

import com.google.android.gms.location.LocationClient;

import java.io.PipedOutputStream;

import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.SmartRequest;

/**
 * Created by Erik on 2013-12-13.
 */
public class LocationHelper {
    private static final int MIN_TIME_BETWEEN_STORE_POSITION = 70000;
    private static Messages.SelectionDeviceData.Position storedPosition = null;
    private static long lastSuccessFulTime = 0;
    private static Messages.SelectionDeviceData.Position getPositionFromLocationClient(LocationClient client) {
        if (client == null) {
            return null;
        }
        Location location = client.isConnected() ?  client.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        long lastSuccessFulTime = System.currentTimeMillis();
        long locationAgeMillis = (lastSuccessFulTime - location.getTime());
        return Messages.SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .setTime(locationAgeMillis)
                .build();
    }

    private static Messages.SelectionDeviceData.Position lastPositionWithDelay() {
        long readAgeMillis = (System.currentTimeMillis() - lastSuccessFulTime);
        return storedPosition.toBuilder().setTime(storedPosition.getTime() + readAgeMillis)
                .build();
    }

    public static void addLocationsToRequest(
            LocationClient client, Messages.SelectionDeviceData.Builder requestBuilder) {
        Messages.SelectionDeviceData.Position latestPosition = getPositionFromLocationClient(client);
        if (storedPosition != null) {
            if (latestPosition != null && latestPosition.hasTime() != storedPosition.hasTime()) {
              requestBuilder.addPreviousPosition(storedPosition);
            }
        }
        if (latestPosition != null) {
            requestBuilder.setPosition(latestPosition);
            storedPosition = latestPosition;
        } else if(storedPosition != null) {
            requestBuilder.setPosition(lastPositionWithDelay());
        }
    }
}
