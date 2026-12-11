package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AlertCategory
import com.example.data.model.CalculationType
import com.example.data.model.CaseCategory
import com.example.data.model.CaseStatus
import com.example.data.model.ChatMessageRecord
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.data.model.LexiaAiMode
import com.example.data.model.PlanTier
import com.example.data.model.SavedCalculation
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await

class LegalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para acceder a tus datos.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "La sesión activa cambió; operación cancelada." }
        }
        return uid
    }

    /**
     * Un listener en tiempo real no debe morir por un corte de red: se reintenta con
     * espera exponencial (máx. 15 s) ante errores transitorios de Firestore. Los errores
     * definitivos (permisos, datos inválidos) se propagan de inmediato.
     */
    private fun <T> Flow<T>.retryTransientFirestoreErrors(): Flow<T> = retryWhen { cause, attempt ->
        val firestoreError = generateSequence(cause) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val retryable = when (firestoreError?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
            FirebaseFirestoreException.Code.INTERNAL,
            FirebaseFirestoreException.Code.UNKNOWN -> true
            null -> cause is java.io.IOException
            else -> false
        }
        if (!retryable) return@retryWhen false
        delay((1_000L shl attempt.coerceAtMost(4L).toInt()).coerceAtMost(15_000L))
        true
    }

    private fun <T> Flow<T>.guardFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .retryTransientFirestoreErrors()
                .guardFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeCases(userId: String): Flow<List<LegalCase>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/expedientes"
        emitAll(
            db.collection("users").document(uid).collection("expedientes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LegalCase::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .retryTransientFirestoreErrors()
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCalculations(userId: String): Flow<List<SavedCalculation>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/calculos"
        emitAll(
            db.collection("users").document(uid).collection("calculos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedCalculation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .retryTransientFirestoreErrors()
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAlerts(userId: String): Flow<List<LegalAlert>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/alertas"
        emitAll(
            db.collection("users").document(uid).collection("alertas")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LegalAlert::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .retryTransientFirestoreErrors()
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeChatMessages(userId: String): Flow<List<ChatMessageRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chatMessages"
        emitAll(
            db.collection("users").document(uid).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .retryTransientFirestoreErrors()
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId(user.uid)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Profesional Legal")
                    .take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user.email?.take(120),
                    "role" to UserRole.ABOGADO.name,
                    "planTier" to PlanTier.FREE.name,
                    "biometricEnabled" to false,
                    "alertsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()

                seedOfficialReferenceAlerts(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedOfficialReferenceAlerts(uid: String) {
        val alertsCol = db.collection("users").document(uid).collection("alertas")
        val initialAlerts = listOf(
            mapOf(
                "userId" to uid,
                "titulo" to "Verificación oficial BACN — Leyes Paraguayas",
                "resumen" to "Recuerda cotejar el texto vigente de la Ley N° 1376/88, Ley N° 213/93 y Ley N° 7593/2025 en la Base Oficial BACN.",
                "fuenteNombre" to "BACN — Leyes Paraguayas",
                "fuenteUrl" to "https://www.bacn.gov.py/leyes-paraguayas",
                "categoria" to AlertCategory.LEGISLACION.name,
                "leida" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "userId" to uid,
                "titulo" to "Portal de Jurisprudencia e Ingresos CSJ",
                "resumen" to "Accede a Acuerdos y Sentencias desde 1995 y controla tus actuaciones procesales en los portales de la Corte Suprema de Justicia.",
                "fuenteNombre" to "CSJ Jurisprudencia",
                "fuenteUrl" to "https://www.csj.gov.py/jurisprudencia/",
                "categoria" to AlertCategory.JURISPRUDENCIA.name,
                "leida" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        initialAlerts.forEach { data ->
            alertsCol.document().set(data).await()
        }
    }

    suspend fun updateUserSettings(
        userId: String,
        displayName: String,
        role: UserRole,
        biometricEnabled: Boolean,
        alertsEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "El nombre no puede estar vacío." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "role" to role.name,
                    "biometricEnabled" to biometricEnabled,
                    "alertsEnabled" to alertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSelectedPlan(userId: String, plan: PlanTier): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "planTier" to plan.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCase(
        userId: String,
        caratula: String,
        numeroExpediente: String,
        juzgado: String,
        categoria: CaseCategory,
        montoGs: Long,
        ultimaActuacion: String?,
        proximoVencimiento: String?,
        vigilanciaActiva: Boolean
    ): Result<Unit> {
        var path = "users/$userId/expedientes"
        return try {
            val uid = requireUserId(userId)
            val cleanCaratula = caratula.trim().take(160)
            val cleanNumero = numeroExpediente.trim().take(40)
            val cleanJuzgado = juzgado.trim().take(120)
            require(cleanCaratula.length >= 2) { "La carátula debe tener al menos 2 caracteres." }
            require(cleanNumero.length >= 2) { "El N° de expediente debe tener al menos 2 caracteres." }
            require(cleanJuzgado.length >= 2) { "El juzgado o tribunal es obligatorio." }
            val safeMonto = montoGs.coerceIn(0L, 1_000_000_000_000L)

            val docRef = db.collection("users").document(uid).collection("expedientes").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "caratula" to cleanCaratula,
                "numeroExpediente" to cleanNumero,
                "juzgado" to cleanJuzgado,
                "categoria" to categoria.name,
                "estado" to CaseStatus.ACTIVO.name,
                "montoGs" to safeMonto,
                "ultimaActuacion" to ultimaActuacion?.trim()?.takeIf { it.isNotEmpty() }?.take(240),
                "proximoVencimiento" to proximoVencimiento?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "vigilanciaActiva" to vigilanciaActiva,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaseProgress(
        userId: String,
        caseId: String,
        estado: CaseStatus,
        ultimaActuacion: String?,
        proximoVencimiento: String?,
        vigilanciaActiva: Boolean
    ): Result<Unit> {
        val path = "users/$userId/expedientes/$caseId"
        return try {
            val uid = requireUserId(userId)
            require(caseId.isNotBlank()) { "ID de expediente inválido." }
            val docRef = db.collection("users").document(uid).collection("expedientes").document(caseId)
            val updateMap = mutableMapOf<String, Any>(
                "estado" to estado.name,
                "vigilanciaActiva" to vigilanciaActiva,
                "updatedAt" to FieldValue.serverTimestamp(),
                "ultimaActuacion" to (
                    ultimaActuacion?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
                        ?: FieldValue.delete()
                    ),
                "proximoVencimiento" to (
                    proximoVencimiento?.trim()?.takeIf { it.isNotEmpty() }?.take(60)
                        ?: FieldValue.delete()
                    )
            )
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCase(userId: String, caseId: String): Result<Unit> {
        val path = "users/$userId/expedientes/$caseId"
        return try {
            val uid = requireUserId(userId)
            require(caseId.isNotBlank()) { "ID de expediente inválido." }
            db.collection("users").document(uid).collection("expedientes").document(caseId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCalculation(
        userId: String,
        tipo: CalculationType,
        titulo: String,
        montoBase: Long,
        resultadoMin: Long,
        resultadoMax: Long,
        detalle: String,
        fundamentoLegal: String
    ): Result<Unit> {
        var path = "users/$userId/calculos"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("calculos").document()
            path = docRef.path
            val cleanTitle = titulo.trim().take(140).let {
                if (it.length < 2) tipo.label else it
            }
            val cleanDetalle = detalle.trim().take(300).ifEmpty { "Cálculo orientativo" }
            val cleanFundamento = fundamentoLegal.trim().take(200).let {
                if (it.length < 2) "Ley N° 1376/88" else it
            }
            val payload = mapOf(
                "userId" to uid,
                "tipo" to tipo.name,
                "titulo" to cleanTitle,
                "montoBase" to montoBase.coerceIn(0L, 1_000_000_000_000L),
                "resultadoMin" to resultadoMin.coerceIn(0L, 1_000_000_000_000L),
                "resultadoMax" to resultadoMax.coerceIn(0L, 1_000_000_000_000L),
                "detalle" to cleanDetalle,
                "fundamentoLegal" to cleanFundamento,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalculation(userId: String, calcId: String): Result<Unit> {
        val path = "users/$userId/calculos/$calcId"
        return try {
            val uid = requireUserId(userId)
            require(calcId.isNotBlank()) { "ID de cálculo inválido." }
            db.collection("users").document(uid).collection("calculos").document(calcId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addAlert(
        userId: String,
        titulo: String,
        resumen: String,
        fuenteNombre: String,
        fuenteUrl: String,
        categoria: AlertCategory
    ): Result<Unit> {
        var path = "users/$userId/alertas"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = titulo.trim().take(140)
            val cleanSummary = resumen.trim().take(400)
            require(cleanTitle.length >= 2) { "El título de la alerta es obligatorio." }
            require(cleanSummary.length >= 2) { "El resumen de la alerta es obligatorio." }
            val docRef = db.collection("users").document(uid).collection("alertas").document()
            path = docRef.path
            val cleanSourceName = fuenteNombre.trim().take(80).let {
                if (it.length < 2) "CSJ Portal" else it
            }
            val cleanSourceUrl = fuenteUrl.trim().take(250).let {
                if (it.length < 10) "https://www.csj.gov.py/portal" else it
            }
            val payload = mapOf(
                "userId" to uid,
                "titulo" to cleanTitle,
                "resumen" to cleanSummary,
                "fuenteNombre" to cleanSourceName,
                "fuenteUrl" to cleanSourceUrl,
                "categoria" to categoria.name,
                "leida" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAlertRead(userId: String, alertId: String, leida: Boolean): Result<Unit> {
        val path = "users/$userId/alertas/$alertId"
        return try {
            val uid = requireUserId(userId)
            require(alertId.isNotBlank()) { "ID de alerta inválido." }
            db.collection("users").document(uid).collection("alertas").document(alertId).update(
                mapOf(
                    "leida" to leida,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(userId: String, alertId: String): Result<Unit> {
        val path = "users/$userId/alertas/$alertId"
        return try {
            val uid = requireUserId(userId)
            require(alertId.isNotBlank()) { "ID de alerta inválido." }
            db.collection("users").document(uid).collection("alertas").document(alertId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun appendChatMessage(
        userId: String,
        role: String,
        texto: String,
        modo: LexiaAiMode,
        fuentes: List<String>
    ): Result<Unit> {
        var path = "users/$userId/chatMessages"
        return try {
            val uid = requireUserId(userId)
            val cleanText = texto.trim().take(8000)
            require(cleanText.isNotEmpty()) { "El mensaje no puede estar vacío." }
            val docRef = db.collection("users").document(uid).collection("chatMessages").document()
            path = docRef.path
            val safeSources = fuentes
                .map { it.trim() }
                .filter { it.startsWith("http") && it.length <= 250 }
                .distinct()
                .take(10)
            val payload = mapOf(
                "userId" to uid,
                "role" to if (role == "MODEL") "MODEL" else "USER",
                "texto" to cleanText,
                "modo" to modo.name,
                "fuentes" to safeSources,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(userId: String): Result<Unit> {
        val path = "users/$userId/chatMessages"
        return try {
            val uid = requireUserId(userId)
            val docs = db.collection("users").document(uid).collection("chatMessages").get().await()
            docs.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
