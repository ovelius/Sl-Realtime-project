package se.poochoo;

import android.location.Location;
import android.os.Bundle;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesClient;
import com.google.android.gms.location.LocationClient;

import java.io.PipedOutputStream;

import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.SmartRequest;

/**
 * Created by Erik on 2013-12-13.
 */
public class LocationHelper implements
        GooglePlayServicesClient.ConnectionCallbacks,
        GooglePlayServicesClient.OnConnectionFailedListener {
    private static final int MIN_TIME_BETWEEN_STORE_POSITION = 70000;
    private static Messages.SelectionDeviceData.Position currentPosition = null;
    private static Messages.SelectionDeviceData.Position previousPosition = null;
    private static long lastSuccessFulTime = 0;

    private static Messages.SelectionDeviceData.Position toPosition(Location location) {
        long locationAgeMillis = (lastSuccessFulTime - location.getTime());
        return Messages.SelectionDeviceData.Position.newBuilder()
                .setLat(location.getLatitude())
                .setLng(location.getLongitude())
                .setAccuracy((int) location.getAccuracy())
                .setTime(locationAgeMillis)
                .build();
    }

    private static Messages.SelectionDeviceData.Position getPositionFromLocationClient(LocationClient client) {
        if (client == null) {
            return null;
        }
        Location location = client.isConnected() ?  client.getLastLocation() : null;
        if (location == null) {
            return null;
        }
        lastSuccessFulTime = System.currentTimeMillis();
        return toPosition(location);
    }

    private static void feedLocation(Location location) {
        if (location != null) {
            currentPosition = toPosition(location);
        }
    }

    private static Messages.SelectionDeviceData.Position lastPositionWithDelay() {
        long readAgeMillis = (System.currentTimeMillis() - lastSuccessFulTime);
        return previousPosition.toBuilder().setTime(previousPosition.getTime() + readAgeMillis)
                .build();
    }

    public static void addLocationsToRequest(
            LocationClient client, Messages.SelectionDeviceData.Builder requestBuilder) {
        if (client != null) {
            addByRequestingNewLocation(client, requestBuilder);
        } else if (currentPosition != null) {
          if ((System.currentTimeMillis() - lastSuccessFulTime) < MIN_TIME_BETWEEN_STORE_POSITION) {
              requestBuilder.setPosition(currentPosition);
          }
        }
    }

    private static void addByRequestingNewLocation(
            LocationClient client, Messages.SelectionDeviceData.Builder requestBuilder) {
        currentPosition = getPositionFromLocationClient(client);
        if (previousPosition != null) {
            if (currentPosition != null && currentPosition.getTime() != previousPosition.getTime()) {
                requestBuilder.addPreviousPosition(previousPosition);
            }
        }
        if (currentPosition != null) {
            requestBuilder.setPosition(currentPosition);
            previousPosition = currentPosition;
        } else if(previousPosition != null) {
            requestBuilder.setPosition(lastPositionWithDelay());
        }
    }

    private LocationClient locationClient;

    public void setLocationClient(LocationClient client) {
        this.locationClient = client;
    }

    @Override
    public void onConnected(Bundle bundle) {
        feedLocation(locationClient.getLastLocation());
        locationClient.disconnect();
    }

    @Override
    public void onDisconnected() {

    }

    @Override
    public void onConnectionFailed(ConnectionResult connectionResult) {

    }
}
