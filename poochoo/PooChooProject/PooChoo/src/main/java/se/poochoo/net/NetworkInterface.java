package se.poochoo.net;

import se.poochoo.proto.Messages;

/**
 * Created by Erik on 2013-09-22.
 */
public class NetworkInterface {
    private HttpContentLoader httpContentLoader;

    public NetworkInterface() {
        httpContentLoader = new HttpContentLoader();
    }

    public Messages.SmartResponse sendRequest(Messages.SmartRequest request, long timeoutMillis) {
        return httpContentLoader.sendRequest(request, timeoutMillis);
    }
}
