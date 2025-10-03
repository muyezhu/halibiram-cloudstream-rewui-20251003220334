package com.lagradost.cloudstream3.utils

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.system.measureTimeMillis

/**
 * Performance monitoring and optimization utilities
 */
object PerformanceUtils {
    
    /**
     * Measure and log composable recomposition count
     */
    @Composable
    fun RecompositionCounter(tag: String) {
        if (BuildConfig.DEBUG) {
            val recompositionCount = remember { mutableStateOf(0) }
            recompositionCount.value++
            SideEffect {
                println("[$tag] Recomposition count: ${recompositionCount.value}")
            }
        }
    }
    
    /**
     * Track FPS in debug builds
     */
    @Composable
    fun rememberFrameRate(): State<Float> {
        val frameRate = remember { mutableStateOf(0f) }
        
        if (BuildConfig.DEBUG) {
            LaunchedEffect(Unit) {
                var lastTime = System.currentTimeMillis()
                var frameCount = 0
                
                while (isActive) {
                    delay(16) // ~60 FPS
                    frameCount++
                    
                    val currentTime = System.currentTimeMillis()
                    val deltaTime = currentTime - lastTime
                    
                    if (deltaTime >= 1000) {
                        frameRate.value = frameCount * 1000f / deltaTime
                        frameCount = 0
                        lastTime = currentTime
                    }
                }
            }
        }
        
        return frameRate
    }
    
    /**
     * Debounce user input to prevent excessive operations
     */
    @Composable
    fun <T> rememberDebounce(
        value: T,
        delay: Long = 300L,
        onValueChange: (T) -> Unit
    ) {
        LaunchedEffect(value) {
            delay(delay)
            onValueChange(value)
        }
    }
    
    /**
     * Measure operation performance
     */
    inline fun <T> measurePerformance(
        tag: String,
        operation: () -> T
    ): T {
        val result: T
        val time = measureTimeMillis {
            result = operation()
        }
        if (BuildConfig.DEBUG) {
            println("[$tag] Operation took ${time}ms")
        }
        return result
    }
    
    /**
     * Adaptive quality based on device performance
     */
    @Composable
    fun rememberAdaptiveQuality(): AdaptiveQuality {
        val density = LocalDensity.current
        val view = LocalView.current
        
        return remember {
            val screenDensity = density.density
            val isHighEndDevice = screenDensity >= 2.0f // xhdpi and above
            
            AdaptiveQuality(
                imageQuality = if (isHighEndDevice) ImageQuality.HIGH else ImageQuality.MEDIUM,
                animationEnabled = isHighEndDevice,
                parallaxEnabled = isHighEndDevice,
                blurEnabled = isHighEndDevice
            )
        }
    }
    
    /**
     * Lazy list optimization settings
     */
    object LazyListOptimizations {
        const val PREFETCH_DISTANCE = 2
        const val INITIAL_ITEM_COUNT = 10
        const val PAGE_SIZE = 20
        const val PLACEHOLDER_COUNT = 3
    }
}

data class AdaptiveQuality(
    val imageQuality: ImageQuality,
    val animationEnabled: Boolean,
    val parallaxEnabled: Boolean,
    val blurEnabled: Boolean
)

enum class ImageQuality {
    LOW,
    MEDIUM,
    HIGH
}

/**
 * Extension functions for performance optimization
 */

/**
 * Throttle function calls
 */
class Throttler(private val delayMs: Long) {
    private var lastCallTime = 0L
    
    fun throttle(action: () -> Unit) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastCallTime >= delayMs) {
            lastCallTime = currentTime
            action()
        }
    }
}

/**
 * Create a throttled click handler
 */
@Composable
fun rememberThrottledClick(
    delayMs: Long = 500L,
    onClick: () -> Unit
): () -> Unit {
    val throttler = remember { Throttler(delayMs) }
    return remember(onClick) {
        { throttler.throttle(onClick) }
    }
}