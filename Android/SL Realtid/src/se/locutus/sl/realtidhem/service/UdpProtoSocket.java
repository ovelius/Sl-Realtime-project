package se.locutus.sl.realtidhem.service;

import static se.locutus.sl.realtidhem.service.UpdateService.Log;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import android.util.SparseArray;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;

public class UdpProtoSocket extends Thread {

  public static boolean DEBUG_TO_STDERR = false;
  private static final int BUFFER_SIZE = 8129;

  private SparseArray<Thread> pendingRequests;
  private SparseArray<ResponseData> pendingResponses;
  private final int remotePort;
  private final InetAddress remoteHost;
  private DatagramPacket packet;
  private byte[] packetBuffer;
  private final DatagramSocket socket;
  private boolean open;
  private boolean responsive = true;

  public UdpProtoSocket(String address, int port) throws SocketException, UnknownHostException {
    try {
      remotePort = port;
      remoteHost = InetAddress.getByName(address);
      socket = new DatagramSocket();
      packetBuffer = new byte[BUFFER_SIZE];
      packet = new DatagramPacket(packetBuffer, packetBuffer.length);
      Log("Created DatagramSocket at " + socket.getLocalAddress() + ":" + socket.getLocalPort());
      pendingRequests = new SparseArray<Thread>();
      pendingResponses = new SparseArray<ResponseData>();
      open = true;
      start();
    } catch (SocketException e) {
      throw e;
    }
  }

  public ResponseData sendRequest(RequestData request, long timeoutMillis) {
    try {
      if (DEBUG_TO_STDERR) {
        System.err.println("Sending: \n " + request.toString());
      }
      if (testReponseData != null) {
        ResponseData temp = testReponseData; 
        testReponseData = null;
        if (temp.getId() == -1) {
          return null;
        } else {
          return temp;
        }
      }
      byte[] data = request.toByteArray();

      int id = request.getId();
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
  }

  private ResponseData waitForResponse(Integer id, long timeoutMillis) {
    try {
      synchronized (pendingRequests) {
        pendingRequests.wait(timeoutMillis);
      }
    } catch (InterruptedException e) {
      ResponseData data = pendingResponses.get(id);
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
        ResponseData responseData = ResponseData.parseFrom(actual);
        if (DEBUG_TO_STDERR) {
          System.err.println("Read: \n " + responseData.toString());
        }
        Integer id = responseData.getId();
        Thread waitingThread = pendingRequests.get(id);
        if (waitingThread != null) {
          pendingRequests.remove(id);
          pendingResponses.put(responseData.getId(), responseData);
          waitingThread.interrupt();
        }
      } catch (Exception e) {
        e.printStackTrace();
      }
    }
  }

  private static ResponseData testReponseData;
  public static void addResponseForTest(ResponseData responseData) {
    testReponseData = responseData;
  }
  public static void failNextRequestForTest()  {
    testReponseData = ResponseData.newBuilder().setId(-1).build();
  }

  public boolean isResponsive() {
    return responsive;
  }
}
