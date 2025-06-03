package com.lagradost.cloudstream3.syncproviders

import android.content.Intent // Ensure this import is present
import androidx.annotation.WorkerThread

interface InAppAuthAPI : AuthAPI {
    data class LoginData(
        val username: String? = null,
        val password: String? = null,
        val server: String? = null,
        val email: String? = null,
    )

    // this is for displaying the UI
    val requiresPassword: Boolean
    val requiresUsername: Boolean
    val requiresServer: Boolean
    val requiresEmail: Boolean

    // if this is false we can assume that getLatestLoginData returns null and wont be called
    // this is used in case for some reason it is not preferred to store any login data besides the "token" or encrypted data
    val storesPasswordInPlainText: Boolean

    // return true if logged in successfully
    suspend fun login(data: LoginData): Boolean

    // used to fill the UI if you want to edit any data about your login info
    fun getLatestLoginData(): LoginData?
}

abstract class InAppAuthAPIManager(defIndex: Int) : AccountManager(defIndex), InAppAuthAPI {
    override val requiresPassword = false
    override val requiresUsername = false
    override val requiresEmail = false
    override val requiresServer = false
    override val storesPasswordInPlainText = true
    override val requiresLogin = true

    // runs on startup
    @WorkerThread
    open suspend fun initialize() {
    }

    override fun logOut() {
        // Remove stored account data
        dataStoreHelper.removeKey("${accountId}_username")
        dataStoreHelper.removeKey("${accountId}_password")
        dataStoreHelper.removeKey("${accountId}_email")
        dataStoreHelper.removeKey("${accountId}_server")
        // Add any other provider-specific keys here, e.g., tokens

        // Call removeAccountKeys from parent AccountManager
        removeAccountKeys()
    }

    abstract override val idPrefix: String

    abstract override val name: String

    override val icon: Int? = null

    override suspend fun login(data: InAppAuthAPI.LoginData): Boolean {
        if (!storesPasswordInPlainText && data.password != null) {
            // Cannot store password if storesPasswordInPlainText is false
            return false
        }

        if (data.username == null && requiresUsername) {
            return false
        }

        if (data.email == null && requiresEmail) {
            return false
        }

        if (data.server == null && requiresServer) {
            return false
        }

        // Switch to a new account context before saving data
        switchToNewAccount()

        // Store the login data
        data.username?.let { dataStoreHelper.setKey("${accountId}_username", it) }
        if (storesPasswordInPlainText) {
            data.password?.let { dataStoreHelper.setKey("${accountId}_password", it) }
        }
        data.email?.let { dataStoreHelper.setKey("${accountId}_email", it) }
        data.server?.let { dataStoreHelper.setKey("${accountId}_server", it) }

        // Register the account as active
        registerAccount()
        return true
    }

    override fun getLatestLoginData(): InAppAuthAPI.LoginData? {
        val username = dataStoreHelper.getKey<String>("${accountId}_username")
        val password = if (storesPasswordInPlainText) dataStoreHelper.getKey<String>("${accountId}_password") else null
        val email = dataStoreHelper.getKey<String>("${accountId}_email")
        val server = dataStoreHelper.getKey<String>("${accountId}_server")

        return if (username != null || password != null || email != null || server != null) {
            InAppAuthAPI.LoginData(username, password, server, email)
        } else {
            null
        }
    }

    override fun loginInfo(): AuthAPI.LoginInfo? {
        val username = dataStoreHelper.getKey<String>("${accountId}_username")
        return username?.let {
            AuthAPI.LoginInfo(accountIndex = accountIndex, name = it)
        }
    }

    // Add the new function here
    open fun handleRedirect(intent: Intent?): Boolean = throw NotImplementedError()
}