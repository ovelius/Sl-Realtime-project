package se.locutus.sl.realtidhem.service;

import static se.locutus.sl.realtidhem.service.UpdateService.Log;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import android.util.SparseArray;

import com.google.protobuf.InvalidProtocolBufferException;

import se.locutus.proto.Messages;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;

public class UdpProtoSocket extends Thread {

  public static boolean DEBUG_TO_STDERR = false;

  private SparseArray<Thread> pendingRequests;
  private SparseArray<ResponseData> pendingResponses;
  private final int remotePort;
  private final InetAddress remoteHost;
  private DatagramPacket packet;
  private byte[] packetBuffer;
  private final DatagramSocket socket;
  private boolean open;

  public UdpProtoSocket(String address, int port) throws SocketException, UnknownHostException {
    try {
      remotePort = port;
      remoteHost = InetAddress.getByName(address);
      socket = new DatagramSocket();
      packetBuffer = new byte[1024];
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
      byte[] data = request.toByteArray();
      byte[] dataWithSize = new byte[data.length + 2];
      dataWithSize[0] = (byte)((data.length & 0xff00) >> 8);
      dataWithSize[1] = (byte)(data.length & 0xff);
      System.arraycopy(data, 0, dataWithSize, 2, data.length);

      int id = request.getId();
      Thread currentThread = pendingRequests.get(id);
      if (currentThread != null) {
        currentThread.interrupt();
        pendingRequests.remove(id);
      }
      pendingRequests.put(id, Thread.currentThread());

      socket.send(new DatagramPacket(dataWithSize, 
          dataWithSize.length, remoteHost, remotePort));
      return waitForResponse(id, timeoutMillis);
    } catch (java.net.SocketException e) {

    } catch (UnknownHostException e) {
      e.printStackTrace();
    } catch (IOException e) {
      e.printStackTrace();
    }
    return null;
  }

  private ResponseData waitForResponse(Integer id, long timeoutMillis) {
    try {
      synchronized (pendingRequests) {
        pendingRequests.wait(timeoutMillis);
      }
    } catch (InterruptedException e) {
      return pendingResponses.get(id);
    }
    pendingRequests.remove(id);
    return null;
  }

  public static RequestData byteArrayToRequestData(byte[] array) throws InvalidProtocolBufferException {
    int size = (array[0] << 8) + array[1];
    byte[] buffer = new byte[size];
    System.arraycopy(array, 2, buffer, 0, size);
    return Messages.RequestData.parseFrom(buffer);
  }

  public static ResponseData byteArrayToResponseData(byte[] array) throws InvalidProtocolBufferException {
    int size = (array[0] << 8) + array[1];
    byte[] buffer = new byte[size];
    System.arraycopy(array, 2, buffer, 0, size);
    return Messages.ResponseData.parseFrom(buffer);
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
        byte[] packetBuffer = packet.getData();
        ResponseData responseData =  byteArrayToResponseData(packetBuffer);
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
}
