package com.redes.audio;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.Scanner;
import javazoom.jl.player.AudioDevice;
import javazoom.jl.player.JavaSoundAudioDevice;
import javazoom.jl.player.advanced.AdvancedPlayer;
import javazoom.jl.player.advanced.PlaybackEvent;
import javazoom.jl.player.advanced.PlaybackListener;

public class Client {

    private static final int SERVER_PORT = 8000;
    private static final String SERVER_HOST = "127.0.0.1";
    private static final String OUTPUT_FILENAME = "cancion_recibida.mp3";

    private static final int BUFFER_SIZE = 4096 + 100;

    private static int currentFrame = 0;
    private static AdvancedPlayer player;
    private static Thread playerThread;
    private static JavaSoundAudioDevice audioDevice;
    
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

            playAudio(0);

            handleCommands();
        }
    }

    private static void sendAck(DatagramSocket socket, InetAddress address, int port, int ackNum) throws IOException {
        Packet ackPacket = new Packet(PacketType.ACK, ackNum, new byte[0]); // ACK no lleva datos
        byte[] ackBuffer = ackPacket.pack();

        DatagramPacket datagramToSend = new DatagramPacket(ackBuffer, ackBuffer.length, address, port);
        socket.send(datagramToSend);
        System.out.println("⬅️  Enviado ACK " + ackNum);
    }

    private static void playAudio(int frame) {
        System.out.println("Reproduciendo desde el frame " + frame);
        playerThread = new Thread(() -> {
            try {
                FileInputStream fis = new FileInputStream(OUTPUT_FILENAME);
                BufferedInputStream bis = new BufferedInputStream(fis);
                audioDevice = new JavaSoundAudioDevice();
                player = new AdvancedPlayer(bis, audioDevice);
                
                player.play(frame, Integer.MAX_VALUE);
            } catch (Exception e) {
            }
        });
        
        playerThread.start();
    }

    private static void handleCommands() {
        Scanner scanner = new Scanner(System.in);
        boolean isPaused = false;

        while (true) {
            String input = scanner.nextLine();
            
            if (input.equalsIgnoreCase("p")) {
                if (!isPaused) {
                    isPaused = true;
                    System.out.println("Pausando reproduccion");
                    
                    if (player != null && audioDevice != null) {
                        int milisecondsPlayed = audioDevice.getPosition();
                        int framesPlayed = (int)(milisecondsPlayed / 26.12);
                        
                        currentFrame += framesPlayed;
                        
                        player.close();
                    }
                } else {
                    isPaused = false;
                    System.out.println("Reanudando reproduccion");
                    playAudio(currentFrame);
                }
                
            }
        }
    }
}
