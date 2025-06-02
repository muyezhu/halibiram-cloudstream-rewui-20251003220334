package com.lagradost.cloudstream3.exceptions

/**
 * Exception thrown when content fails to load from extractors
 */
class ErrorLoadingException : Exception {
    constructor(message: String) : super(message)
    constructor(message: String, cause: Throwable?) : super(message, cause)
    constructor(cause: Throwable?) : super(cause)
}
