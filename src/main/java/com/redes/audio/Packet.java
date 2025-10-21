package com.redes.audio;

import java.nio.ByteBuffer;

public class Packet {
    public int sequenceNumber;
    public byte[] data;
    
    public Packet(int sequenceNumber, byte[] data) {
        this.sequenceNumber = sequenceNumber;
        this.data = data;
    }
    
    public byte[] pack() {
        ByteBuffer buffer = ByteBuffer.allocate(Integer.SIZE + data.length);
        buffer.putInt(sequenceNumber);
        buffer.put(data);
        return buffer.array();
    }
    
    public static Packet unpack(byte[] data, int len) {
        ByteBuffer buffer = ByteBuffer.wrap(data, 0, len);
        
        int sequenceNumber = buffer.getInt();
        byte[] remaining = new byte[buffer.remaining()];
        buffer.get(remaining);
        
        return new Packet(sequenceNumber, remaining);
    }
}
