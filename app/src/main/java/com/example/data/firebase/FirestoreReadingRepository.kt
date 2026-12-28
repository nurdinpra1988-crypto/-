package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.GoalChangeItem
import com.example.data.PremiumSubmitItem
import com.example.data.ReadingSubmitItem
import com.example.data.StudentReadingDraft
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreReadingRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("กรุณาเข้าสู่ระบบด้วย Google ก่อนบันทึกข้อมูล")
  }

  fun observeReadingRecords(userId: String): Flow<List<ReadingRecord>> = flow {
    val path = "users/$userId/reading_records"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("reading_records")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ReadingRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeGoalRecords(userId: String): Flow<List<GoalRecord>> = flow {
    val path = "users/$userId/goal_records"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("goal_records")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            GoalRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observePremiumRecords(userId: String): Flow<List<PremiumRecord>> = flow {
    val path = "users/$userId/premium_records"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("premium_records")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            PremiumRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveReadingBatch(
    room: String,
    dateIso: String,
    entries: List<Pair<StudentReadingDraft, ReadingSubmitItem>>,
  ): Result<List<String>> {
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/reading_records"
    return try {
      val currentUid = requireUserId()
      val safeRoom = room.trim().take(60)
      val safeDate = dateIso.trim()
      require(safeRoom.isNotBlank()) { "ห้องเรียนต้องไม่ว่าง" }
      require(safeDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "รูปแบบวันที่ไม่ถูกต้อง" }

      val colRef = db.collection("users").document(currentUid).collection("reading_records")
      path = colRef.path
      val createdIds = mutableListOf<String>()

      entries.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { (draft, item) ->
          val pageVal = item.page.toLongOrNull() ?: 0L
          require(pageVal in 1L..1000L) { "${item.name}: เลขหน้าต้องอยู่ระหว่าง 1–1000" }
          val docRef = colRef.document()
          createdIds.add(docRef.id)
          val payload =
            mapOf(
              "userId" to currentUid,
              "room" to safeRoom,
              "homeRoom" to draft.homeRoom.trim().ifBlank { safeRoom }.take(60),
              "date" to safeDate,
              "studentName" to item.name.trim().take(120),
              "type" to item.type.trim().take(40),
              "page" to pageVal,
              "passed" to item.passed,
              "sheetSynced" to false,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          batch.set(docRef, payload)
        }
        batch.commit().await()
      }
      Result.success(createdIds)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun markReadingRecordsSynced(recordIds: List<String>): Result<Unit> {
    if (recordIds.isEmpty()) return Result.success(Unit)
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/reading_records"
    return try {
      val currentUid = requireUserId()
      val colRef = db.collection("users").document(currentUid).collection("reading_records")
      path = colRef.path
      recordIds.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { id ->
          if (id.isNotBlank()) {
            batch.update(
              colRef.document(id),
              mapOf(
                "sheetSynced" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveGoalBatch(
    room: String,
    dateIso: String,
    changes: List<GoalChangeItem>,
  ): Result<List<String>> {
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/goal_records"
    return try {
      val currentUid = requireUserId()
      val safeRoom = room.trim().take(60)
      val safeDate = dateIso.trim()
      require(safeRoom.isNotBlank()) { "ห้องเรียนต้องไม่ว่าง" }
      require(safeDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "รูปแบบวันที่ไม่ถูกต้อง" }

      val colRef = db.collection("users").document(currentUid).collection("goal_records")
      path = colRef.path
      val createdIds = mutableListOf<String>()

      changes.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { change ->
          val docRef = colRef.document()
          createdIds.add(docRef.id)
          val payload =
            mapOf(
              "userId" to currentUid,
              "room" to safeRoom,
              "date" to safeDate,
              "studentName" to change.name.trim().take(120),
              "itemId" to change.item.trim().take(80),
              "passed" to change.passed,
              "sheetSynced" to false,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          batch.set(docRef, payload)
        }
        batch.commit().await()
      }
      Result.success(createdIds)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun markGoalRecordsSynced(recordIds: List<String>): Result<Unit> {
    if (recordIds.isEmpty()) return Result.success(Unit)
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/goal_records"
    return try {
      val currentUid = requireUserId()
      val colRef = db.collection("users").document(currentUid).collection("goal_records")
      path = colRef.path
      recordIds.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { id ->
          if (id.isNotBlank()) {
            batch.update(
              colRef.document(id),
              mapOf(
                "sheetSynced" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun savePremiumBatch(
    dateIso: String,
    items: List<PremiumSubmitItem>,
  ): Result<List<String>> {
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/premium_records"
    return try {
      val currentUid = requireUserId()
      val safeDate = dateIso.trim()
      require(safeDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "รูปแบบวันที่ไม่ถูกต้อง" }

      val colRef = db.collection("users").document(currentUid).collection("premium_records")
      path = colRef.path
      val createdIds = mutableListOf<String>()

      items.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { item ->
          val ayahVal = item.ayah.toLongOrNull() ?: 0L
          require(item.surah in 1..114) { "หมายเลขซูเราะฮ์ต้องอยู่ระหว่าง 1–114" }
          require(ayahVal in 1L..300L) { "${item.name}: เลขอายัตต้องอยู่ระหว่าง 1–300" }
          val docRef = colRef.document()
          createdIds.add(docRef.id)
          val payload =
            mapOf(
              "userId" to currentUid,
              "date" to safeDate,
              "studentName" to item.name.trim().take(120),
              "surahNo" to item.surah.toLong(),
              "ayah" to ayahVal,
              "done" to item.done,
              "sheetSynced" to false,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          batch.set(docRef, payload)
        }
        batch.commit().await()
      }
      Result.success(createdIds)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun markPremiumRecordsSynced(recordIds: List<String>): Result<Unit> {
    if (recordIds.isEmpty()) return Result.success(Unit)
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/premium_records"
    return try {
      val currentUid = requireUserId()
      val colRef = db.collection("users").document(currentUid).collection("premium_records")
      path = colRef.path
      recordIds.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { id ->
          if (id.isNotBlank()) {
            batch.update(
              colRef.document(id),
              mapOf(
                "sheetSynced" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeThaiReadingRecords(userId: String): Flow<List<ThaiReadingRecord>> = flow {
    val path = "users/$userId/thai_reading_records"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("thai_reading_records")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ThaiReadingRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveThaiReadingBatch(
    room: String,
    dateIso: String,
    items: List<Triple<String, String, Pair<Long, Boolean>>>,
  ): Result<List<String>> {
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/thai_reading_records"
    return try {
      val currentUid = requireUserId()
      val safeRoom = room.trim().take(60)
      val safeDate = dateIso.trim()
      require(safeRoom.isNotBlank()) { "ห้องเรียนต้องไม่ว่าง" }
      require(safeDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "รูปแบบวันที่ไม่ถูกต้อง" }

      val validBooks = setOf("เล่ม 1", "เล่ม 2", "เล่ม 3", "เล่ม 4", "หนังสือ")
      val colRef = db.collection("users").document(currentUid).collection("thai_reading_records")
      path = colRef.path
      val createdIds = mutableListOf<String>()

      items.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { (studentName, bookType, pageAndPassed) ->
          val (pageVal, passed) = pageAndPassed
          val safeBook = bookType.trim()
          require(safeBook in validBooks) { "ประเภทเล่มไม่ถูกต้อง: $safeBook" }
          val maxPage = if (safeBook == "หนังสือ") 200L else 45L
          require(pageVal in 1L..maxPage) { "$studentName: $safeBook ต้องมีเลขหน้า 1–$maxPage" }
          val docRef = colRef.document()
          createdIds.add(docRef.id)
          val payload =
            mapOf(
              "userId" to currentUid,
              "room" to safeRoom,
              "date" to safeDate,
              "studentName" to studentName.trim().take(120),
              "bookType" to safeBook,
              "page" to pageVal,
              "passed" to passed,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          batch.set(docRef, payload)
        }
        batch.commit().await()
      }
      Result.success(createdIds)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteThaiReadingRecord(recordId: String): Result<Unit> {
    if (recordId.isBlank()) return Result.success(Unit)
    val uid = auth.currentUser?.uid
    var path = "users/${uid ?: "unauthenticated"}/thai_reading_records/$recordId"
    return try {
      val currentUid = requireUserId()
      val docRef =
        db.collection("users")
          .document(currentUid)
          .collection("thai_reading_records")
          .document(recordId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private companion object {
    const val BATCH_CHUNK_SIZE = 450
  }
}
