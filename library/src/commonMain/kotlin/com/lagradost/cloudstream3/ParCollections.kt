package com.lagradost.cloudstream3

import com.lagradost.cloudstream3.mvvm.logError
import kotlinx.coroutines.*
import kotlin.coroutines.cancellation.CancellationException

/**
 * Applies the given suspending transformation function [f] to each entry of the map concurrently.
 * This function is suitable for IO-bound operations (like network requests) on map entries.
 * For CPU-bound operations on large maps, consider using parallel streams or other parallel processing techniques.
 * The order of results in the returned list corresponds to the order of entries in the original map's iteration.
 *
 * @param K The type of the map keys.
 * @param V The type of the map values.
 * @param R The type of elements in the resulting list.
 * @param f A suspending function that takes a map entry and returns a transformed value of type [R].
 * @return A list containing the results of applying the transformation function to each entry of the map.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Throws(CancellationException::class)
suspend fun <K, V, R> Map<out K, V>.amap(f: suspend (Map.Entry<K, V>) -> R): List<R> =
    coroutineScope {
        ensureActive()
        map { async { f(it) } }.map { it.await() }
    }

/**
 * Applies the given suspending transformation function [f] to each entry of the map concurrently.
 * **Deprecated:** This function uses `runBlocking` and should not be used inside a suspended context
 * as it can lead to deadlocks or performance issues. Use [amap] instead for suspendable contexts.
 *
 * @param K The type of the map keys.
 * @param V The type of the map values.
 * @param R The type of elements in the resulting list.
 * @param f A suspending function that takes a map entry and returns a transformed value of type [R].
 * @return A list containing the results of applying the transformation function to each entry of the map.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Deprecated(
    "This blocks with runBlocking, and should not be used inside a suspended context",
    replaceWith = ReplaceWith("amap(f)", "com.lagradost.cloudstream3.amap")
)
@Throws(CancellationException::class)
fun <K, V, R> Map<out K, V>.apmap(f: suspend (Map.Entry<K, V>) -> R): List<R> = runBlocking {
    map { async { f(it) } }.map { it.await() }
}

/**
 * Applies the given suspending transformation function [f] to each element of the list concurrently.
 * This function is suitable for IO-bound operations (like network requests) on list elements.
 * For CPU-bound operations on large lists, consider using parallel streams or other parallel processing techniques.
 * The order of results in the returned list is preserved from the original list.
 *
 * @param A The type of elements in the source list.
 * @param B The type of elements in the resulting list.
 * @param f A suspending function that takes an element of type [A] and returns a transformed value of type [B].
 * @return A list containing the results of applying the transformation function to each element of the list.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Throws(CancellationException::class)
suspend fun <A, B> List<A>.amap(f: suspend (A) -> B): List<B> =
    coroutineScope {
        ensureActive()
        map { async { f(it) } }.map { it.await() }
    }

/**
 * Applies the given suspending transformation function [f] to each element of the list concurrently.
 * **Deprecated:** This function uses `runBlocking` and should not be used inside a suspended context
 * as it can lead to deadlocks or performance issues. Use [amap] instead for suspendable contexts.
 *
 * @param A The type of elements in the source list.
 * @param B The type of elements in the resulting list.
 * @param f A suspending function that takes an element of type [A] and returns a transformed value of type [B].
 * @return A list containing the results of applying the transformation function to each element of the list.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Deprecated(
    "This blocks with runBlocking, and should not be used inside a suspended context",
    replaceWith = ReplaceWith("amap(f)", "com.lagradost.cloudstream3.amap")
)
@Throws(CancellationException::class)
fun <A, B> List<A>.apmap(f: suspend (A) -> B): List<B> = runBlocking {
    map { async { f(it) } }.map { it.await() }
}

/**
 * Applies the given suspending transformation function [f] to each element of the list along with its index concurrently.
 * **Deprecated:** This function uses `runBlocking` and should not be used inside a suspended context
 * as it can lead to deadlocks or performance issues. Use [amapIndexed] instead for suspendable contexts.
 *
 * @param A The type of elements in the source list.
 * @param B The type of elements in the resulting list.
 * @param f A suspending function that takes the index and an element of type [A], and returns a transformed value of type [B].
 * @return A list containing the results of applying the transformation function to each element of the list.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Deprecated(
    "This blocks with runBlocking, and should not be used inside a suspended context",
    replaceWith = ReplaceWith("amapIndexed(f)", "com.lagradost.cloudstream3.amapIndexed")
)
@Throws(CancellationException::class)
fun <A, B> List<A>.apmapIndexed(f: suspend (index: Int, A) -> B): List<B> = runBlocking {
    mapIndexed { index, a -> async { f(index, a) } }.map { it.await() }
}

/**
 * Applies the given suspending transformation function [f] to each element of the list along with its index concurrently.
 * This function is suitable for IO-bound operations. For CPU-bound operations on large lists, consider other parallel processing techniques.
 * The order of results in the returned list is preserved from the original list.
 *
 * @param A The type of elements in the source list.
 * @param B The type of elements in the resulting list.
 * @param f A suspending function that takes the index and an element of type [A], and returns a transformed value of type [B].
 * @return A list containing the results of applying the transformation function to each element of the list.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Throws(CancellationException::class)
suspend fun <A, B> List<A>.amapIndexed(f: suspend (index: Int, A) -> B): List<B> =
    coroutineScope {
        ensureActive()
        mapIndexed { index, a -> async { f(index, a) } }.map { it.await() }
    }

/**
 * Executes multiple suspending transformation functions concurrently and returns a list of their results.
 * **Deprecated:** This function uses `runBlocking` and should not be used inside a suspended context
 * as it can lead to deadlocks or performance issues. Use [runAllAsync] instead for suspendable contexts.
 *
 * Each function in [transforms] is invoked asynchronously. If a function throws an exception,
 * its corresponding result in the returned list will be null.
 *
 * @param R The type of the result produced by each transformation function.
 * @param transforms Vararg of suspending functions, each returning a value of type [R].
 * @return A list of nullable results of type [R]. The order corresponds to the input [transforms].
 *         An element is null if its corresponding transform threw an exception.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Deprecated(
    "This blocks with runBlocking, and should not be used inside a suspended context",
    replaceWith = ReplaceWith("runAllAsync(transforms)", "com.lagradost.cloudstream3.runAllAsync")
)
@Throws(CancellationException::class)
fun <R> argamap(
    vararg transforms: suspend () -> R,
) : List<R?> = runBlocking {
    transforms.map {
        async {
            try {
                it.invoke()
            } catch (e: Exception) {
                logError(e)
                null
            }
        }
    }.map { it.await() }
}

/**
 * Executes multiple suspending transformation functions concurrently within the current coroutine scope
 * and returns a list of their results.
 *
 * Each function in [transforms] is invoked asynchronously. If a function throws an exception,
 * its corresponding result in the returned list will be null. Errors are logged using [logError].
 *
 * @param R The type of the result produced by each transformation function.
 * @param transforms Vararg of suspending functions, each returning a value of type [R].
 * @return A list of nullable results of type [R]. The order corresponds to the input [transforms].
 *         An element is null if its corresponding transform threw an exception.
 * @throws CancellationException if the coroutine scope is cancelled.
 */
@Throws(CancellationException::class)
suspend fun <R> runAllAsync(
    vararg transforms: suspend () -> R,
) : List<R?> = coroutineScope {
    ensureActive()
    transforms.map { fn ->
        async {
            try {
                fn.invoke()
            } catch (e: Exception) {
                logError(e)
                null
            }
        }
    }.map { it.await() }
}