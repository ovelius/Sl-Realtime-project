package se.poochoo.net;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.ArrayList;

import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

/**
 * Created by Erik on 2013-09-22.
 */
public class NetworkInterface extends Thread {
    public enum Status {
        ERROR,
        SUCCESS;
    }
    public static interface ResponseCallBack {
        public void handleResponse(SmartResponse response, Status status);
    }

    private class PendingRequest {
        private final SmartRequest request;
        private final long timeout;
        private final ResponseCallBack callBack;
        private PendingRequest(SmartRequest request, long timeout, ResponseCallBack callBack) {
            this.callBack = callBack;
            this.request = request;
            this.timeout = timeout;
        }
    }

    private static int getApiVersion(Context context) {
        PackageInfo pInfo = null;
        try {
            pInfo = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), PackageManager.GET_META_DATA);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return -1;
        }
        return pInfo.versionCode;
    }

    private static int id = 0;
    private final int apiVersion;
    private HttpContentLoader httpContentLoader;
    private UdpProtoSocket udpSocket;
    private ArrayList<PendingRequest> pendingRequests = new ArrayList<PendingRequest>();
    private boolean open = true;

    public NetworkInterface(Context context) {
        apiVersion = getApiVersion(context);
        start();
    }

    @Override
    public void run() {
        httpContentLoader = new HttpContentLoader();
        try {
            udpSocket = new UdpProtoSocket();
        } catch (SocketException e) {
            e.printStackTrace();
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
        waitForRequests();
    }

    private void waitForRequests() {
        while (open) {
            if (pendingRequests.size() > 0) {
                sendRequests();
            }
            synchronized (pendingRequests) {
                try {
                    pendingRequests.wait();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                    open = false;
                }
            }
        }
    }

    private void sendRequests() {
        while (pendingRequests.size() > 0) {
            PendingRequest pendingRequest = null;
            synchronized (pendingRequests) {
                if (pendingRequests.size() > 0) {
                  pendingRequest = pendingRequests.remove(0);
                }
            }
            if (pendingRequest != null) {
                System.err.println("Sending: \n " + pendingRequest.request.toString());
                /*if (udpSocket.isResponsive()) {
                    SmartResponse response = udpSocket.sendRequest(pendingRequest.request, pendingRequest.timeout);
                    Status status = response == null ? Status.ERROR : Status.SUCCESS;
                    pendingRequest.callBack.handleResponse(response, status);
                } else*/ {
                    SmartResponse response = httpContentLoader.sendRequest(pendingRequest.request, pendingRequest.timeout);
                    Status status = response == null ? Status.ERROR : Status.SUCCESS;
                    pendingRequest.callBack.handleResponse(response, status);
                }
            }
        }
    }

    private SmartRequestHeader buildHeader() {
        return SmartRequestHeader.newBuilder()
                .setApi(this.apiVersion)
                .setId(++id)
                .build();
    }

    public void sendRequest(SmartRequest.Builder request, long timeoutMillis, ResponseCallBack callBack) {
        if (!open) {
            throw new RuntimeException("Network is closed.");
        }
        request.setRequestHeader(buildHeader());
        synchronized (pendingRequests) {
            pendingRequests.add(new PendingRequest(request.build(), timeoutMillis, callBack));
            pendingRequests.notify();
        }
    }

    public void close() {
        open = false;
        if (udpSocket != null) {
            udpSocket.close();
        }
        if (httpContentLoader != null) {
            httpContentLoader.shutdown();
        }
        synchronized (pendingRequests) {
            pendingRequests.notify();
        }
    }
}
