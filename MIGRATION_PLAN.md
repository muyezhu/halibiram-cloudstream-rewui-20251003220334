# Jetpack Compose Migration Plan (20 Steps)

This document outlines the 20-step plan to migrate the Android application from traditional Views to Jetpack Compose using the Material 3 design system.

## Phase 0: Documentation

### Step 0: Create Detailed README (This File)
*   **Operation:** Create this `MIGRATION_PLAN.md` file.
*   **Details:** This file serves as the central document for the migration plan, detailing each step.

## Phase 1: Setup and Initial Fixes

### Step 1: Analyze and Fix Build Errors
*   **Operation:** Investigate and resolve all `Unresolved reference` errors identified in the initial build log.
*   **Details:** This primarily involves:
    *   Correcting import statements for classes like `CastMediaControlIntent`, `MainActivity`, `AcraApplication`, etc. in files:
        *   `app/src/main/java/com/lagradost/cloudstream3/CastOptionsProvider.kt`
        *   `app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt`
        *   `app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt`
        *   `app/src/main/java/com/lagradost/cloudstream3/plugins/RepositoryManager.kt`
    *   Ensuring necessary dependencies for Jetpack Compose, Material 3, Navigation Compose, Coil, Google Cast SDK, and ACRA are correctly added to the `app/build.gradle` or `build.gradle.kts` file.
    *   Addressing type inference issues (e.g., `Not enough information to infer type argument for T`) by providing explicit type arguments or refactoring the code for clarity.
    *   Resolving overload resolution ambiguities.
    *   Specific Compilation Errors:
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/CastOptionsProvider.kt:7:52 Unresolved reference 'CastMediaControlIntent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/CastOptionsProvider.kt:32:39 Unresolved reference 'CastMediaControlIntent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:24:27 Unresolved reference 'compose'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:29:8 Unresolved reference 'coil'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:30:31 Unresolved reference 'navigation'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:90:29 Unresolved reference 'rememberAnimatedNavController'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:119:37 Unresolved reference 'popUpTo'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:120:41 Unresolved reference 'saveState'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:122:37 Unresolved reference 'launchSingleTop'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt:123:37 Unresolved reference 'restoreState'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:32:48 Unresolved reference 'MainActivity'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:116:14 Not enough information to infer type argument for 'T'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:117:13 Not enough information to infer type argument for 'K'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:120:17 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:123:17 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:130:14 Not enough information to infer type argument for 'T'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:131:13 Not enough information to infer type argument for 'K'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:133:17 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:136:17 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:150:13 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:169:16 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:173:16 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:265:9 Unresolved reference 'afterPluginsLoadedEvent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:267:21 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:271:31 Unresolved reference 'url'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:319:9 Unresolved reference 'afterPluginsLoadedEvent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:337:21 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:340:31 Unresolved reference 'url'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:419:9 Unresolved reference 'afterPluginsLoadedEvent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:492:9 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:522:9 Unresolved reference 'afterPluginsLoadedEvent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:766:9 Unresolved reference 'afterPluginsLoadedEvent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:768:21 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:770:31 Unresolved reference 'url'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt:811:9 Unresolved reference 'afterPluginsLoadedEvent'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/RepositoryManager.kt:80:38 Unresolved reference 'get'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/RepositoryManager.kt:170:13 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/RepositoryManager.kt:181:32 Unresolved reference 'AcraApplication'.`
        *   `e: file:///C:/Users/halil/OneDrive/Belgeler/GitHub/cloudstream-rewui/app/src/main/java/com/lagradost/cloudstream3/plugins/RepositoryManager.kt:183:41 Overload resolution ambiguity...`

### Step 2: Update & Enable Jetpack Compose
*   **Operation:** Ensure the project is correctly configured for Jetpack Compose development.
*   **Details:**
    *   In the module-level `build.gradle` (or `build.gradle.kts`) file:
        *   Verify that `buildFeatures { compose true }` is set.
        *   Confirm `composeOptions { kotlinCompilerExtensionVersion compose_version }` is correctly defined, matching the Compose library versions.
        *   Add or update dependencies for Jetpack Compose UI (`androidx.compose.ui:ui`), Material 3 (`androidx.compose.material3:material3`), Compose Tooling (`androidx.compose.ui:ui-tooling-preview`), Navigation Compose (`androidx.navigation:navigation-compose`), and Coil-Compose (`io.coil-kt:coil-compose`).
    *   Ensure Kotlin compiler version is compatible with the Jetpack Compose version.

