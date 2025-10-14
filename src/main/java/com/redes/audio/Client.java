package com.redes.audio;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class Client {

    public static void main(String[] args) {
        final String testMsg = "Mensaje de prueba";
        try {
            final int port = 8000;
            final String host = "127.0.0.1";

            InetAddress dst = InetAddress.getByName(host);

            DatagramSocket socket = new DatagramSocket();

            byte[] binaryMsg = testMsg.getBytes();
            DatagramPacket packet = new DatagramPacket(binaryMsg, binaryMsg.length, dst, port);
            socket.send(packet);
        } catch (Exception e) {
        }
    }

}
