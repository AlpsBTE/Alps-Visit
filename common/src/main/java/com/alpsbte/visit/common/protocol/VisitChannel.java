package com.alpsbte.visit.common.protocol;

/**
 * The plugin messaging channel used between the Alps-Visit proxy and server plugins.
 */
public final class VisitChannel {
    private VisitChannel() {}

    public static final String NAMESPACE = "alpsbte";
    public static final String NAME = "visit";
    public static final String ID = NAMESPACE + ":" + NAME;
}
