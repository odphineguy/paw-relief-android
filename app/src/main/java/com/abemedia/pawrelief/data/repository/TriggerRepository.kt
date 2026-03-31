package com.abemedia.pawrelief.data.repository

import com.abemedia.pawrelief.data.TriggerLog
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.from

class TriggerRepository {

    private val client = SupabaseClient.client

    suspend fun getTriggerLogs(dogId: String): List<TriggerLog> {
        return client.from("trigger_logs")
            .select { filter { eq("dog_id", dogId) } }
            .decodeList<TriggerLog>()
    }

    suspend fun addTriggerLog(log: TriggerLog): TriggerLog {
        return client.from("trigger_logs")
            .insert(log) { select() }
            .decodeSingle<TriggerLog>()
    }

    suspend fun deleteTriggerLog(id: String) {
        client.from("trigger_logs")
            .delete { filter { eq("id", id) } }
    }
}
