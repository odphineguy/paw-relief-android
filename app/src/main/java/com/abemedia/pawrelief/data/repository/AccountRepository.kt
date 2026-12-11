package com.abemedia.pawrelief.data.repository

import android.util.Log
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

/**
 * Account deletion. Same backend mechanism as the iOS app
 * (`SupabaseManager.deleteAccount()`): the `delete_account` Postgres function.
 *
 * Everything runs as the signed-in user with the anon key. The function is
 * `security definer` on the server and only ever acts on `auth.uid()`, so no
 * service-role key is involved.
 */
class AccountRepository {

    private val client = SupabaseClient.client

    @Serializable
    private data class DogIdRow(val id: String)

    /**
     * Permanently deletes the signed-in user's account:
     *
     * 1. Removes their photos from Storage. Storage objects can't be deleted
     *    from SQL, so this has to happen here, while the user still exists.
     *    It is best effort: a failure is logged and does not block step 2.
     * 2. Calls `delete_account()`, which in one transaction deletes the user's
     *    pets (symptom logs, trigger logs, reminders and weight logs cascade),
     *    their profile, and the login record in `auth.users`.
     *
     * Throws if step 2 fails, so the caller can keep the user signed in and
     * let them retry. Nothing is deleted from the database in that case.
     */
    suspend fun deleteAccount(userId: String) {
        removePhotos(userId)
        client.postgrest.rpc("delete_account")
    }

    private suspend fun removePhotos(userId: String) {
        // Pet photos: "<userId>/<file>" (current) and "pets/<userId>/<file>" (older builds).
        bestEffort { removeFolder(PET_PHOTOS, userId) }
        bestEffort { removeFolder(PET_PHOTOS, "pets/$userId") }

        // Symptom photos: "symptoms/<dogId>/<file>".
        bestEffort {
            val dogIds = client.from("dogs")
                .select(columns = Columns.list("id")) { filter { eq("user_id", userId) } }
                .decodeList<DogIdRow>()
                .map { it.id }
            dogIds.forEach { dogId ->
                bestEffort { removeFolder(SYMPTOM_PHOTOS, "symptoms/$dogId") }
            }
        }
    }

    private suspend fun removeFolder(bucket: String, folder: String) {
        val api = client.storage.from(bucket)
        val paths = api.list(folder) { limit = MAX_FILES_PER_FOLDER }
            .map { "$folder/${it.name}" }
        if (paths.isNotEmpty()) api.delete(paths)
    }

    private suspend fun bestEffort(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Photo cleanup step failed, continuing with account deletion", e)
        }
    }

    /**
     * Ends the session after the account is gone. The server may reject the
     * sign-out because the user no longer exists; the local session is cleared
     * regardless, so the app never stays signed in to a deleted account.
     */
    suspend fun signOut() {
        try {
            client.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Remote sign out failed, clearing local session", e)
            client.auth.clearSession()
        }
    }

    private companion object {
        const val TAG = "AccountRepository"
        const val PET_PHOTOS = "pet-photos"
        const val SYMPTOM_PHOTOS = "symptom-photos"
        const val MAX_FILES_PER_FOLDER = 1000
    }
}
