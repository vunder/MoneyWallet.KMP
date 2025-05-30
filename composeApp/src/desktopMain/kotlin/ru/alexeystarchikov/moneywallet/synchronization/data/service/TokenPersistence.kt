package ru.alexeystarchikov.moneywallet.synchronization.data.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.microsoft.aad.msal4j.ITokenCacheAccessAspect
import com.microsoft.aad.msal4j.ITokenCacheAccessContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.application.getCrypto

class TokenPersistence(
    private val dataStore: DataStore<Preferences>
) : ITokenCacheAccessAspect {
    private val key = stringPreferencesKey("token")

    override fun beforeCacheAccess(iTokenCacheAccessContext: ITokenCacheAccessContext?) {
        val data = runBlocking {
            dataStore.data.first()[key]
        }
        iTokenCacheAccessContext?.tokenCache()?.deserialize(getCrypto().decrypt(data))
    }

    override fun afterCacheAccess(iTokenCacheAccessContext: ITokenCacheAccessContext?) {
        val data = iTokenCacheAccessContext?.tokenCache()?.serialize()
        runBlocking {
            dataStore.edit {
                if (data != null)
                    it[key] = getCrypto().encrypt(data)
                else
                    it.remove(key)
            }
        }
    }
}