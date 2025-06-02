package com.lagradost.cloudstream3.subtitles

/**
 * Defines the origin of a subtitle resource.
 */
enum class SubtitleOrigin {
    /** Subtitle loaded from a direct URL. */
    URL,

    /** Subtitle loaded from a downloaded file (e.g., from a ZIP archive or local storage). */
    DOWNLOADED_FILE,

    /** Subtitle embedded within the video stream. */
    EMBEDDED,

    /** Subtitle from a local file selected by the user. */
    LOCAL_FILE,

    /** Origin is unknown or not specified. */
    UNKNOWN
}
