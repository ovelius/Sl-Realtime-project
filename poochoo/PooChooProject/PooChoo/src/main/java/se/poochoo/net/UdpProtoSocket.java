package se.poochoo.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import android.util.SparseArray;

import se.poochoo.proto.Messages;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

public class UdpProtoSocket extends Thread {

    public static boolean DEBUG_TO_STDERR = false;
    private static final int BUFFER_SIZE = 8129;
    public static final String REMOTE_HOST = "anka.locutus.se";
    public static final int REMOTE_UDP_PORT = 1194;

    private SparseArray<Thread> pendingRequests;
    private SparseArray<SmartResponse> pendingResponses;
    private final int remotePort;
    private final InetAddress remoteHost;
    private DatagramPacket packet;
    private byte[] packetBuffer;
    private final DatagramSocket socket;
    private boolean open;
    private boolean responsive = true;

    /**
     * Use this class like this:
     * UdpProtoSocket socket = new UdpProtoSocket();
     * socket.start();
     *
     * Then make requests to it:
     *
     * SmartResponse response = socket.sendRequest(request, 8000);
     *
     * @throws SocketException
     * @throws UnknownHostException
     */
    public UdpProtoSocket() throws SocketException, UnknownHostException {
        this(REMOTE_HOST, REMOTE_UDP_PORT);
    }

    public UdpProtoSocket(String address, int port) throws SocketException, UnknownHostException {
        try {
            remotePort = port;
            remoteHost = InetAddress.getByName(address);
            socket = new DatagramSocket();
            packetBuffer = new byte[BUFFER_SIZE];
            packet = new DatagramPacket(packetBuffer, packetBuffer.length);
            pendingRequests = new SparseArray<Thread>();
            pendingResponses = new SparseArray<SmartResponse>();
            open = true;
            start();
        } catch (SocketException e) {
            throw e;
        }
    }

    public SmartResponse sendRequest(SmartRequest request, long timeoutMillis) {
        try {
            if (DEBUG_TO_STDERR) {
                System.err.println("Sending: \n " + request.toString());
            }
            byte[] data = request.toByteArray();
            int id = request.getRequestHeader().getId();
            Thread currentThread = pendingRequests.get(id);
            if (currentThread != null) {
                currentThread.interrupt();
                pendingRequests.remove(id);
            }
            pendingRequests.put(id, Thread.currentThread());

            socket.send(new DatagramPacket(data, data.length, remoteHost, remotePort));
            return waitForResponse(id, timeoutMillis);
        } catch (java.net.SocketException e) {

        } catch (UnknownHostException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    /* Not implemented
    public void sendPing(final int api) {
        new Thread() {
            public void run() {
                RequestData pingRequest = RequestData.newBuilder()
                        .setApi(api)
                        .setRequestType(RequestType.PING)
                        .setId(Integer.MAX_VALUE)
                        .build();
                sendRequest(pingRequest, 2000);
            }
        }.start();
    }*/

    private SmartResponse waitForResponse(int id, long timeoutMillis) {
        try {
            synchronized (pendingRequests) {
                pendingRequests.wait(timeoutMillis);
            }
        } catch (InterruptedException e) {
            SmartResponse data = pendingResponses.get(id);
            responsive = data != null;
            return data;
        }
        pendingRequests.remove(id);
        // Timeout, mark socket as non responsive.
        responsive = false;
        return null;
    }

    public void close() {
        open = false;
        socket.close();
    }

    @Override
    public void run() {
        while (open) {
            try {
                socket.receive(packet);
                byte[] actual = new byte[packet.getLength()];
                System.arraycopy(packetBuffer, 0, actual, 0, actual.length);
                SmartResponse responseData = SmartResponse.parseFrom(actual);
                if (DEBUG_TO_STDERR) {
                    System.err.println("Read: \n " + responseData.toString());
                }
                Integer id = responseData.getRequestHeader().getId();
                Thread waitingThread = pendingRequests.get(id);
                if (waitingThread != null) {
                    pendingRequests.remove(id);
                    pendingResponses.put(responseData.getRequestHeader().getId(), responseData);
                    waitingThread.interrupt();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static SmartResponse testReponseData;
    public static void addResponseForTest(SmartResponse responseData) {
        testReponseData = responseData;
    }

    public boolean isResponsive() {
        return responsive;
    }
}
