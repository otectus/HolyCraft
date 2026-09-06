package com.otectus.holycraft.church;

import javax.annotation.Nullable;

/**
 * Whether the enclosure a church site was recognized from still stands. It is orthogonal to
 * dedication: a damaged building is still a dedicated one, its liturgical use only suspended
 * until the walls are repaired and the sweep validates it again.
 */
public enum ChurchStructureStatus {
    VALID("valid"),
    NEEDS_REVALIDATION("needs_revalidation"),
    INVALID("invalid");

    private final String name;

    ChurchStructureStatus(String name) {
        this.name = name;
    }

    public String getSerializedName() {
        return this.name;
    }

    /** Reads a stored name back, or nothing at all if this version does not know it. */
    @Nullable
    public static ChurchStructureStatus byName(String name) {
        for (ChurchStructureStatus status : values()) {
            if (status.name.equals(name)) {
                return status;
            }
        }
        return null;
    }
}
