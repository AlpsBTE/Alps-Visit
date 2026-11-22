package com.alpsbte.visit.common.protocol;

/**
 * Editable properties of a warp.
 */
public enum WarpField {
    /** Value: new unique name. */
    NAME,
    /** Value: new display name. */
    DISPLAY_NAME,
    /** Value: area code (see {@link com.alpsbte.visit.common.model.Area#code()}). Removes the warp from its city if the city lies elsewhere. */
    AREA,
    /** Value: city name, or empty to remove the warp from its city. The warp adopts the city's area. */
    CITY,
    /** Value: {@code MATERIAL} or {@code head(<id>)}, or empty for the default item. */
    ITEM,
    /** Value: ignored, the location sent along with the message is used. */
    LOCATION
}
