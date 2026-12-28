package com.otectus.holycraft.church;

/**
 * How a church site is described to a player: the single word that comes out of the two
 * fields the site actually stores. Nothing is persisted in this shape.
 */
public enum ChurchDerivedStatus {
    RECOGNIZED("recognized"),
    DEDICATED("dedicated"),
    NEEDS_REVALIDATION("needs_revalidation"),
    INVALID("invalid");

    private final String name;

    ChurchDerivedStatus(String name) {
        this.name = name;
    }

    public String getSerializedName() {
        return this.name;
    }

    /** Lang key for the status line shown by the church commands and the altar hook. */
    public String messageKey() {
        return "holycraft.church.status." + this.name;
    }
}
