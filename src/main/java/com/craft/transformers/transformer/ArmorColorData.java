package com.craft.transformers.transformer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record ArmorColorData(int primaryRgb, int secondaryRgb) {
    public static final Codec<ArmorColorData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("primary").forGetter(ArmorColorData::primaryRgb),
            Codec.INT.fieldOf("secondary").forGetter(ArmorColorData::secondaryRgb)
    ).apply(inst, ArmorColorData::new));

    public static final StreamCodec<ByteBuf, ArmorColorData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArmorColorData::primaryRgb,
            ByteBufCodecs.VAR_INT, ArmorColorData::secondaryRgb,
            ArmorColorData::new
    );

    public int getPrimaryArgb() {
        return 0xFF000000 | (primaryRgb & 0xFFFFFF);
    }

    public int getSecondaryArgb() {
        return 0xFF000000 | (secondaryRgb & 0xFFFFFF);
    }
}
