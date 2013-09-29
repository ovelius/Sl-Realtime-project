package se.poochoo.widget;

import android.content.Context;
import android.util.Log;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import android.widget.Toast;

import java.util.List;

import se.poochoo.CustomBaseAdapter;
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
        int count = service.getListData().size();
        Log.e(this.getClass().toString(), "Getting list size, result: " + count);
        return count;
    }

    @Override
    public RemoteViews getViewAt(int i) {
        List<Messages.SmartListData> items = service.getListData();
        return CustomBaseAdapter.remoteViewsFromRowItem(
                service, RowItem.fromListItemProto(items.get(i).getDisplayItem()));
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
}
