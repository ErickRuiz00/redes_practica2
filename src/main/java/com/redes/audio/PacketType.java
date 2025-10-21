package com.redes.audio;

public enum PacketType {
    DATA(1),
    ACK(2),
    END(3);
    
    private final int value;
    
    PacketType(int value) {
        this.value = value;
    }
    
    public int getValue() {
        return this.value;
    }
    
    public static PacketType fromInt(int value) {
        for (PacketType type : values()) {
            if (type.getValue() == value) {
                return type;
            }
        }
        
        return PacketType.END;
    }
}
