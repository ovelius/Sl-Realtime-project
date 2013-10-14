package se.poochoo.widget;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import android.widget.Toast;

import com.google.android.gms.internal.r;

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

    public ViewsFactory(WidgetService service) {
      this.service = service;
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
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            intent.putExtra(DialogActivity.SMART_LIST_DATA_EXTRA, listData.toByteArray());
            views.setOnClickFillInIntent(R.id.wholerow, intent);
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
        switch (currentException.getStatus()) {
            // TODO(Theo): Build all error messages.
            default:
                row.setTextViewText(R.id.directiontext, "oogedy boogedy");
                row.setTextViewText(R.id.stationtext, "boo");
                row.setTextViewText(R.id.timetext, "if you see arnie");
                row.setImageViewResource(R.id.typeimage, R.drawable.icon_error_bug);
                row.setViewVisibility(R.id.stardeparture, View.GONE);
        }
        return row;
    }
}
