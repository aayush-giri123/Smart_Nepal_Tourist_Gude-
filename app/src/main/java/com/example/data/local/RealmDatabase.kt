package com.example.data.local

import com.example.data.model.*
import io.realm.kotlin.Realm
import io.realm.kotlin.RealmConfiguration

object RealmDatabase {
    private var realm: Realm? = null

    fun getRealm(): Realm {
        return realm ?: synchronized(this) {
            val config = RealmConfiguration.Builder(
                schema = setOf(
                    User::class,
                    Guide::class,
                    Booking::class,
                    GuideReview::class,
                    Notification::class,
                    Destination::class,
                    Review::class,
                    Favorite::class,
                    Festival::class,
                    TravelTip::class,
                    TripPlan::class,
                    ChatMessage::class,
                    EmergencyContact::class
                )
            )
            .name("smart_nepal_mongodb.realm")
            .schemaVersion(1)
            .deleteRealmIfMigrationNeeded() // For development ease
            .build()
            
            val instance = Realm.open(config)
            realm = instance
            instance
        }
    }
}
