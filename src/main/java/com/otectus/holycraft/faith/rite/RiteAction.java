package com.otectus.holycraft.faith.rite;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What a step asks for. The two player actions are a spoken confirmation and the use of the
 * rite's fixture; the two server actions are the only things a rite is ever allowed to write.
 */
public enum RiteAction implements StringRepresentable {
    CONFIRM("confirm"),
    USE_FIXTURE("use_fixture"),
    CREATE_SACRAMENT_RECORD("create_sacrament_record"),
    UPDATE_SITE_STATE("update_site_state");

    public static final Codec<RiteAction> CODEC = StringRepresentable.fromEnum(RiteAction::values);

    private final String name;

    RiteAction(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
