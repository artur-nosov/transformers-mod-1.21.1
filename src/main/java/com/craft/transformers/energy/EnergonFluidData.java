package com.craft.transformers.energy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record EnergonFluidData(int blueMb, int redMb, int capacity) {
    public static final EnergonFluidData EMPTY = new EnergonFluidData(0, 0, 2000);

    public static final Codec<EnergonFluidData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("blue").forGetter(EnergonFluidData::blueMb),
            Codec.INT.fieldOf("red").forGetter(EnergonFluidData::redMb),
            Codec.INT.fieldOf("capacity").forGetter(EnergonFluidData::capacity)
    ).apply(inst, EnergonFluidData::new));

    public static final StreamCodec<ByteBuf, EnergonFluidData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EnergonFluidData::blueMb,
            ByteBufCodecs.VAR_INT, EnergonFluidData::redMb,
            ByteBufCodecs.VAR_INT, EnergonFluidData::capacity,
            EnergonFluidData::new
    );

    public int totalMb() {
        return blueMb + redMb;
    }

    public boolean isEmpty() {
        return totalMb() <= 0;
    }

    public boolean isFull() {
        return totalMb() >= capacity;
    }

    public float fillRatio() {
        return capacity <= 0 ? 0.0F : Math.min(1.0F, (float) totalMb() / capacity);
    }

    public float getEnergyPerMb() {
        int total = totalMb();
        if (total <= 0) return 5.0F;
        // Blue Energon = 5 EmB/mB, Red Energon = 10 EmB/mB (matches 1.7.10 RedEnergon 2x value!)
        return (blueMb * 5.0F + redMb * 10.0F) / total;
    }

    public int getBlendedRgb() {
        int total = totalMb();
        if (total <= 0) return 0x0080FF;
        float redFrac = (float) redMb / total;
        int r = Math.round(0x00 * (1.0F - redFrac) + 0xFF * redFrac);
        int g = Math.round(0x80 * (1.0F - redFrac) + 0x18 * redFrac);
        int b = Math.round(0xFF * (1.0F - redFrac) + 0x18 * redFrac);
        return (r << 16) | (g << 8) | b;
    }

    public EnergonFluidData withAdded(int addBlue, int addRed) {
        int free = Math.max(0, capacity - totalMb());
        int bTaken = Math.min(free, Math.max(0, addBlue));
        free -= bTaken;
        int rTaken = Math.min(free, Math.max(0, addRed));
        return new EnergonFluidData(blueMb + bTaken, redMb + rTaken, capacity);
    }

    public EnergonFluidData withDrained(int drainAmount) {
        int total = totalMb();
        if (total <= 0 || drainAmount <= 0) return this;
        int actual = Math.min(total, drainAmount);
        int drainRed = Math.round((float) actual * redMb / total);
        int drainBlue = actual - drainRed;
        if (drainBlue > blueMb) {
            drainRed += (drainBlue - blueMb);
            drainBlue = blueMb;
        }
        if (drainRed > redMb) {
            drainBlue += (drainRed - redMb);
            drainRed = redMb;
        }
        return new EnergonFluidData(Math.max(0, blueMb - drainBlue), Math.max(0, redMb - drainRed), capacity);
    }
}
