package com.redes.audio;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.HashMap;

public class Server {

    private static final int PORT = 8000;
    private static final String FILENAME = "cancion.mp3";

    private static final int CHUNK_SIZE = 4096;
    private static final int TIMEOUT_MS = 500;

    private static final int WINDOW_SIZE = 5;

    public static void main(String[] args) {

        DatagramSocket socket = null;

        try {
            socket = new DatagramSocket(PORT);
            socket.setReuseAddress(true);
            System.out.println("Servidor iniciado en el puerto " + PORT);

            for (;;) {
                byte[] buffer = new byte[1024];
                DatagramPacket requestPacket = new DatagramPacket(buffer, buffer.length);
                socket.receive(requestPacket);

                InetAddress clientDir = requestPacket.getAddress();
                int clientPort = requestPacket.getPort();
                System.out.println("\nSolicitud recibida desde " + clientDir + ":" + clientPort);

                FileInputStream fileInputStream = null;
                try {
                    fileInputStream = new FileInputStream(FILENAME);

                    int base = 0;
                    int nextSeqNum = 0;
                    boolean fileFinished = false;

                    HashMap<Integer, Packet> windowBuffer = new HashMap<>();

                    while (true) {

                        while (nextSeqNum < base + WINDOW_SIZE && !fileFinished) {

                            byte[] fileChunk = new byte[CHUNK_SIZE];
                            int bytesRead = fileInputStream.read(fileChunk);

                            if (bytesRead == -1) {
                                fileFinished = true;
                                break;
                            }

                            byte[] toSend = new byte[bytesRead];
                            System.arraycopy(fileChunk, 0, toSend, 0, bytesRead);

                            Packet dataPacket = new Packet(PacketType.DATA, nextSeqNum, toSend);
                            windowBuffer.put(nextSeqNum, dataPacket);

                            byte[] sendBuffer = dataPacket.pack();
                            DatagramPacket datagramToSend = new DatagramPacket(sendBuffer, sendBuffer.length, clientDir, clientPort);
                            socket.send(datagramToSend);
                            System.out.println("Enviado " + dataPacket.sequenceNumber);

                            nextSeqNum++;
                        }

                        try {
                            socket.setSoTimeout(TIMEOUT_MS);

                            byte[] ackBuffer = new byte[1024];
                            DatagramPacket ackDatagram = new DatagramPacket(ackBuffer, ackBuffer.length);
                            socket.receive(ackDatagram);

                            Packet ackPacket = Packet.unpack(ackDatagram.getData(), ackDatagram.getLength());

                            if (ackPacket.type == PacketType.ACK) {
                                System.out.println("ACK " + ackPacket.sequenceNumber + " recibido.");
                                int ackNum = ackPacket.sequenceNumber;

                                for (int i = base; i < ackNum; i++) {
                                    windowBuffer.remove(i);
                                }
                                base = Math.max(base, ackNum);
                            }

                        } catch (SocketTimeoutException e) {
                            System.out.println("Retransmitiendo ventana desde " + base);
                            for (int i = base; i < nextSeqNum; i++) {
                                Packet packetToResend = windowBuffer.get(i);
                                if (packetToResend != null) {
                                    byte[] resendBuffer = packetToResend.pack();
                                    DatagramPacket d = new DatagramPacket(resendBuffer, resendBuffer.length, clientDir, clientPort);
                                    socket.send(d);
                                    System.out.println("Retransmitido " + packetToResend);
                                }
                            }
                        }

                        if (fileFinished && base == nextSeqNum) {
                            break;
                        }
                    }

                    sendFinPacket(socket, clientDir, clientPort, nextSeqNum);
                    System.out.println("Archivo enviado correctamente.");

                } catch (FileNotFoundException e) {
                    System.err.println("Error: Archivo no encontrado " + FILENAME);
                } catch (Exception e) {
                    System.err.println("Excepción durante la transferencia: " + e.getMessage());
                    e.printStackTrace();
                } finally {
                    if (fileInputStream != null) {
                        try {
                            fileInputStream.close();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }

                socket.setSoTimeout(0);
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        }
    }

    private static void sendFinPacket(DatagramSocket socket, InetAddress address, int port, int seqNum) throws IOException {
        Packet finPacket = new Packet(PacketType.END, seqNum, new byte[0]);
        byte[] finBuffer = finPacket.pack();

        boolean ackReceived = false;
        while (!ackReceived) {
            try {
                System.out.println("Enviando paquete final...");
                socket.send(new DatagramPacket(finBuffer, finBuffer.length, address, port));
                socket.setSoTimeout(TIMEOUT_MS);

                byte[] ackBuffer = new byte[1024];
                DatagramPacket ackDatagram = new DatagramPacket(ackBuffer, ackBuffer.length);
                socket.receive(ackDatagram);

                Packet ackPacket = Packet.unpack(ackDatagram.getData(), ackDatagram.getLength());
                if (ackPacket.type == PacketType.ACK && ackPacket.sequenceNumber == seqNum) {
                    System.out.println("ACK final recibido.");
                    ackReceived = true;
                }
            } catch (SocketTimeoutException e) {
                System.out.println("Reenviando paquete final...");
            }
        }
    }
}
