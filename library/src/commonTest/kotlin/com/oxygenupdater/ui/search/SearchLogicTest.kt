package com.oxygenupdater.ui.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

// Assuming SearchResultItem and filterSearchResults are accessible from this package.
// If SearchResultItem is in com.oxygenupdater.ui.search, it should be fine.
// filterSearchResults is internal to its file, but if SearchLogicTest.kt is in the same module
// and package (which it is effectively, due to source sets commonTest vs commonMain),
// it might require filterSearchResults to be public or for tests to be in same package,
// or use @file:JvmName for the file containing filterSearchResults if it were JVM only.
// For Kotlin Multiplatform, `internal` functions are visible within the same module.
// commonMain and commonTest are part of the same module for visibility purposes.

class SearchLogicTest {

    private val sampleItems = listOf(
        SearchResultItem(1, "Apple Pie", "A delicious sweet dessert made with apples."),
        SearchResultItem(2, "Banana Bread", "Moist bread made with ripe bananas."),
        SearchResultItem(3, "Cherry Tart", "A tangy and sweet cherry dessert."),
        SearchResultItem(4, "Chicken Soup", "Classic savory soup with chicken and noodles."),
        SearchResultItem(5, "Vegetable Stir-fry", "Healthy stir-fry with mixed vegetables and soy sauce."),
        SearchResultItem(6, "Apple Crumble", "Warm apple dessert with a crumbly topping.")
    )

    @Test
    fun testFilterSearchResults_emptyQuery_returnsEmptyList() {
        val results = filterSearchResults("", sampleItems)
        assertTrue(results.isEmpty(), "Results should be empty for an empty query.")
    }

    @Test
    fun testFilterSearchResults_noMatch_returnsEmptyList() {
        val results = filterSearchResults("Zebra", sampleItems)
        assertTrue(results.isEmpty(), "Results should be empty if no item matches the query.")
    }

    @Test
    fun testFilterSearchResults_matchInTitle_returnsMatchingItems() {
        val results = filterSearchResults("Apple", sampleItems)
        assertEquals(2, results.size)
        assertTrue(results.any { it.title == "Apple Pie" })
        assertTrue(results.any { it.title == "Apple Crumble" })
    }

    @Test
    fun testFilterSearchResults_matchInDescription_returnsMatchingItems() {
        val results = filterSearchResults("dessert", sampleItems)
        assertEquals(3, results.size, "Should find items with 'dessert' in description.")
        assertTrue(results.any { it.title == "Apple Pie" }) // description: "A delicious sweet dessert..."
        assertTrue(results.any { it.title == "Cherry Tart" }) // description: "A tangy and sweet cherry dessert."
        assertTrue(results.any { it.title == "Apple Crumble" }) // description: "Warm apple dessert..."
    }

    @Test
    fun testFilterSearchResults_matchInTitleAndDescription_returnsMatchingItems() {
        // "Apple Pie" (title and description) vs "Apple Crumble" (title and description)
        val results = filterSearchResults("Apple dessert", sampleItems) // Query that could match via combination
        // This test depends on how the OR logic works. "Apple" OR "dessert"
        // Let's test for items that contain "Apple".
        val appleResults = filterSearchResults("Apple", sampleItems)
        assertEquals(2, appleResults.size)
        assertTrue(appleResults.all { it.title.contains("Apple", ignoreCase = true) || it.description.contains("Apple", ignoreCase = true) })

        // Let's test for items that contain "dessert"
        val dessertResults = filterSearchResults("dessert", sampleItems)
        assertEquals(3, dessertResults.size)
        assertTrue(dessertResults.all { it.title.contains("dessert", ignoreCase = true) || it.description.contains("dessert", ignoreCase = true) })


        // For a query "Apple sweet", "Apple Pie" should match.
        // "Apple Pie" title: "Apple Pie", description: "A delicious sweet dessert made with apples."
        val specificResults = filterSearchResults("Apple sweet", sampleItems)
        // The current logic is OR. So it will find items with "Apple" OR "sweet".
        // "Apple Pie" (title Apple, desc sweet)
        // "Apple Crumble" (title Apple)
        // "Banana Bread" (no match)
        // "Cherry Tart" (desc sweet)
        assertEquals(3, specificResults.size, "Should find items with 'Apple' OR 'sweet'.")
        assertTrue(specificResults.any{ it.id == 1 }) // Apple Pie (matches both)
        assertTrue(specificResults.any{ it.id == 3 }) // Cherry Tart (matches sweet in desc)
        assertTrue(specificResults.any{ it.id == 6 }) // Apple Crumble (matches Apple in title)

    }

    @Test
    fun testFilterSearchResults_caseInsensitiveMatch() {
        val results = filterSearchResults("apple pie", sampleItems)
        assertEquals(1, results.size)
        assertEquals("Apple Pie", results[0].title)

        val resultsUpper = filterSearchResults("CHICKEN SOUP", sampleItems)
        assertEquals(1, resultsUpper.size)
        assertEquals("Chicken Soup", resultsUpper[0].title)
    }

    @Test
    fun testFilterSearchResults_partialMatch() {
        val results = filterSearchResults("App", sampleItems)
        assertEquals(2, results.size, "Should find 'Apple Pie' and 'Apple Crumble'.")
        assertTrue(results.any { it.title == "Apple Pie" })
        assertTrue(results.any { it.title == "Apple Crumble" })

        val resultsDesc = filterSearchResults("delici", sampleItems) // "delicious"
        assertEquals(1, resultsDesc.size, "Should find 'Apple Pie' for 'delicious' in description.")
        assertEquals("Apple Pie", resultsDesc[0].title)
    }

    @Test
    fun testFilterSearchResults_emptyAllItems_returnsEmptyList() {
        val results = filterSearchResults("Anything", emptyList())
        assertTrue(results.isEmpty(), "Results should be empty if allItems is empty.")
    }
}