### Step 3: Material 3 Theme Setup
*   **Operation:** Define and implement a Material 3 theme for the application.
*   **Details:**
    *   Create a new package, typically `ui.theme`, under `app/src/main/java/com/lagradost/cloudstream3/`.
    *   Inside this package, create Kotlin files for:
        *   `Color.kt`: Define Material 3 color palettes (primary, secondary, tertiary, error, neutrals, etc.) for both light and dark themes.
        *   `Typography.kt`: Define Material 3 typography styles (display, headline, title, body, label) using appropriate fonts.
        *   `Shape.kt`: Define Material 3 shape schemes for components (small, medium, large).
        *   `Theme.kt`: Create a Composable function (e.g., `AppTheme`) that applies the defined color schemes, typography, and shapes using `MaterialTheme`. This function will wrap the application's content. It should handle system dark theme preference.

### Step 4: MainActivity Migration
*   **Operation:** Convert `MainActivity.kt` to use Jetpack Compose for its UI.
*   **Details:**
    *   Change `MainActivity` to inherit from `ComponentActivity`.
    *   In the `onCreate` method, remove `setContentView(R.layout.activity_main)` (or similar).
    *   Call `setContent { }` from `androidx.activity.compose.setContent`.
    *   Inside the `setContent` block, apply the Material 3 theme created in Step 3 (e.g., `AppTheme { ... }`).
    *   Set up basic navigation using Navigation Compose:
        *   Create a `NavController` using `rememberNavController()` (or `rememberAnimatedNavController()` if animations are desired).
        *   Define a `NavHost` with a start destination and define Composable routes for the main sections of the app.
        *   Address unresolved references like `rememberAnimatedNavController`, `popUpTo`, `saveState`, `launchSingleTop`, `restoreState` by ensuring correct Navigation Compose dependencies and import statements.

### Step 5: Coil Integration
*   **Operation:** Set up and configure Coil for efficient image loading in Composable functions.
*   **Details:**
    *   Ensure the `io.coil-kt:coil-compose` dependency is added.
    *   Create a global Coil `ImageLoader` instance if custom configuration is needed (e.g., disk cache, memory cache, custom fetchers/decoders) and provide it using `LocalImageLoader.provides()`.
    *   Replace existing image loading mechanisms (e.g., Glide, Picasso, or custom View-based loaders) with Coil's `AsyncImage` Composable.
    *   Address the `coil` unresolved reference in `MainActivity.kt`.

### Step 6: Resolve CastOptionsProvider Issues
*   **Operation:** Fix issues in `CastOptionsProvider.kt` related to Google Cast SDK.
*   **Details:**
    *   The `CastMediaControlIntent` unresolved reference suggests missing or outdated Google Cast SDK dependencies.
    *   Check the `build.gradle` file for `com.google.android.gms:play-services-cast-framework` and ensure it's up-to-date.
    *   If `CastMediaControlIntent` has been deprecated or changed, consult the latest Google Cast SDK documentation for the correct API to use for media control notifications and options.
    *   Update the import statements if necessary.

### Step 7: Resolve PluginManager & RepositoryManager Issues
*   **Operation:** Fix unresolved references and type inference errors in `PluginManager.kt` and `RepositoryManager.kt`.
*   **Details:**
    *   **`MainActivity` reference:** If `PluginManager` needs a reference to `MainActivity`, ensure it's passed correctly or consider alternative ways to achieve the required functionality without a direct reference if possible (e.g., using an interface or event bus). If it's an import issue, fix the import.
    *   **`AcraApplication` reference:** Ensure ACRA library is correctly integrated and the `AcraApplication` class is accessible. Check ACRA setup and dependencies. Correct import statements.
    *   **`get` reference in `RepositoryManager.kt`:** This is likely an issue with an extension function or a specific class method not being resolved. Check imports and the context where `get` is called. It might be related to a `Map` or `List` access where the type is not properly inferred.
    *   **`afterPluginsLoadedEvent` and `url` references:** These seem to be custom events or properties. Verify their definition and imports.
    *   **Type Inference (`Not enough information to infer type argument for T/K`):** Provide explicit type arguments for generic functions or constructors where the compiler cannot infer them. For example, `functionName<ExplicitType>(...)`.

## Phase 2: Core UI Migration

### Step 8: Identify Core UI Components
*   **Operation:** Analyze the existing application and list all essential UI screens and reusable components that need to be migrated or rebuilt in Compose.
*   **Details:**
    *   Examples: Bottom navigation, app bars, list views/recycler views, item detail screens, settings screens, search bars, dialogs, player controls.
    *   Prioritize components based on their importance and usage within the app.

### Step 9: Bottom Navigation & App Bar
*   **Operation:** Rebuild the main application navigation (bottom bar) and top app bars using Material 3 Composable components.
*   **Details:**
    *   **Bottom Navigation:** Use `NavigationBar` and `NavigationBarItem` Composables. Integrate with Navigation Compose to handle screen changes.
    *   **App Bar:** Use `TopAppBar` or `CenterAlignedTopAppBar` Composables. Include navigation icons, titles, and action items.

