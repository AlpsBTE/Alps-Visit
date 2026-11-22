package com.alpsbte.visit.paper.data;

import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.common.model.WarpSnapshot;
import org.jetbrains.annotations.NotNull;

/**
 * This server's copy of all warps and cities, received from the proxy.
 */
public final class WarpCache {
    private volatile WarpIndex index = new WarpIndex(WarpSnapshot.EMPTY);
    private volatile boolean loaded;

    public @NotNull WarpIndex index() {
        return index;
    }

    /**
     * @return whether a snapshot was received since the server started
     */
    public boolean isLoaded() {
        return loaded;
    }

    public long version() {
        return loaded ? index.version() : -1;
    }

    public void update(@NotNull WarpSnapshot snapshot) {
        index = new WarpIndex(snapshot);
        loaded = true;
    }

    /**
     * Marks the copy as outdated so the next player join requests a fresh one.
     */
    public void invalidate() {
        loaded = false;
    }
}
