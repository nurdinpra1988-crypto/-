package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ReadingRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val room: String = "",
  val homeRoom: String = "",
  val date: String = "",
  val studentName: String = "",
  val type: String = "",
  val page: Long = 1L,
  val passed: Boolean = false,
  val sheetSynced: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GoalRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val room: String = "",
  val date: String = "",
  val studentName: String = "",
  val itemId: String = "",
  val passed: Boolean = false,
  val sheetSynced: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PremiumRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val date: String = "",
  val studentName: String = "",
  val surahNo: Long = 1L,
  val ayah: Long = 1L,
  val done: Boolean = false,
  val sheetSynced: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ThaiReadingRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val room: String = "",
  val date: String = "",
  val studentName: String = "",
  val bookType: String = "เล่ม 1",
  val page: Long = 1L,
  val passed: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
