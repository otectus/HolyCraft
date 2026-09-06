package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What kind of act a rite definition describes. A sacrament representation ends by writing a
 * permanent record onto a faith profile; a dedication ends by changing the state of a church
 * site. The engine is the same either way; only the terminal server step differs.
 */
public enum RiteType implements StringRepresentable {
    SACRAMENT_REPRESENTATION("sacrament_representation"),
    DEDICATION("dedication");

    public static final Codec<RiteType> CODEC = StringRepresentable.fromEnum(RiteType::values);

    private final String name;

    RiteType(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
