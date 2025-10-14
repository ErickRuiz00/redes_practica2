package com.redes.audio;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

public class Server {

    public static void main(String[] args) {
        try {
            final int port = 8000;
            DatagramSocket socket = new DatagramSocket(port);
            socket.setReuseAddress(true);

            System.out.println("Servidor iniciado en el puerto " + port);

            for (;;) {
                byte[] b = new byte[65535];
                DatagramPacket packet = new DatagramPacket(b, b.length);
                socket.receive(packet);

                final String request = new String(packet.getData(), 0, packet.getLength());

                System.out.println("Solicitud recibida, enviando archivo... " + request);
            }
        } catch (IOException e) {
        }
    }
}
