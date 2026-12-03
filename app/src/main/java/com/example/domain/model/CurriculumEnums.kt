package com.example.domain.model

enum class GradeLevel(val number: Int, val titleAr: String, val shortTitleAr: String) {
    GRADE_1(1, "الصف الأول الابتدائي", "أولى ابتدائي"),
    GRADE_2(2, "الصف الثاني الابتدائي", "ثانية ابتدائي"),
    GRADE_3(3, "الصف الثالث الابتدائي", "ثالثة ابتدائي"),
    GRADE_4(4, "الصف الرابع الابتدائي", "رابعة ابتدائي"),
    GRADE_5(5, "الصف الخامس الابتدائي", "خامسة ابتدائي"),
    GRADE_6(6, "الصف السادس الابتدائي", "سادسة ابتدائي");

    companion object {
        fun fromNumber(number: Int): GradeLevel =
            entries.firstOrNull { it.number == number } ?: GRADE_1
    }
}

enum class Semester(val number: Int, val titleAr: String) {
    FIRST(1, "الفصل الدراسي الأول"),
    SECOND(2, "الفصل الدراسي الثاني");

    companion object {
        fun fromNumber(number: Int): Semester =
            if (number == 2) SECOND else FIRST
    }
}

enum class QuestionType(val titleAr: String) {
    MULTIPLE_CHOICE("اختيار من متعدد"),
    TRUE_FALSE("صح أم خطأ")
}

enum class DifficultyLevel(val titleAr: String, val pointsMultiplier: Int) {
    EASY("سهل", 1),
    MEDIUM("متوسط", 2),
    HARD("صعب", 3)
}

enum class ActivityType(val titleAr: String) {
    INTERACTIVE_DRILL("تدريب تفاعلي"),
    READING_PRACTICE("نشاط قرائي"),
    WRITING_EXERCISE("تمرين كتابي"),
    PROJECT_ACTIVITY("نشاط تطبيقي")
}

enum class VerificationStatus(val titleAr: String) {
    VERIFIED_OFFICIAL("معتمد رسمياً"),
    PENDING_REVIEW("قيد المراجعة"),
    DRAFT("مسودة غير معتمدة"),
    TEMPLATE_DEMO("مسودة نموذج هيكلي")
}

enum class SyncStatus(val titleAr: String) {
    LOCAL_ONLY("محلي فقط"),
    PENDING_SYNC("بانتظار المزامنة"),
    SYNCED("متزامن سحابياً"),
    CONFLICT("تعارض يتطلب مراجعة")
}

enum class ChildAvatar(val id: String, val labelAr: String) {
    STAR("star", "نجمة التفوق"),
    OWL("owl", "الباحث الذكي"),
    ROCKET("rocket", "رائد الفضاء"),
    BOOK("book", "عاشق القراءة"),
    LION("lion", "البطل الشجاع"),
    PALM("palm", "نخلة النيل");

    companion object {
        fun fromId(id: String): ChildAvatar =
            entries.firstOrNull { it.id == id } ?: STAR
    }
}
