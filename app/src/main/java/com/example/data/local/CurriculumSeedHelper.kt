package com.example.data.local

import com.example.domain.model.ActivityType
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.SyncStatus
import com.example.domain.model.VerificationStatus

/**
 * Seeds the structural framework for Grades 1–6, Semesters 1–2, and all official Egyptian primary subjects.
 * IMPORTANT POLICY:
 * - Never invents official Egyptian Ministry of Education textbook content.
 * - Never labels sample/template items as official curriculum.
 * - Keeps all unverified/sample units, lessons, activities, and questions marked as VerificationStatus.DRAFT.
 */
object CurriculumSeedHelper {

    suspend fun seedInitialStructureIfNeeded(curriculumDao: CurriculumDao) {
        val subjects = buildAllGradeSubjects()
        if (curriculumDao.countSubjects() == 0) {
            curriculumDao.insertSubjects(subjects)
        } else {
            // Idempotently ensure any newly added official subject slots (e.g. Discover / Values) exist
            curriculumDao.insertSubjects(subjects)
        }

        val now = System.currentTimeMillis()
        if (curriculumDao.countExamBlueprints() == 0) {
            val blueprints = buildExamBlueprints(subjects, now)
            curriculumDao.upsertExamBlueprints(blueprints)
        }

        if (curriculumDao.countActivities() > 0 && curriculumDao.getAllUnitsOnce().isNotEmpty()) {
            return
        }

        val units = mutableListOf<UnitEntity>()
        val lessons = mutableListOf<LessonEntity>()
        val activities = mutableListOf<ActivityEntity>()
        val questions = mutableListOf<QuestionEntity>()

        for (grade in 1..6) {
            val gradeSubjects = subjects.filter { it.gradeNumber == grade }
            gradeSubjects.take(3).forEachIndexed { idx, subject ->
                for (semester in 1..2) {
                    val unitId = "draft_u_${subject.id}_s${semester}_1"
                    val semLabel = if (semester == 1) "الأول" else "الثاني"

                    units += UnitEntity(
                        id = unitId,
                        subjectId = subject.id,
                        gradeNumber = grade,
                        semester = semester,
                        unitNumber = 1,
                        titleAr = "وحدة مسودة: هيكل تنظيم ${subject.nameAr} (فصل $semLabel)",
                        descriptionAr = "حاوية هيكلية غير معتمدة لإضافة وحدات ${subject.nameAr} الرسمية للصف $grade.",
                        verificationStatus = VerificationStatus.DRAFT,
                        sourceReference = "مسودة هيكلية — بانتظار إدخال مرجع كتاب الوزارة",
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )

                    val lessonId = "draft_l_${subject.id}_s${semester}_1"
                    lessons += buildDraftTemplateLesson(
                        id = lessonId,
                        unitId = unitId,
                        subject = subject,
                        semester = semester,
                        order = 1,
                        now = now
                    )

                    activities += buildDraftActivitiesForLesson(
                        lessonId = lessonId,
                        unitId = unitId,
                        subject = subject,
                        semester = semester,
                        now = now
                    )

                    if (idx == 0 || idx == 1) {
                        questions += buildDraftQuestionsForLesson(
                            lessonId = lessonId,
                            unitId = unitId,
                            subject = subject,
                            semester = semester,
                            now = now
                        )
                    }
                }
            }
        }

        if (units.isNotEmpty()) curriculumDao.upsertUnits(units)
        if (lessons.isNotEmpty()) curriculumDao.upsertLessons(lessons)
        if (activities.isNotEmpty()) curriculumDao.upsertActivities(activities)
        if (questions.isNotEmpty()) curriculumDao.upsertQuestions(questions)
    }

