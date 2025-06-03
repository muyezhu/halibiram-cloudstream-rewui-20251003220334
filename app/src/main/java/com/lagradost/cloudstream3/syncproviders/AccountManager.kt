package com.lagradost.cloudstream3.syncproviders

import android.content.Context
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.DataStore.getKey
import com.lagradost.cloudstream3.utils.DataStore.setKey
import com.lagradost.cloudstream3.utils.DataStore.removeKeys
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.syncproviders.providers.*
import com.lagradost.cloudstream3.AcraApplication // Added import
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

abstract class AccountManager @Inject constructor(
    protected val dataStoreHelper: DataStoreHelper,
    @ApplicationContext protected val context: Context,
    private val defIndex: Int
) : AuthAPI {
    companion object {
        val malApi: MALApi
            get() = AcraApplication.hiltMalApi.also { api ->
                LoadResponse.Companion.malIdPrefix = api.idPrefix
            }
        val aniListApi: AniListApi
            get() = AcraApplication.hiltAniListApi.also { api ->
                LoadResponse.Companion.aniListIdPrefix = api.idPrefix
            }
        val simklApi: SimklApi
            get() = AcraApplication.hiltSimklApi.also { api ->
                LoadResponse.Companion.simklIdPrefix = api.idPrefix
            }

        // Updated to use Hilt-provided instances via AcraApplication
        val openSubtitlesApi: OpenSubtitlesApi
            get() = AcraApplication.hiltOpenSubtitlesApi
        val addic7ed = Addic7ed() // Assuming Addic7ed is not Hilt managed / has no @Inject constructor
        val subDlApi: SubDlApi
            get() = AcraApplication.hiltSubDlApi
        val localListApi: LocalList
            get() = AcraApplication.hiltLocalListApi
        val subSourceApi = SubSourceApi() // Assuming SubSourceApi is not Hilt managed

        // used to login via app intent
        val OAuth2Apis
            get() = listOf<OAuth2API>(
                malApi, aniListApi, simklApi
            )

        // this needs init with context and can be accessed in settings
        val accountManagers
            get() = listOf(
                malApi, aniListApi, openSubtitlesApi, subDlApi, simklApi
            )

        // used for active syncing
        val SyncApis
            get() = listOf(
                SyncRepo(malApi), SyncRepo(aniListApi), SyncRepo(localListApi), SyncRepo(simklApi)
            )

        val inAppAuths
            get() = listOf<InAppAuthAPIManager>(
                openSubtitlesApi,
                subDlApi
                )//, nginxApi)

        val subtitleProviders
            get() = listOf(
                openSubtitlesApi,
                addic7ed,
                subDlApi,
                subSourceApi
            )

        const val APP_STRING = "cloudstreamapp"
        const val APP_STRING_REPO = "cloudstreamrepo"
        const val APP_STRING_PLAYER = "cloudstreamplayer"

        // Instantly start the search given a query
        const val APP_STRING_SEARCH = "cloudstreamsearch"

        // Instantly resume watching a show
        const val APP_STRING_RESUME_WATCHING = "cloudstreamcontinuewatching"

        val unixTime: Long
            get() = System.currentTimeMillis() / 1000L
        val unixTimeMs: Long
            get() = System.currentTimeMillis()

        const val MAX_STALE = 60 * 10

        fun secondsToReadable(seconds: Int, completedValue: String): String {
            var secondsLong = seconds.toLong()
            val days = TimeUnit.SECONDS
                .toDays(secondsLong)
            secondsLong -= TimeUnit.DAYS.toSeconds(days)

            val hours = TimeUnit.SECONDS
                .toHours(secondsLong)
            secondsLong -= TimeUnit.HOURS.toSeconds(hours)

            val minutes = TimeUnit.SECONDS
                .toMinutes(secondsLong)
            secondsLong -= TimeUnit.MINUTES.toSeconds(minutes)
            if (minutes < 0) {
                return completedValue
            }
            //println("$days $hours $minutes")
            return "${if (days != 0L) "$days" + "d " else ""}${if (hours != 0L) "$hours" + "h " else ""}${minutes}m"
        }
    }

    var accountIndex = defIndex
    private var lastAccountIndex = defIndex
    protected val accountId get() = "${idPrefix}_account_$accountIndex"
    private val accountActiveKey get() = "${idPrefix}_active"

    // int array of all accounts indexes
    private val accountsKey get() = "${idPrefix}_accounts"

    protected fun removeAccountKeys() {
        context.removeKeys(accountId)
        val accounts = getAccounts()?.toMutableList() ?: mutableListOf()
        accounts.remove(accountIndex)
        context.setKey(accountsKey, accounts.toIntArray())

        init()
    }

    fun getAccounts(): IntArray? {
        return context.getKey(accountsKey, intArrayOf())
    }

    fun init() {
        accountIndex = context.getKey(accountActiveKey, defIndex)!!
        val accounts = getAccounts()
        if (accounts?.isNotEmpty() == true && this.loginInfo() == null) {
            accountIndex = accounts.first()
        }
    }

    protected fun switchToNewAccount() {
        val accounts = getAccounts()
        lastAccountIndex = accountIndex
        accountIndex = (accounts?.maxOrNull() ?: 0) + 1
    }
    protected fun switchToOldAccount() {
        accountIndex = lastAccountIndex
    }

    protected fun registerAccount() {
        context.setKey(accountActiveKey, accountIndex)
        val accounts = getAccounts()?.toMutableList() ?: mutableListOf()
        if (!accounts.contains(accountIndex)) {
            accounts.add(accountIndex)
        }

        context.setKey(accountsKey, accounts.toIntArray())
    }

    fun changeAccount(index: Int) {
        accountIndex = index
        context.setKey(accountActiveKey, index)
    }
}
