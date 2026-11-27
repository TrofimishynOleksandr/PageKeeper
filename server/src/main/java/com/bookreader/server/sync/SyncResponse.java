package com.bookreader.server.sync;

import java.util.List;

/**
 * Changes the device should apply locally.
 *
 * @param serverTime value to send as lastSyncAt next time
 */
public record SyncResponse(long serverTime, List<BookSyncDto> books, List<BookmarkSyncDto> bookmarks) {
}