### Step 10: Generic List Item Composable
*   **Operation:** Create a reusable Composable function for displaying items in lists.
*   **Details:**
    *   This Composable should be flexible enough to handle different types of content (e.g., text, images, icons).
    *   Use Material 3 components like `ListItem` or build custom layouts with `Row`, `Column`, `Card`, etc.
    *   This will replace `ViewHolder` patterns used with `RecyclerView`.

### Step 11: Screen Migration (Details & Settings)
*   **Operation:** Migrate key screens, such as item detail views and application settings, to Jetpack Compose.
*   **Details:**
    *   For each screen, create a new Composable function.
    *   Replicate the existing layout and functionality using Material 3 components.
    *   Fetch and display data using `ViewModel`s and observe state changes.

### Step 12: Search Functionality
*   **Operation:** Rebuild the search UI and its associated logic in Jetpack Compose.
*   **Details:**
    *   Use `TextField` or `OutlinedTextField` for the search input.
    *   Implement logic for handling search queries, displaying results (potentially using the generic list item from Step 10), and managing search state.

### Step 13: Dialogs and Alerts
*   **Operation:** Replace traditional Android `Dialog`s and `AlertDialog`s with their Jetpack Compose Material 3 equivalents.
*   **Details:**
    *   Use the `AlertDialog` Composable from Material 3.
    *   Manage dialog visibility using state variables (e.g., `remember { mutableStateOf(false) }`).

### Step 14: Player Controls (If Applicable)
*   **Operation:** If the application includes media playback, migrate the player control UI to Jetpack Compose.
*   **Details:**
    *   Create Composable functions for play/pause buttons, seek bars, volume controls, etc.
    *   Integrate with the underlying media player library (e.g., ExoPlayer).

## Phase 3: Refinement, Testing, and Submission

### Step 15: State Management Review
*   **Operation:** Review and refactor state management throughout the migrated Compose UI.
*   **Details:**
    *   Ensure proper use of `remember`, `mutableStateOf`, and other state holders.
    *   Hoist state to the appropriate level for better reusability and testability.
    *   Utilize `ViewModel`s to hold and manage screen-level state and business logic, exposing it to Composables via `StateFlow` or `LiveData`.

### Step 16: Performance & Accessibility
*   **Operation:** Optimize the performance of Compose UIs and ensure they meet accessibility standards.
*   **Details:**
    *   **Performance:**
        *   Use `key`s in lists to help Compose with efficient recomposition.
        *   Avoid unnecessary recompositions by using `remember` with appropriate inputs and ensuring data stability.
        *   Profile UI performance using Android Studio's tools.
        *   Use `derivedStateOf` for state that is calculated from other state.
    *   **Accessibility:**
        *   Add `contentDescription` to images and icons.
        *   Ensure proper touch target sizes.
        *   Use semantic properties (`Modifier.semantics`) to provide context for accessibility services.
        *   Test with screen readers like TalkBack.

### Step 17: Unit & UI Testing
*   **Operation:** Write tests to ensure the correctness and stability of the migrated UI.
*   **Details:**
    *   **Unit Tests:** Write unit tests for `ViewModel`s and any utility functions.
    *   **UI Tests (Compose Tests):** Use the `androidx.compose.ui:ui-test-junit4` library to write tests for Composable functions. Verify UI elements are displayed correctly and interact as expected. Create a `ComposeTestRule`.

### Step 18: Dark Theme & Responsive Layouts
*   **Operation:** Thoroughly test and refine dark theme support and ensure layouts are responsive across different screen sizes and orientations.
*   **Details:**
    *   **Dark Theme:** Verify all screens and components render correctly in dark theme, ensuring good contrast and readability (as defined in Step 3).
    *   **Responsive Layouts:** Use Compose layout primitives (`BoxWithConstraints`, `Modifier.weight`, custom layouts) to create adaptive UIs. Test on various emulators/devices.

### Step 19: Code Cleanup & Final Review
*   **Operation:** Remove obsolete View-based code and resources, and conduct a final review of the migrated codebase.
*   **Details:**
    *   Delete unused XML layout files, drawable resources specific to the old View system, and old View-related Kotlin/Java classes.
    *   Review the entire Compose codebase for consistency, adherence to Material 3 guidelines, and best practices.
    *   Run lint checks and address any warnings.

### Step 20: Submit Changes
*   **Operation:** Commit the finalized migration changes to the version control system.
*   **Details:**
    *   Write a comprehensive commit message summarizing the migration effort, key changes, and resolved issues. Example: "Feat: Migrate core UI to Jetpack Compose with Material 3. Resolves build errors and modernizes UI structure."
    *   Create a branch for the submission, e.g., `feat/compose-m3-migration`.
