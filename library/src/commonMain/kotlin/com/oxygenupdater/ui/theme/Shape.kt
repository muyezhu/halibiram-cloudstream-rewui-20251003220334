package com.oxygenupdater.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp


val Shapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp), // Added extraLarge as per Material 3
    // Custom shapes for specific components can be added here if they fit the Shapes model
    // However, Material 3 Shapes doesn't have button or card by default.
    // We'll define them separately and they can be used as needed.
)

// Custom shapes for specific components
val ButtonShape = RoundedCornerShape(50) // Example: 50% rounded corners for buttons
val CardShape = RoundedCornerShape(12.dp) // Example: 12dp rounded corners for cards
// If you need to pass them via MaterialTheme, you might need to extend the Shapes class
// or handle them differently in your theme setup.
// For now, keeping them separate as top-level vals.

