package se.poochoo;

import javax.servlet.http.HttpServletRequest;

import org.eclipse.jdt.annotation.Nullable;

import com.google.common.base.Strings;

import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;

public final class QueryParametersToRequestMessage {

  /**
   * Create a SmartRequest from the request parameters. If possible :)
   * @param params
   * @return
   */
  @Nullable
  static SmartRequest manuallyCreate(HttpServletRequest request) {
    boolean valid = false;
    SmartRequest.Builder builder = SmartRequest.newBuilder()
        .setRequestHeader(SmartRequestHeader.newBuilder()
            .setApi(24)
            .setId(10)
            .setClientId(SmartRequestHeader.ClientId.WEB_DEBUG));
    if (!Strings.isNullOrEmpty(request.getParameter("lat")) &&
        !Strings.isNullOrEmpty(request.getParameter("lng"))) {
      valid = true;
      builder.setDeviceData(SelectionDeviceData.newBuilder()
          .setPosition(SelectionDeviceData.Position.newBuilder()
              .setLat(Double.parseDouble(request.getParameter("lat")))
              .setLng(Double.parseDouble(request.getParameter("lng")))
              .setAccuracy(5)));
    }
    if (!Strings.isNullOrEmpty(request.getParameter("q"))) {
      valid = true;
      builder.setSearchQuery(SearchQuery.newBuilder()
          .setQuery(request.getParameter("q")));
    }
    if (valid) {
      return builder.build();
    }
    return null;
  }
}
