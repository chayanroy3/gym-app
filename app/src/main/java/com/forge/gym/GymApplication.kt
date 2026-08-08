package com.forge.gym

import android.app.Application
import com.forge.gym.data.GymPreferences
import com.forge.gym.data.GymRepository
import com.forge.gym.data.SupabaseBackend
import com.forge.gym.data.local.GymDatabase

class GymApplication : Application() {
    val supabase: SupabaseBackend by lazy(SupabaseBackend::create)

    val repository: GymRepository by lazy {
        GymRepository(
            dao = GymDatabase.get(this).gymDao(),
            preferences = GymPreferences(this),
            supabase = supabase,
        )
    }
}