    private fun buildAllGradeSubjects(): List<SubjectEntity> {
        val list = mutableListOf<SubjectEntity>()
        for (grade in 1..6) {
            list += SubjectEntity(
                id = "g${grade}_arabic",
                gradeNumber = grade,
                nameAr = "اللغة العربية",
                code = "ARABIC",
                descriptionAr = "القراءة والكتابة والتعبير والأساليب والتراكيب — الصف $grade",
                displayOrder = 1
            )
            list += SubjectEntity(
                id = "g${grade}_math",
                gradeNumber = grade,
                nameAr = "الرياضيات",
                code = "MATH",
                descriptionAr = "الأعداد والعمليات الحسابية والهندسة والقياس — الصف $grade",
                displayOrder = 2
            )
            list += SubjectEntity(
                id = "g${grade}_english",
                gradeNumber = grade,
                nameAr = "اللغة الإنجليزية",
                code = "ENGLISH",
                descriptionAr = "المفردات والاستماع والقراءة والتواصل — الصف $grade",
                displayOrder = 3
            )
            if (grade <= 3) {
                list += SubjectEntity(
                    id = "g${grade}_discover",
                    gradeNumber = grade,
                    nameAr = "متعدد التخصصات (اكتشف)",
                    code = "DISCOVER",
                    descriptionAr = "الاستكشاف والعلوم البيئية والمجتمع — الصف $grade",
                    displayOrder = 4
                )
            } else {
                list += SubjectEntity(
                    id = "g${grade}_science",
                    gradeNumber = grade,
                    nameAr = "العلوم",
                    code = "SCIENCE",
                    descriptionAr = "الأنظمة الحية والطاقة والمادة والظواهر الطبيعية — الصف $grade",
                    displayOrder = 4
                )
                list += SubjectEntity(
                    id = "g${grade}_social",
                    gradeNumber = grade,
                    nameAr = "الدراسات الاجتماعية",
                    code = "SOCIAL",
                    descriptionAr = "الجغرافيا والتاريخ والوطن والبيئة المصرية — الصف $grade",
                    displayOrder = 5
                )
                list += SubjectEntity(
                    id = "g${grade}_ict",
                    gradeNumber = grade,
                    nameAr = "تكنولوجيا المعلومات والاتصالات",
                    code = "ICT",
                    descriptionAr = "المهارات الرقمية والأمان الإلكتروني — الصف $grade",
                    displayOrder = 6
                )
                list += SubjectEntity(
                    id = "g${grade}_skills",
                    gradeNumber = grade,
                    nameAr = "المهارات المهنية",
                    code = "SKILLS",
                    descriptionAr = "المهارات الحياتية والعملية والإبداع — الصف $grade",
                    displayOrder = 7
                )
            }
            list += SubjectEntity(
                id = "g${grade}_religion",
                gradeNumber = grade,
                nameAr = "التربية الدينية",
                code = "RELIGION",
                descriptionAr = "العقيدة والعبادات والسيرة والأخلاق — الصف $grade",
                displayOrder = 8
            )
            list += SubjectEntity(
                id = "g${grade}_values",
                gradeNumber = grade,
                nameAr = "القيم واحترام الآخر",
                code = "VALUES",
                descriptionAr = "بناء الشخصية والتعاون والانتماء — الصف $grade",
                displayOrder = 9
            )
        }
        return list
    }

    private fun buildExamBlueprints(subjects: List<SubjectEntity>, now: Long): List<ExamBlueprintEntity> {
        val list = mutableListOf<ExamBlueprintEntity>()
        subjects.forEach { subject ->
            for (semester in 1..2) {
                val semLabel = if (semester == 1) "الأول" else "الثاني"
                list += ExamBlueprintEntity(
                    id = "bp_${subject.id}_s$semester",
                    subjectId = subject.id,
                    gradeNumber = subject.gradeNumber,
                    semester = semester,
                    titleAr = "الاختبار الشامل — ${subject.nameAr} (الفصل $semLabel)",
                    descriptionAr = "اختبار تجميعي شامل يغطي جميع وحدات ودروس ${subject.nameAr} للفصل الدراسي $semLabel.",
                    durationMinutes = 20,
                    passingScorePercent = 50,
                    questionCountTarget = 12,
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                )
            }
        }
        return list
    }

