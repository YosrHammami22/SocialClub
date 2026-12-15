package com.yosrhammami.socialclub.data.firestore

import com.google.firebase.firestore.FirebaseFirestore
import com.yosrhammami.socialclub.data.remote.AttendeeDto
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

class AttendeeRemoteDataSource @Inject constructor(private val firestore: FirebaseFirestore) {

    suspend fun findAttendeeByEmail(email: String): AttendeeDto? {
        val snapshot = firestore.collection("attendees")
            .whereEqualTo(
                "email",
                email
            )
            .limit(1)
            .get()
            .await()

        val document = snapshot.documents.firstOrNull() ?: return null
        val dto = document.toObject(AttendeeDto::class.java) ?: return null
        return dto
    }

    suspend fun getAttendee(personId: String): AttendeeDto? {
        val snapshot = firestore.collection("attendees")
            .document(personId)
            .get()
            .await()

        return snapshot.toObject(AttendeeDto::class.java)
    }

    // update() (not set()) so only this one field is touched, and it fails if the document doesn't exist
    // instead of silently creating a half-empty attendee.
    suspend fun updateAuthUid(attendeeId: String, authUid: String) {
        firestore.collection("attendees")
            .document(attendeeId)
            .update(
                "authUid",
                authUid
            )
            .await()
    }
}
