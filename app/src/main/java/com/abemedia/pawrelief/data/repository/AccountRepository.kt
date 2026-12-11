package com.abemedia.pawrelief.data.repository

import android.util.Log
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

/**
 * Account deletion — mirrors `SupabaseManager.deleteAccount()` in the iOS app.
 *
 * Every delete runs as the signed-in user with the anon key, so Row Level
 * Security limits it to that user's own rows. No service-role key is involved.
 */
class AccountRepository {

    private val client = SupabaseClient.client

    @Serializable
    private data class DogIdRow(val id: String)

    /**
     * Deletes all of the user's data in Supabase, in the same order as iOS:
     * symptom logs, trigger logs and reminders for the user's dogs, then the
     * dogs themselves, then the user's profile row.
     *
     * Throws if any delete fails, so the caller can keep the user signed in
     * and let them retry.
     */
    suspend fun deleteAccountData(userId: String) {
        // Fetch dog IDs from the DB (not local state) so nothing stale is missed.
        val dogIds = client.from("dogs")
            .select(columns = Columns.list("id")) { filter { eq("user_id", userId) } }
            .decodeList<DogIdRow>()
            .map { it.id }

        if (dogIds.isNotEmpty()) {
            client.from("symptom_logs").delete { filter { isIn("dog_id", dogIds) } }
            client.from("trigger_logs").delete { filter { isIn("dog_id", dogIds) } }
            client.from("reminders").delete { filter { isIn("dog_id", dogIds) } }
        }

        // weight_logs is written by the iOS app. Deleting a dog cascades to its
        // weight logs; this also covers any row not tied to a remaining dog.
        client.from("weight_logs").delete { filter { eq("user_id", userId) } }

        client.from("dogs").delete { filter { eq("user_id", userId) } }

        client.from("user_profiles").delete { filter { eq("user_id", userId) } }
    }

    /**
     * Ends the session after the data is gone. If the server can't be reached
     * the local session is cleared anyway, so the app never stays signed in to
     * an account whose data was just deleted.
     */
    suspend fun signOut() {
        try {
            client.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AccountRepository", "Remote sign out failed, clearing local session", e)
            client.auth.clearSession()
        }
    }
}