    private fun buildDraftTemplateLesson(
        id: String,
        unitId: String,
        subject: SubjectEntity,
        semester: Int,
        order: Int,
        now: Long
    ): LessonEntity {
        val semLabel = if (semester == 1) "الأول" else "الثاني"
        return LessonEntity(
            id = id,
            unitId = unitId,
            subjectId = subject.id,
            gradeNumber = subject.gradeNumber,
            semester = semester,
            lessonOrder = order,
            titleAr = "مسودة درس هيكلي — ${subject.nameAr} (الفصل $semLabel)",
            summaryAr = "نموذج مسودة يوضح طريقة تنظيم الشرح التفصيلي والمفاهيم والأنشطة قبل إدخال المنهج الرسمي.",
            objectivesText = listOf(
                "فهم طريقة تقسيم الدرس إلى شرح ومفاهيم وأنشطة تطبيقية",
                "إدخال أو استيراد النص المعتمد من كتاب الوزارة وتوثيق رقم الصفحة",
                "مراجعة الدرس والأسئلة قبل تحويل الحالة إلى معتمد رسمياً"
            ).joinToString("\n"),
            contentBodyAr = """
                تنبيه مهم: هذا المحتوى مسودة هيكلية غير معتمدة، وليس درساً من كتاب وزارة التربية والتعليم.
                
                لإدخال الدرس الرسمي:
                افتح (ولي الأمر) ← (إدارة المنهج والمحتوى) ← اختر الصف (${subject.gradeNumber}) والمادة (${subject.nameAr})، ثم عدّل الشرح التفصيلي وأضف الأنشطة والأسئلة الموثقة.
            """.trimIndent(),
            explanationDetailsAr = """
                خطوات الشرح المنظم (قالب مسودة):
                • التمهيد: ربط موضوع الدرس بخبرة الطالب اليومية.
                • العرض التدريجي: تقسيم الأفكار إلى نقاط واضحة مناسبة للمرحلة الابتدائية.
                • الخلاصة: تلخيص القاعدة أو المفهوم الأساسي قبل بدء التدريبات.
            """.trimIndent(),
            keyConceptsAr = "المفهوم الأساسي الأول • المفهوم الأساسي الثاني • مهارة التطبيق",
            officialSourceRef = "مسودة غير معتمدة — أضف مرجع كتاب الوزارة",
            verificationStatus = VerificationStatus.DRAFT,
            isAvailableOffline = true,
            curriculumVersion = 1,
            updatedAt = now,
            syncStatus = SyncStatus.LOCAL_ONLY
        )
    }

    private fun buildDraftActivitiesForLesson(
        lessonId: String,
        unitId: String,
        subject: SubjectEntity,
        semester: Int,
        now: Long
    ): List<ActivityEntity> {
        return listOf(
            ActivityEntity(
                id = "${lessonId}_act1",
                lessonId = lessonId,
                unitId = unitId,
                subjectId = subject.id,
                gradeNumber = subject.gradeNumber,
                semester = semester,
                activityOrder = 1,
                titleAr = "نشاط تدريبي هيكلي — قراءة وفهم",
                activityType = ActivityType.INTERACTIVE_DRILL,
                instructionsAr = "اقرأ شرح الدرس أعلاه ثم اكتب الفكرة الرئيسية للدرس بأسلوبك لتثبيت المعلومة.",
                exercisePromptAr = "ما الفكرة الأساسية التي يعرضها هذا الدرس التجريبي؟",
                expectedAnswerHintAr = "إرشاد: ركّز على تنظيم الدروس إلى وحدات وأنشطة واختبارات تعمل دون إنترنت.",
                officialSourceRef = "مسودة نشاط غير معتمد",
                verificationStatus = VerificationStatus.DRAFT,
                updatedAt = now
            ),
            ActivityEntity(
                id = "${lessonId}_act2",
                lessonId = lessonId,
                unitId = unitId,
                subjectId = subject.id,
                gradeNumber = subject.gradeNumber,
                semester = semester,
                activityOrder = 2,
                titleAr = "تمرين تطبيقي هيكلي — مراجعة ذاتية",
                activityType = ActivityType.WRITING_EXERCISE,
                instructionsAr = "طبّق المفاهيم المذكورة في قسم (المفاهيم الأساسية) ودوّن ملاحظة قصيرة للمراجعة.",
                exercisePromptAr = "اكتب مثالاً بسيطاً يوضح تطبيق المفهوم في حياتك اليومية.",
                expectedAnswerHintAr = "يمكن لولي الأمر مراجعة إجابة الطالب وتوجيهه من لوحة المتابعة.",
                officialSourceRef = "مسودة تمرين غير معتمد",
                verificationStatus = VerificationStatus.DRAFT,
                updatedAt = now
            )
        )
    }

