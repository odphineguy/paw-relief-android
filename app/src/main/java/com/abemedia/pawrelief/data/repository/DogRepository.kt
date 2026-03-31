package com.abemedia.pawrelief.data.repository

import com.abemedia.pawrelief.data.DogProfile
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.from

class DogRepository {

    private val client = SupabaseClient.client

    suspend fun getDogs(userId: String): List<DogProfile> {
        return client.from("dogs")
            .select { filter { eq("user_id", userId) } }
            .decodeList<DogProfile>()
    }

    suspend fun addDog(dog: DogProfile): DogProfile {
        return client.from("dogs")
            .insert(dog) { select() }
            .decodeSingle<DogProfile>()
    }

    suspend fun updateDog(dog: DogProfile) {
        client.from("dogs")
            .update(dog) { filter { eq("id", dog.id) } }
    }

    suspend fun deleteDog(id: String) {
        client.from("dogs")
            .delete { filter { eq("id", id) } }
    }
}
