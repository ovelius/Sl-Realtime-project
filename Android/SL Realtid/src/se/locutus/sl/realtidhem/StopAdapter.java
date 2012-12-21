package se.locutus.sl.realtidhem;

import java.util.ArrayList;
import java.util.List;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

public class StopAdapter extends ArrayAdapter<StopAdapter.StopInfo>{

  public static class StopInfo {
    public StopInfo(String name, String sid, int type) {
      this.name = name;
      this.sid = sid;
      this.type = type;
    }
    public String name;
    public String sid;
    public int type;
  }
  private Context c;
  private ArrayList<StopInfo> items;

  public StopAdapter(Context context, int textViewResourceId, List<StopInfo> items) {
    super(context, textViewResourceId,items);
    this.c = context;
    this.items =(ArrayList<StopInfo>) items;
  }

  @Override
  public View getView(int position, View convertView, ViewGroup parent) {
    View v = convertView;
    if (v == null) {
        LayoutInflater vi = (LayoutInflater)c.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        v = vi.inflate(R.layout.liststop, null);
    }
    StopInfo o = items.get(position);
    TextView tt = (TextView) v.findViewById(R.id.stopName);
    tt.setText(o.name);
    if( (o.type & 2) == 2)
        v.findViewById(R.id.subImg).setVisibility(View.VISIBLE);
    else
      v.findViewById(R.id.subImg).setVisibility(View.GONE);

    if( (o.type & 4) == 4)
              v.findViewById(R.id.trainImg).setVisibility(View.VISIBLE);
    else
      v.findViewById(R.id.trainImg).setVisibility(View.GONE);

    if( (o.type & 8) == 8)
      v.findViewById(R.id.tramImg).setVisibility(View.VISIBLE);
    else
     v.findViewById(R.id.tramImg).setVisibility(View.GONE);

    return v;
  }
}
