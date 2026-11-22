package com.alpsbte.visit.common.protocol;

/**
 * Editable properties of a city.
 */
public enum CityField {
    /** Value: new unique name. */
    NAME,
    /** Value: new display name. */
    DISPLAY_NAME,
    /** Value: area code. All warps of the city are moved along. */
    AREA,
    /** Value: name of a warp of this city, or empty to unset. */
    MAIN_WARP,
    /** Value: {@code MATERIAL} or {@code head(<id>)}, or empty for the default item. */
    ITEM
}
