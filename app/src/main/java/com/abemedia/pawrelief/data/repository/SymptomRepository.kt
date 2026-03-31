package com.abemedia.pawrelief.data.repository

import com.abemedia.pawrelief.data.SymptomLog
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.from

class SymptomRepository {

    private val client = SupabaseClient.client

    suspend fun getSymptomLogs(dogId: String): List<SymptomLog> {
        return client.from("symptom_logs")
            .select { filter { eq("dog_id", dogId) } }
            .decodeList<SymptomLog>()
    }

    suspend fun addSymptomLog(log: SymptomLog): SymptomLog {
        return client.from("symptom_logs")
            .insert(log) { select() }
            .decodeSingle<SymptomLog>()
    }

    suspend fun deleteSymptomLog(id: String) {
        client.from("symptom_logs")
            .delete { filter { eq("id", id) } }
    }
}
