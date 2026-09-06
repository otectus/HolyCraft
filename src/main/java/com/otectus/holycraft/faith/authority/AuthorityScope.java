package com.otectus.holycraft.faith.authority;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * The kinds of act an authority resolver is asked about. They are separate scopes because
 * they are separate questions: who may bless an object, who may baptise, who may
 * dedicate a church, and who may celebrate a Mass are not answered together in canon law
 * and are not answered together here.
 */
public enum AuthorityScope implements StringRepresentable {
    BLESSING("blessing"),
    BAPTISM("baptism"),
    DEDICATION("dedication"),
    /** Who may celebrate a Mass, asked of the celebrant before a celebration begins. */
    EUCHARIST("eucharist"),
    /** Who may minister a Confirmation, asked of the minister before the rite begins. */
    CONFIRMATION("confirmation"),
    /** Who may hear a Penance, asked of the minister before the rite begins. */
    PENANCE("penance"),
    /** Who may anoint the sick, asked of the minister before the rite begins. */
    ANOINTING("anointing"),
    /** Who may assist at a Matrimony as the Church's witness, asked of that minister. */
    MATRIMONY("matrimony"),
    /** Who may ordain, asked of the minister of a Holy Orders rite. */
    HOLY_ORDERS("holy_orders");

    /** So a clergy role definition can name its scopes in JSON. */
    public static final Codec<AuthorityScope> CODEC = StringRepresentable.fromEnum(AuthorityScope::values);

    private final String name;

    AuthorityScope(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
