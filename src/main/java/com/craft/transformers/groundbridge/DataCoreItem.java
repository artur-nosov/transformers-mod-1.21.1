package com.craft.transformers.groundbridge;

import net.minecraft.world.item.Item;

public class DataCoreItem extends Item {
    private final DataCoreType coreType;

    public DataCoreItem(DataCoreType coreType, Properties properties) {
        super(properties);
        this.coreType = coreType;
    }

    public DataCoreType getCoreType() {
        return coreType;
    }
}
