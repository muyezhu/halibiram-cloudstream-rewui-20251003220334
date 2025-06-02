package com.lagradost.cloudstream3




/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class TestApplication : android.app.Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?, persistentState: android.os.PersistableBundle?) {
        super.onCreate(savedInstanceState, persistentState)
    }
}

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ExampleInstrumentedTest {
    private fun getAllProviders(): Array<com.lagradost.cloudstream3.MainAPI> {
        kotlin.io.println("Providers: ${com.lagradost.cloudstream3.APIHolder.allProviders.size}")
        return com.lagradost.cloudstream3.APIHolder.allProviders.toTypedArray() //.filter { !it.usesWebView }
    }

    @org.junit.Test
    fun providersExist() {
        org.junit.Assert.assertTrue(getAllProviders().isNotEmpty())
        kotlin.io.println("Done providersExist")
    }

    @Throws
    private inline fun <reified T : androidx.viewbinding.ViewBinding> testAllLayouts(
        activity: android.app.Activity,
       vararg layouts: kotlin.Int
    ) {

        val bind = T::class.java.methods.first { it.name == "bind" }
        val inflater = android.view.LayoutInflater.from(activity)
        for (layout in layouts) {
            val root = inflater.inflate(layout, null, false)
            bind.invoke(null, root)
        }
    }

    @org.junit.Test
    @Throws
    fun layoutTest() {
        androidx.test.core.app.ActivityScenario.launch(com.lagradost.cloudstream3.MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity: com.lagradost.cloudstream3.MainActivity ->
                // FragmentHomeHeadBinding and FragmentHomeHeadTvBinding CANT be the same
                //testAllLayouts<FragmentHomeHeadBinding>(activity, R.layout.fragment_home_head, R.layout.fragment_home_head_tv)
                //testAllLayouts<FragmentHomeHeadTvBinding>(activity, R.layout.fragment_home_head, R.layout.fragment_home_head_tv)

                // main cant be tested
               // testAllLayouts<ActivityMainTvBinding>(activity,R.layout.activity_main, R.layout.activity_main_tv)
               // testAllLayouts<ActivityMainBinding>(activity,R.layout.activity_main, R.layout.activity_main_tv)
                //testAllLayouts<ActivityMainBinding>(activity, R.layout.activity_main_tv)

                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentPlayerBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_player,com.lagradost.cloudstream3.R.layout.fragment_player_tv)
                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentPlayerTvBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_player,com.lagradost.cloudstream3.R.layout.fragment_player_tv)

               // testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentResultBinding>(activity, R.layout.fragment_result,R.layout.fragment_result_tv)
               // testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentResultTvBinding>(activity, R.layout.fragment_result,R.layout.fragment_result_tv)

                testAllLayouts<com.lagradost.cloudstream3.databinding.PlayerCustomLayoutBinding>(activity, com.lagradost.cloudstream3.R.layout.player_custom_layout,com.lagradost.cloudstream3.R.layout.player_custom_layout_tv, com.lagradost.cloudstream3.R.layout.trailer_custom_layout)
                testAllLayouts<com.lagradost.cloudstream3.databinding.PlayerCustomLayoutTvBinding>(activity, com.lagradost.cloudstream3.R.layout.player_custom_layout,com.lagradost.cloudstream3.R.layout.player_custom_layout_tv, com.lagradost.cloudstream3.R.layout.trailer_custom_layout)
                testAllLayouts<com.lagradost.cloudstream3.databinding.TrailerCustomLayoutBinding>(activity, com.lagradost.cloudstream3.R.layout.player_custom_layout,com.lagradost.cloudstream3.R.layout.player_custom_layout_tv, com.lagradost.cloudstream3.R.layout.trailer_custom_layout)

                testAllLayouts<com.lagradost.cloudstream3.databinding.RepositoryItemBinding>(activity, com.lagradost.cloudstream3.R.layout.repository_item_tv, com.lagradost.cloudstream3.R.layout.repository_item)
                testAllLayouts<com.lagradost.cloudstream3.databinding.RepositoryItemTvBinding>(activity, com.lagradost.cloudstream3.R.layout.repository_item_tv, com.lagradost.cloudstream3.R.layout.repository_item)

                testAllLayouts<com.lagradost.cloudstream3.databinding.RepositoryItemBinding>(activity, com.lagradost.cloudstream3.R.layout.repository_item_tv, com.lagradost.cloudstream3.R.layout.repository_item)
                testAllLayouts<com.lagradost.cloudstream3.databinding.RepositoryItemTvBinding>(activity, com.lagradost.cloudstream3.R.layout.repository_item_tv, com.lagradost.cloudstream3.R.layout.repository_item)

                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentHomeBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_home_tv, com.lagradost.cloudstream3.R.layout.fragment_home)
                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentHomeTvBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_home_tv, com.lagradost.cloudstream3.R.layout.fragment_home)

                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentSearchBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_search_tv, com.lagradost.cloudstream3.R.layout.fragment_search)
                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentSearchTvBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_search_tv, com.lagradost.cloudstream3.R.layout.fragment_search)

                testAllLayouts<com.lagradost.cloudstream3.databinding.HomeResultGridBinding>(activity, com.lagradost.cloudstream3.R.layout.home_result_grid_expanded, com.lagradost.cloudstream3.R.layout.home_result_grid)
                //testAllLayouts<HomeResultGridExpandedBinding>(activity, R.layout.home_result_grid_expanded, R.layout.home_result_grid) ??? fails ???

                testAllLayouts<com.lagradost.cloudstream3.databinding.SearchResultGridExpandedBinding>(activity, com.lagradost.cloudstream3.R.layout.search_result_grid, com.lagradost.cloudstream3.R.layout.search_result_grid_expanded)
                testAllLayouts<com.lagradost.cloudstream3.databinding.SearchResultGridBinding>(activity, com.lagradost.cloudstream3.R.layout.search_result_grid, com.lagradost.cloudstream3.R.layout.search_result_grid_expanded)


               // testAllLayouts<HomeScrollViewBinding>(activity, R.layout.home_scroll_view, R.layout.home_scroll_view_tv)
               // testAllLayouts<HomeScrollViewTvBinding>(activity, R.layout.home_scroll_view, R.layout.home_scroll_view_tv)

                testAllLayouts<com.lagradost.cloudstream3.databinding.HomepageParentTvBinding>(activity, com.lagradost.cloudstream3.R.layout.homepage_parent_tv, com.lagradost.cloudstream3.R.layout.homepage_parent_emulator, com.lagradost.cloudstream3.R.layout.homepage_parent)
                testAllLayouts<com.lagradost.cloudstream3.databinding.HomepageParentEmulatorBinding>(activity, com.lagradost.cloudstream3.R.layout.homepage_parent_tv, com.lagradost.cloudstream3.R.layout.homepage_parent_emulator, com.lagradost.cloudstream3.R.layout.homepage_parent)
                testAllLayouts<com.lagradost.cloudstream3.databinding.HomepageParentBinding>(activity, com.lagradost.cloudstream3.R.layout.homepage_parent_tv, com.lagradost.cloudstream3.R.layout.homepage_parent_emulator, com.lagradost.cloudstream3.R.layout.homepage_parent)

                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentLibraryTvBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_library_tv, com.lagradost.cloudstream3.R.layout.fragment_library)
                testAllLayouts<com.lagradost.cloudstream3.databinding.FragmentLibraryBinding>(activity, com.lagradost.cloudstream3.R.layout.fragment_library_tv, com.lagradost.cloudstream3.R.layout.fragment_library)
            }
        }
    }

    @org.junit.Test
    @Throws(AssertionError::class)
    fun providerCorrectData() {
        val isoNames = com.lagradost.cloudstream3.utils.SubtitleHelper.languages.map { it.ISO_639_1 }
        org.junit.Assert.assertFalse("ISO does not contain any languages", isoNames.isNullOrEmpty())
        for (api in getAllProviders()) {
            org.junit.Assert.assertTrue("Api does not contain a mainUrl", api.mainUrl != "NONE")
            org.junit.Assert.assertTrue("Api does not contain a name", api.name != "NONE")
            org.junit.Assert.assertTrue(
                "Api ${api.name} does not contain a valid language code",
                isoNames.contains(api.lang)
            )
            org.junit.Assert.assertTrue(
                "Api ${api.name} does not contain any supported types",
                api.supportedTypes.isNotEmpty()
            )
        }
        kotlin.io.println("Done providerCorrectData")
    }

    @org.junit.Test
    fun providerCorrectHomepage() {
        kotlinx.coroutines.runBlocking {
            getAllProviders().toList().amap { api ->
                com.lagradost.cloudstream3.utils.TestingUtils.testHomepage(api, com.lagradost.cloudstream3.utils.TestingUtils.Logger())
            }
        }
        kotlin.io.println("Done providerCorrectHomepage")
    }

    @org.junit.Test
    fun testAllProvidersCorrect() {
        kotlinx.coroutines.runBlocking {
            com.lagradost.cloudstream3.utils.TestingUtils.getDeferredProviderTests(
                this,
                getAllProviders(),
            ) { _, _ -> }
        }
    }
}