    private fun buildDraftQuestionsForLesson(
        lessonId: String,
        unitId: String,
        subject: SubjectEntity,
        semester: Int,
        now: Long
    ): List<QuestionEntity> {
        val isMath = subject.code == "MATH"
        val g = subject.gradeNumber

        return if (isMath) {
            listOf(
                QuestionEntity(
                    id = "${lessonId}_q1",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - سهل] ما ناتج جمع ${g * 2} + ${g * 3}؟",
                    questionType = QuestionType.MULTIPLE_CHOICE,
                    difficulty = DifficultyLevel.EASY,
                    optionA = "${g * 4}",
                    optionB = "${g * 5}",
                    optionC = "${g * 6}",
                    optionD = "${g * 5 + 1}",
                    correctOptionIndex = 1,
                    explanationAr = "عند جمع ${g * 2} مع ${g * 3} يكون الناتج ${g * 5}.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                ),
                QuestionEntity(
                    id = "${lessonId}_q2",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - سهل] العدد ${g * 10} أكبر من العدد ${g * 5}.",
                    questionType = QuestionType.TRUE_FALSE,
                    difficulty = DifficultyLevel.EASY,
                    optionA = "صح",
                    optionB = "خطأ",
                    correctOptionIndex = 0,
                    explanationAr = "العبارة صحيحة لأن ${g * 10} ضعف ${g * 5}.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                ),
                QuestionEntity(
                    id = "${lessonId}_q3",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - متوسط] إذا كان مع تلميذ ${g * 10} جنيهاً وأنفق ${g * 4} جنيهاً، فكم يتبقى معه؟",
                    questionType = QuestionType.MULTIPLE_CHOICE,
                    difficulty = DifficultyLevel.MEDIUM,
                    optionA = "${g * 6} جنيهاً",
                    optionB = "${g * 5} جنيهاً",
                    optionC = "${g * 7} جنيهاً",
                    optionD = "${g * 4} جنيهاً",
                    correctOptionIndex = 0,
                    explanationAr = "نطرح المبلغ المنفق من المبلغ الأصلي: ${g * 10} - ${g * 4} = ${g * 6}.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                ),
                QuestionEntity(
                    id = "${lessonId}_q4",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - صعب] ناتج (${g + 3} × 2) يساوي (${g * 2} + 5).",
                    questionType = QuestionType.TRUE_FALSE,
                    difficulty = DifficultyLevel.HARD,
                    optionA = "صح",
                    optionB = "خطأ",
                    correctOptionIndex = 1,
                    explanationAr = "(${g + 3} × 2) = ${2 * g + 6} بينما (${g * 2} + 5) = ${2 * g + 5}، لذا العبارة خطأ.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                )
            )
        } else {
            listOf(
                QuestionEntity(
                    id = "${lessonId}_q1",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - سهل] أين تُحفظ الدروس والأنشطة في تطبيق مدرستي لتعمل دون إنترنت؟",
                    questionType = QuestionType.MULTIPLE_CHOICE,
                    difficulty = DifficultyLevel.EASY,
                    optionA = "في قاعدة البيانات المحلية بالجهاز",
                    optionB = "تُحذف بعد إغلاق التطبيق",
                    optionC = "تحتاج إلى اتصال دائم بالإنترنت",
                    optionD = "تُعرض في المتصفح فقط",
                    correctOptionIndex = 0,
                    explanationAr = "يعتمد تطبيق مدرستي على التخزين المحلي الكامل لتعمل الدروس والأنشطة والاختبارات دون إنترنت.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                ),
                QuestionEntity(
                    id = "${lessonId}_q2",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - متوسط] المحتوى غير الموثق بمرجع رسمي يجب أن يبقى في حالة (مسودة غير معتمدة).",
                    questionType = QuestionType.TRUE_FALSE,
                    difficulty = DifficultyLevel.MEDIUM,
                    optionA = "صح",
                    optionB = "خطأ",
                    correctOptionIndex = 0,
                    explanationAr = "صحيح، للحفاظ على دقة المنهج يجب إبقاء أي محتوى غير مراجع كمسودة حتى يتم توثيقه.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                ),
                QuestionEntity(
                    id = "${lessonId}_q3",
                    lessonId = lessonId,
                    unitId = unitId,
                    subjectId = subject.id,
                    gradeNumber = g,
                    semester = semester,
                    questionTextAr = "[مسودة تدريبية - صعب] ما الترتيب الهرمي لتنظيم المنهج داخل تطبيق مدرستي؟",
                    questionType = QuestionType.MULTIPLE_CHOICE,
                    difficulty = DifficultyLevel.HARD,
                    optionA = "الصف ← المادة ← الفصل الدراسي ← الوحدة ← الدرس والأنشطة",
                    optionB = "الدرس ← الصف ← المادة فقط",
                    optionC = "الاختبار ← الوحدة بدون دروس",
                    optionD = "الأنشطة ← الفصل الدراسي فقط",
                    correctOptionIndex = 0,
                    explanationAr = "يُنظم المنهج من الصف والمادة والفصل الدراسي ثم الوحدات والدروس والأنشطة وبنك الأسئلة.",
                    officialSourceRef = "مسودة غير معتمدة",
                    verificationStatus = VerificationStatus.DRAFT,
                    updatedAt = now
                )
            )
        }
    }
}
