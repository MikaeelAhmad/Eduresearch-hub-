package com.eduresearchhub.app

/**
 * Returns a positive ID not already present in [usedIds], adding it to that set.
 * The timestamp parameter is injectable so collision handling can be unit-tested.
 */
internal fun nextAvailableDraftId(
    usedIds: MutableSet<Long>,
    nowMillis: Long = System.currentTimeMillis()
): Long {
    var candidate = nowMillis.coerceAtLeast(1L)
    while (!usedIds.add(candidate)) {
        if (candidate == Long.MAX_VALUE) candidate = 1L else candidate++
    }
    return candidate
}
