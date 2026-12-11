package com.craft.transformers.groundbridge;

public enum DataCoreType {
    SPACE_BRIDGE("space_bridge", 0x5FEEEE),
    LEVELER("leveler", 0x61C37B),
    RANGE("range", 0x7C65EA);

    private final String id;
    private final int color;

    DataCoreType(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public int getColor() {
        return color;
    }
}
