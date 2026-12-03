package com.example.data.sync

import com.example.data.local.ActivityEntity
import com.example.data.local.CurriculumDao
import com.example.data.local.ExamAndProgressDao
import com.example.data.local.LessonEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.SecurePreferences
import com.example.data.local.SyncQueueDao
import com.example.data.local.SyncQueueEntity
import com.example.data.local.UnitEntity
import com.example.domain.model.ActivityType
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.SyncStatus
import com.example.domain.model.VerificationStatus
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SyncBatchPayload(
    val clientTimestamp: Long,
    val items: List<SyncItemPayload>
)

@JsonClass(generateAdapter = true)
data class SyncItemPayload(
    val queueId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String
)

@JsonClass(generateAdapter = true)
data class SyncBatchResponse(
    val serverTimestamp: Long,
    val acceptedQueueIds: List<String> = emptyList(),
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteCurriculumManifest(
    val curriculumVersion: Int,
    val updatedAt: Long,
    val packageJson: String
)

interface RemoteSyncApi {
    @POST("api/v1/sync/push")
    suspend fun pushSyncBatch(@Body payload: SyncBatchPayload): Response<SyncBatchResponse>

    @GET("api/v1/curriculum/pull")
    suspend fun pullCurriculum(@Query("since") sinceTimestamp: Long): Response<RemoteCurriculumManifest>
}

sealed interface SyncExecutionResult {
    data class Success(val syncedCount: Int, val messageAr: String) : SyncExecutionResult
    data class OfflineOrDisabled(val messageAr: String) : SyncExecutionResult
    data class EndpointNotConfigured(val pendingCount: Int, val messageAr: String) : SyncExecutionResult
    data class Error(val messageAr: String) : SyncExecutionResult
}

/**
 * Offline-First Cloud Synchronization Engine & Admin Curriculum Package Importer/Exporter.
 * Enforces strict verification rule: any imported content without verified official source metadata
 * defaults to VerificationStatus.DRAFT.
 */
class SyncManager(
    private val curriculumDao: CurriculumDao,
    private val examDao: ExamAndProgressDao,
    private val syncQueueDao: SyncQueueDao,
    private val securePreferences: SecurePreferences,
    private val networkMonitor: NetworkMonitor
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    suspend fun enqueueChange(
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String
    ) {
        val item = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = entityType,
            entityId = entityId,
            operation = operation,
            payloadJson = payloadJson,
            createdAt = System.currentTimeMillis(),
            status = SyncStatus.PENDING_SYNC
        )
        syncQueueDao.enqueue(item)
    }

    suspend fun triggerSync(): SyncExecutionResult {
        val prefs = securePreferences.preferencesFlow.first()
        if (prefs.offlineOnlyMode) {
            return SyncExecutionResult.OfflineOrDisabled(
                "الوضع غير المتصل مفعّل من إعدادات ولي الأمر. البيانات محفوظة محلياً."
            )
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            return SyncExecutionResult.OfflineOrDisabled(
                "لا يوجد اتصال بالإنترنت حالياً. سيتم الاحتفاظ بالتغييرات في قائمة المزامنة."
            )
        }

        val pending = syncQueueDao.getPendingItems()
        val endpoint = prefs.cloudEndpointUrl.trim()
        if (endpoint.isBlank()) {
            return SyncExecutionResult.EndpointNotConfigured(
                pendingCount = pending.size,
                messageAr = "التخزين المحلي يعمل بكفاءة (${pending.size} عنصر جاهز للرفع). أضف رابط خادم المزامنة السحابي في الإعدادات عند الربط."
            )
        }

        if (!endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
            return SyncExecutionResult.Error("رابط خادم المزامنة غير صالح؛ يجب أن يبدأ بـ https:// أو http://")
        }

        return try {
            val normalizedBase = if (endpoint.endsWith("/")) endpoint else "$endpoint/"
            val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            val api = Retrofit.Builder()
                .baseUrl(normalizedBase)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(RemoteSyncApi::class.java)

            var syncedCount = 0
            if (pending.isNotEmpty()) {
                val batch = SyncBatchPayload(
                    clientTimestamp = System.currentTimeMillis(),
                    items = pending.map {
                        SyncItemPayload(
                            queueId = it.id,
                            entityType = it.entityType,
                            entityId = it.entityId,
                            operation = it.operation,
                            payloadJson = it.payloadJson
                        )
                    }
                )
                val response = api.pushSyncBatch(batch)
                if (response.isSuccessful) {
                    val accepted = response.body()?.acceptedQueueIds ?: pending.map { it.id }
                    accepted.forEach { qId ->
                        syncQueueDao.updateQueueItemStatus(qId, SyncStatus.SYNCED, null)
                        val match = pending.firstOrNull { it.id == qId }
                        if (match?.entityType == "EXAM_ATTEMPT") {
                            examDao.updateAttemptSyncStatus(match.entityId, SyncStatus.SYNCED)
                        }
                    }
                    syncedCount = accepted.size
                } else {
                    return SyncExecutionResult.Error("تعذر الاتصال بالخادم (رمز ${response.code()})")
                }
            }

            val pullResp = api.pullCurriculum(prefs.lastSyncTimestamp)
            if (pullResp.isSuccessful) {
                val manifest = pullResp.body()
                if (manifest != null && manifest.packageJson.isNotBlank()) {
                    importCurriculumPackageJson(manifest.packageJson)
                }
            }

            securePreferences.setLastSyncTimestamp(System.currentTimeMillis())
            SyncExecutionResult.Success(
                syncedCount = syncedCount,
                messageAr = "تمت المزامنة السحابية بنجاح ($syncedCount سجل)."
            )
        } catch (e: Exception) {
            SyncExecutionResult.Error("تعذر إتمام المزامنة السحابية: ${e.localizedMessage ?: "خطأ في الشبكة"}")
        }
    }

    suspend fun exportCurriculumPackageJson(): String {
        val units = curriculumDao.getAllUnitsOnce()
        val lessons = curriculumDao.getAllLessonsOnce()
        val activities = curriculumDao.getAllActivitiesOnce()
        val questions = curriculumDao.getAllQuestionsOnce()

        val root = JSONObject().apply {
            put("schemaVersion", 2)
            put("app", "مدرستي")
            put("exportedAt", System.currentTimeMillis())
            put("units", JSONArray().apply {
                units.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("subjectId", u.subjectId)
                        put("gradeNumber", u.gradeNumber)
                        put("semester", u.semester)
                        put("unitNumber", u.unitNumber)
                        put("titleAr", u.titleAr)
                        put("descriptionAr", u.descriptionAr)
                        put("verificationStatus", u.verificationStatus.name)
                        put("sourceReference", u.sourceReference)
                    })
                }
            })
            put("lessons", JSONArray().apply {
                lessons.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("unitId", l.unitId)
                        put("subjectId", l.subjectId)
                        put("gradeNumber", l.gradeNumber)
                        put("semester", l.semester)
                        put("lessonOrder", l.lessonOrder)
                        put("titleAr", l.titleAr)
                        put("summaryAr", l.summaryAr)
                        put("objectivesText", l.objectivesText)
                        put("contentBodyAr", l.contentBodyAr)
                        put("explanationDetailsAr", l.explanationDetailsAr)
                        put("keyConceptsAr", l.keyConceptsAr)
                        put("officialSourceRef", l.officialSourceRef)
                        put("verificationStatus", l.verificationStatus.name)
                        put("isAvailableOffline", l.isAvailableOffline)
                    })
                }
            })
            put("activities", JSONArray().apply {
                activities.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("lessonId", a.lessonId)
                        put("unitId", a.unitId)
                        put("subjectId", a.subjectId)
                        put("gradeNumber", a.gradeNumber)
                        put("semester", a.semester)
                        put("activityOrder", a.activityOrder)
                        put("titleAr", a.titleAr)
                        put("activityType", a.activityType.name)
                        put("instructionsAr", a.instructionsAr)
                        put("exercisePromptAr", a.exercisePromptAr)
                        put("expectedAnswerHintAr", a.expectedAnswerHintAr)
                        put("officialSourceRef", a.officialSourceRef)
                        put("verificationStatus", a.verificationStatus.name)
                    })
                }
            })
            put("questions", JSONArray().apply {
                questions.forEach { q ->
                    put(JSONObject().apply {
                        put("id", q.id)
                        put("lessonId", q.lessonId)
                        put("unitId", q.unitId)
                        put("subjectId", q.subjectId)
                        put("gradeNumber", q.gradeNumber)
                        put("semester", q.semester)
                        put("questionTextAr", q.questionTextAr)
                        put("questionType", q.questionType.name)
                        put("difficulty", q.difficulty.name)
                        put("optionA", q.optionA)
                        put("optionB", q.optionB)
                        put("optionC", q.optionC)
                        put("optionD", q.optionD)
                        put("correctOptionIndex", q.correctOptionIndex)
                        put("explanationAr", q.explanationAr)
                        put("officialSourceRef", q.officialSourceRef)
                        put("verificationStatus", q.verificationStatus.name)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun buildSampleImportTemplateJson(subjectId: String, gradeNumber: Int, semester: Int): String {
        val unitId = "imp_u_${gradeNumber}_${semester}"
        val lessonId = "imp_l_${gradeNumber}_${semester}"
        return JSONObject().apply {
            put("schemaVersion", 2)
            put("units", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", unitId)
                    put("subjectId", subjectId)
                    put("gradeNumber", gradeNumber)
                    put("semester", semester)
                    put("unitNumber", 2)
                    put("titleAr", "عنوان الوحدة (مسودة للاستيراد)")
                    put("descriptionAr", "وصف الوحدة")
                    put("verificationStatus", VerificationStatus.DRAFT.name)
                    put("sourceReference", "أدخل مرجع كتاب الوزارة هنا")
                })
            })
            put("lessons", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", lessonId)
                    put("unitId", unitId)
                    put("subjectId", subjectId)
                    put("gradeNumber", gradeNumber)
                    put("semester", semester)
                    put("lessonOrder", 1)
                    put("titleAr", "عنوان الدرس (مسودة)")
                    put("summaryAr", "ملخص الدرس")
                    put("objectivesText", "الهدف الأول\nالهدف الثاني")
                    put("contentBodyAr", "أدخل نص الدرس الرسمي المعتمد هنا")
                    put("explanationDetailsAr", "شرح تفصيلي مبسط للطالب")
                    put("keyConceptsAr", "مفهوم 1 • مفهوم 2")
                    put("officialSourceRef", "أدخل رقم الصفحة والكتاب")
                    put("verificationStatus", VerificationStatus.DRAFT.name)
                    put("isAvailableOffline", true)
                })
            })
            put("activities", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "${lessonId}_a1")
                    put("lessonId", lessonId)
                    put("unitId", unitId)
                    put("subjectId", subjectId)
                    put("gradeNumber", gradeNumber)
                    put("semester", semester)
                    put("activityOrder", 1)
                    put("titleAr", "نشاط تدريبي")
                    put("activityType", ActivityType.INTERACTIVE_DRILL.name)
                    put("instructionsAr", "تعليمات النشاط")
                    put("exercisePromptAr", "سؤال أو مطلوب التمرين")
                    put("expectedAnswerHintAr", "تلميح الحل")
                    put("officialSourceRef", "مرجع النشاط")
                    put("verificationStatus", VerificationStatus.DRAFT.name)
                })
            })
            put("questions", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "${lessonId}_q1")
                    put("lessonId", lessonId)
                    put("unitId", unitId)
                    put("subjectId", subjectId)
                    put("gradeNumber", gradeNumber)
                    put("semester", semester)
                    put("questionTextAr", "نص السؤال")
                    put("questionType", QuestionType.MULTIPLE_CHOICE.name)
                    put("difficulty", DifficultyLevel.EASY.name)
                    put("optionA", "الاختيار أ")
                    put("optionB", "الاختيار ب")
                    put("optionC", "الاختيار ج")
                    put("optionD", "الاختيار د")
                    put("correctOptionIndex", 0)
                    put("explanationAr", "تفسير الإجابة")
                    put("officialSourceRef", "مرجع السؤال")
                    put("verificationStatus", VerificationStatus.DRAFT.name)
                })
            })
        }.toString(2)
    }

    suspend fun importCurriculumPackageJson(rawJson: String): Result<String> {
        return try {
            val root = JSONObject(rawJson)
            val now = System.currentTimeMillis()
            val importedUnits = mutableListOf<UnitEntity>()
            val importedLessons = mutableListOf<LessonEntity>()
            val importedActivities = mutableListOf<ActivityEntity>()
            val importedQuestions = mutableListOf<QuestionEntity>()

            fun resolveSafeVerification(rawStatus: String, sourceRef: String): VerificationStatus {
                val parsed = VerificationStatus.entries.firstOrNull { it.name == rawStatus }
                return if (parsed == VerificationStatus.VERIFIED_OFFICIAL && sourceRef.isNotBlank()) {
                    VerificationStatus.VERIFIED_OFFICIAL
                } else {
                    VerificationStatus.DRAFT
                }
            }

            val unitsArr = root.optJSONArray("units")
            if (unitsArr != null) {
                for (i in 0 until unitsArr.length()) {
                    val obj = unitsArr.getJSONObject(i)
                    val srcRef = obj.optString("sourceReference", "")
                    importedUnits += UnitEntity(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        subjectId = obj.getString("subjectId"),
                        gradeNumber = obj.getInt("gradeNumber"),
                        semester = obj.optInt("semester", 1),
                        unitNumber = obj.optInt("unitNumber", i + 1),
                        titleAr = obj.getString("titleAr"),
                        descriptionAr = obj.optString("descriptionAr", ""),
                        verificationStatus = resolveSafeVerification(obj.optString("verificationStatus"), srcRef),
                        sourceReference = srcRef.ifBlank { "مسودة مستوردة — بانتظار المرجع الرسمي" },
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                }
            }

            val lessonsArr = root.optJSONArray("lessons")
            if (lessonsArr != null) {
                for (i in 0 until lessonsArr.length()) {
                    val obj = lessonsArr.getJSONObject(i)
                    val srcRef = obj.optString("officialSourceRef", "")
                    importedLessons += LessonEntity(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        unitId = obj.getString("unitId"),
                        subjectId = obj.getString("subjectId"),
                        gradeNumber = obj.getInt("gradeNumber"),
                        semester = obj.optInt("semester", 1),
                        lessonOrder = obj.optInt("lessonOrder", i + 1),
                        titleAr = obj.getString("titleAr"),
                        summaryAr = obj.optString("summaryAr", ""),
                        objectivesText = obj.optString("objectivesText", ""),
                        contentBodyAr = obj.getString("contentBodyAr"),
                        explanationDetailsAr = obj.optString("explanationDetailsAr", ""),
                        keyConceptsAr = obj.optString("keyConceptsAr", ""),
                        officialSourceRef = srcRef.ifBlank { "مسودة مستوردة — بانتظار المرجع الرسمي" },
                        verificationStatus = resolveSafeVerification(obj.optString("verificationStatus"), srcRef),
                        isAvailableOffline = obj.optBoolean("isAvailableOffline", true),
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                }
            }

            val activitiesArr = root.optJSONArray("activities")
            if (activitiesArr != null) {
                for (i in 0 until activitiesArr.length()) {
                    val obj = activitiesArr.getJSONObject(i)
                    val srcRef = obj.optString("officialSourceRef", "")
                    importedActivities += ActivityEntity(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        lessonId = obj.getString("lessonId"),
                        unitId = obj.getString("unitId"),
                        subjectId = obj.getString("subjectId"),
                        gradeNumber = obj.getInt("gradeNumber"),
                        semester = obj.optInt("semester", 1),
                        activityOrder = obj.optInt("activityOrder", i + 1),
                        titleAr = obj.getString("titleAr"),
                        activityType = ActivityType.entries.firstOrNull {
                            it.name == obj.optString("activityType")
                        } ?: ActivityType.INTERACTIVE_DRILL,
                        instructionsAr = obj.optString("instructionsAr", ""),
                        exercisePromptAr = obj.optString("exercisePromptAr", ""),
                        expectedAnswerHintAr = obj.optString("expectedAnswerHintAr", ""),
                        officialSourceRef = srcRef.ifBlank { "مسودة نشاط مستورد" },
                        verificationStatus = resolveSafeVerification(obj.optString("verificationStatus"), srcRef),
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                }
            }

            val questionsArr = root.optJSONArray("questions")
            if (questionsArr != null) {
                for (i in 0 until questionsArr.length()) {
                    val obj = questionsArr.getJSONObject(i)
                    val srcRef = obj.optString("officialSourceRef", "")
                    importedQuestions += QuestionEntity(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        lessonId = obj.getString("lessonId"),
                        unitId = obj.getString("unitId"),
                        subjectId = obj.getString("subjectId"),
                        gradeNumber = obj.getInt("gradeNumber"),
                        semester = obj.optInt("semester", 1),
                        questionTextAr = obj.getString("questionTextAr"),
                        questionType = QuestionType.entries.firstOrNull {
                            it.name == obj.optString("questionType")
                        } ?: QuestionType.MULTIPLE_CHOICE,
                        difficulty = DifficultyLevel.entries.firstOrNull {
                            it.name == obj.optString("difficulty")
                        } ?: DifficultyLevel.EASY,
                        optionA = obj.getString("optionA"),
                        optionB = obj.getString("optionB"),
                        optionC = obj.optString("optionC", ""),
                        optionD = obj.optString("optionD", ""),
                        correctOptionIndex = obj.getInt("correctOptionIndex"),
                        explanationAr = obj.optString("explanationAr", ""),
                        officialSourceRef = srcRef.ifBlank { "مسودة سؤال مستورد" },
                        verificationStatus = resolveSafeVerification(obj.optString("verificationStatus"), srcRef),
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                }
            }

            if (importedUnits.isNotEmpty()) curriculumDao.upsertUnits(importedUnits)
            if (importedLessons.isNotEmpty()) curriculumDao.upsertLessons(importedLessons)
            if (importedActivities.isNotEmpty()) curriculumDao.upsertActivities(importedActivities)
            if (importedQuestions.isNotEmpty()) curriculumDao.upsertQuestions(importedQuestions)

            Result.success(
                "تم استيراد ${importedUnits.size} وحدة، ${importedLessons.size} درس، ${importedActivities.size} نشاط، و ${importedQuestions.size} سؤال بنجاح."
            )
        } catch (e: Exception) {
            Result.failure(Exception("صيغة ملف JSON غير صالحة: ${e.localizedMessage}"))
        }
    }
}
