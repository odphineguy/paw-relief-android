package com.abemedia.pawrelief.data.repository

import com.abemedia.pawrelief.data.Reminder
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.from

class ReminderRepository {

    private val client = SupabaseClient.client

    suspend fun getReminders(dogId: String): List<Reminder> {
        return client.from("reminders")
            .select { filter { eq("dog_id", dogId) } }
            .decodeList<Reminder>()
    }

    suspend fun addReminder(reminder: Reminder): Reminder {
        return client.from("reminders")
            .insert(reminder) { select() }
            .decodeSingle<Reminder>()
    }

    suspend fun updateReminder(reminder: Reminder) {
        client.from("reminders")
            .update(reminder) { filter { eq("id", reminder.id) } }
    }

    suspend fun toggleComplete(id: String, completed: Boolean) {
        client.from("reminders")
            .update(mapOf("completed" to completed)) { filter { eq("id", id) } }
    }

    suspend fun deleteReminder(id: String) {
        client.from("reminders")
            .delete { filter { eq("id", id) } }
    }
}
