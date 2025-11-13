package com.redes.audio;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import javazoom.jl.player.Player;

public class Client {

    private static final int SERVER_PORT = 8000;
    private static final String SERVER_HOST = "127.0.0.1";
    private static final String OUTPUT_FILENAME = "cancion_recibida.mp3";

    private static final int BUFFER_SIZE = 4096 + 100;

    public static void main(String[] args) {

        DatagramSocket socket = null;
        FileOutputStream fileOutputStream = null;

        try {
            socket = new DatagramSocket();
            fileOutputStream = new FileOutputStream(OUTPUT_FILENAME);

            InetAddress serverAddress = InetAddress.getByName(SERVER_HOST);

            byte[] requestMsg = "dame la cancion".getBytes();
            DatagramPacket requestPacket = new DatagramPacket(requestMsg, requestMsg.length, serverAddress, SERVER_PORT);
            socket.send(requestPacket);
            System.out.println("➡️  Solicitud de archivo enviada al servidor.");

            int expectedSeqNum = 0;

            byte[] receiveBuffer = new byte[BUFFER_SIZE];

            while (true) {
                DatagramPacket receivedDatagram = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.receive(receivedDatagram);
                byte[] cleanData = new byte[receivedDatagram.getLength()];
                System.arraycopy(receivedDatagram.getData(), 0, cleanData, 0, receivedDatagram.getLength());
                Packet receivedPacket = Packet.unpack(cleanData, cleanData.length);

                System.out.println("📨 Recibido " + receivedPacket);

                if (receivedPacket.type == PacketType.DATA && receivedPacket.sequenceNumber == expectedSeqNum) {

                    fileOutputStream.write(receivedPacket.data);

                    sendAck(socket, serverAddress, SERVER_PORT, expectedSeqNum + 1);

                    expectedSeqNum++;

                } else if (receivedPacket.type == PacketType.END) {
                    sendAck(socket, serverAddress, SERVER_PORT, receivedPacket.sequenceNumber);
                    System.out.println("✅ Transmisión finalizada. ACK final enviado.");
                    break; 

                } else {
                    System.out.println("⚠️ Paquete no esperado (Seq " + receivedPacket.sequenceNumber + "). Descartando.");
                    sendAck(socket, serverAddress, SERVER_PORT, expectedSeqNum);
                }
            } 

            System.out.println("Archivo '" + OUTPUT_FILENAME + "' guardado exitosamente.");

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (fileOutputStream != null) {
                try {
                    fileOutputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }

            System.out.println("Iniciando reproduccion");
            playAudio();
        }
    }

    private static void sendAck(DatagramSocket socket, InetAddress address, int port, int ackNum) throws IOException {
        Packet ackPacket = new Packet(PacketType.ACK, ackNum, new byte[0]); // ACK no lleva datos
        byte[] ackBuffer = ackPacket.pack();

        DatagramPacket datagramToSend = new DatagramPacket(ackBuffer, ackBuffer.length, address, port);
        socket.send(datagramToSend);
        System.out.println("⬅️  Enviado ACK " + ackNum);
    }

    private static void playAudio() {
        try (FileInputStream fis = new FileInputStream(OUTPUT_FILENAME)) {
            Player player = new Player(fis);
            player.play();

            player.close();
        } catch (Exception e) {
            System.out.println("No se pudo reproducir el audio " + e);
        }
    }
}
