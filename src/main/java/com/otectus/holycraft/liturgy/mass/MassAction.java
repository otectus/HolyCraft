package com.otectus.holycraft.liturgy.mass;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** What a step asks of whoever it belongs to. */
public enum MassAction implements StringRepresentable {
    CONFIRM("confirm"),
    USE_FIXTURE("use_fixture"),
    PLACE_GIFT("place_gift"),
    RECEIVE_COMMUNION("receive_communion"),
    CONSECRATE("consecrate"),
    CONCLUDE("conclude");

    public static final Codec<MassAction> CODEC = StringRepresentable.fromEnum(MassAction::values);

    private final String name;

    MassAction(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
