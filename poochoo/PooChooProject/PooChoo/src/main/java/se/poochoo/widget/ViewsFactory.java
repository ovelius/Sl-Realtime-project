package se.poochoo.widget;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import android.widget.Toast;

import com.google.android.gms.internal.r;
import com.google.android.gms.location.LocationClient;

import java.util.List;

import se.poochoo.CustomBaseAdapter;
import se.poochoo.DialogActivity;
import se.poochoo.R;
import se.poochoo.RowItem;
import se.poochoo.db.SelectionUserDataSource;
import se.poochoo.net.NetworkInterface;
import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-09-29.
 */
public class ViewsFactory implements RemoteViewsService.RemoteViewsFactory {
    private WidgetService service;
    private NetworkInterface.NetworkException currentException;
    private final LocationClient locationClient;

    public ViewsFactory(WidgetService service, LocationClient locationClient) {
        this.service = service;
        this.locationClient = locationClient;
    }

    @Override
    public void onCreate() {  }

    @Override
    public void onDataSetChanged() {

    }

    @Override
    public void onDestroy() {  }

    @Override
    public int getCount() {
        if (WidgetService.isUserTriggered()) {
            currentException = null;
        }
        try {
            return service.getListData().size();
        } catch (NetworkInterface.NetworkException exception) {
            this.currentException = exception;
        }
        // There was an error so only one item can be shown.
        return 1;
    }

    @Override
    public RemoteViews getViewAt(int i) {
        if (currentException != null) {
            return buildErrorViews();
        }
        List<Messages.SmartListData> items = service.getListData();
        Messages.SmartListData listData = items.get(i);
        RemoteViews views = CustomBaseAdapter.remoteViewsFromRowItem(
                service,
                RowItem.fromListItemProto(listData.getDisplayItem()),
                service.isPromoted(listData.getSelector()));

        if (items.size() > i) {
            Intent intent = new Intent();
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, listData.toByteArray());
            views.setOnClickFillInIntent(R.id.clickRow, intent);
    }
        return views;
    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 1;
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    public RemoteViews buildErrorViews() {
        RemoteViews row = new RemoteViews(service.getPackageName(), R.layout.widget_row);

        row.setViewVisibility(R.id.directiontext, View.GONE);
        row.setViewVisibility(R.id.stationtext, View.GONE);
        row.setViewVisibility(R.id.stardeparture, View.GONE);
        row.setViewVisibility(R.id.timetext, View.GONE);
        row.setViewVisibility(R.id.arrow, View.GONE);
        row.setViewVisibility(R.id.messagetext, View.GONE);
        row.setViewVisibility(R.id.realtimewidgetimage, View.GONE);
        row.setViewVisibility(R.id.widgeterrormessage, View.VISIBLE);

        switch (currentException.getStatus()) {
            /*case UNKNOWN_ERROR:
                row.setTextViewText(R.id.timetext, "UNKNOWN_ERROR");
                row.setImageViewResource(R.id.typeimage, R.drawable.icon_error_bug);
                break;*/
            case EMPTY_RESPONSE:
                if (locationClient.isConnected() &&  locationClient.getLastLocation() == null) {
                    //not even close to a position on the user :/
                    row.setImageViewResource(R.id.typeimage, R.drawable.card_error_location);
                    row.setTextViewText(R.id.widgeterrormessage, "We dont seem to be able to locate you. Try again after turning on WiFi and/or GPS, thanks.");
                    break;
                } else {
                    row.setImageViewResource(R.id.typeimage, R.drawable.card_error_departures);
                    row.setTextViewText(R.id.widgeterrormessage, "We were not able to find any departures that match you location, the time or your search request. Please try again later");
                    break;
                }
            case TIMEOUT:
                row.setTextViewText(R.id.widgeterrormessage, "We seem to be having problem talking to the server. Please try again later");
                row.setImageViewResource(R.id.typeimage, R.drawable.card_error_server);
                break;
            case NOT_CONNECTED:
                row.setTextViewText(R.id.widgeterrormessage, "Were not able to connect to the internet. Please turn on mobile data/WiFi and try again.");
                row.setImageViewResource(R.id.typeimage, R.drawable.card_error_signal);
                break;
            /*case NOT_FINISHED:
                row.setTextViewText(R.id.timetext, "NOT_FINISHED");
                row.setImageViewResource(R.id.typeimage, R.drawable.icon_error_bug);
                break;*/
            /*case SUCCESS:
                row.setTextViewText(R.id.timetext, "SUCCESS");
                row.setImageViewResource(R.id.typeimage, R.drawable.icon_error_bug);
                break;*/
            default:
                row.setTextViewText(R.id.widgeterrormessage, "We are squaching bugs as they come but seem to have missed this one. Please report or try again later.");
                row.setImageViewResource(R.id.typeimage, R.drawable.card_error_bug);
                break;
        }

        return row;
    }
}
