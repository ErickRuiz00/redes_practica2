package com.redes.audio;

import java.nio.ByteBuffer;


public class Packet {
    public PacketType type;
    public int sequenceNumber;
    public byte[] data;
    
    public Packet(PacketType type, int sequenceNumber, byte[] data) {
        this.sequenceNumber = sequenceNumber;
        this.data = data;
        this.type = type;
    }
    
    public byte[] pack() {
        ByteBuffer buffer = ByteBuffer.allocate(Integer.BYTES + Integer.BYTES + data.length);
        buffer.putInt(type.getValue());
        buffer.putInt(sequenceNumber);
        buffer.put(data);
        return buffer.array();
    }
    
    public static Packet unpack(byte[] data, int len) {
        ByteBuffer buffer = ByteBuffer.wrap(data, 0, len);
        
        int typeValue = buffer.getInt();
        PacketType type = PacketType.fromInt(typeValue);
        
        int sequenceNumber = buffer.getInt();
        
        byte[] remaining = new byte[buffer.remaining()];
        buffer.get(remaining);
        
        return new Packet(type, sequenceNumber, remaining);
    }
}
