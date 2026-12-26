package com.example.lab.data

object LabCurriculumCatalog {
    val allLessons: List<LabLesson> by lazy {
        LabLessonsBeginner.lessons + LabLessonsIntermediate.lessons + LabLessonsAdvanced.lessons
    }

    fun lessonById(id: String): LabLesson? = allLessons.firstOrNull { it.id == id }

    fun lessonsByLevel(level: LabLevel): List<LabLesson> = allLessons.filter { it.level == level }

    /**
     * Maps real-world finding CWE/category/title keywords to the most relevant educational lesson
     * without mixing lab data into production assessments.
     */
    fun recommendLessonForFinding(cweId: String, category: String, title: String): LabLesson {
        val haystack = "$cweId $category $title".lowercase()
        val id = when {
            "cwe-89" in haystack || "sql" in haystack -> "les_int_sqli"
            "cwe-79" in haystack || "xss" in haystack || "reflection" in haystack -> "les_int_xss"
            "cwe-352" in haystack || "csrf" in haystack -> "les_int_csrf"
            "cwe-639" in haystack || "idor" in haystack -> "les_int_idor"
            "cwe-918" in haystack || "ssrf" in haystack -> "les_int_ssrf"
            "cwe-942" in haystack || "cors" in haystack -> "les_int_headers"
            "cwe-614" in haystack || "cookie" in haystack -> "les_beg_cookies"
            "cwe-319" in haystack || "tls" in haystack || "hsts" in haystack || "mixed" in haystack -> "les_beg_http"
            "cwe-295" in haystack || "cwe-297" in haystack || "cwe-298" in haystack -> "les_beg_http"
            "cwe-284" in haystack || "port" in haystack || "service exposure" in haystack -> "les_adv_network"
            "cwe-287" in haystack || "cwe-522" in haystack || "auth" in haystack -> "les_adv_auth_design"
            "cwe-798" in haystack || "secret" in haystack || "cwe-328" in haystack -> "les_adv_code_review"
            "cwe-1104" in haystack || "dependency" in haystack -> "les_int_deps"
            "cwe-524" in haystack || "api" in haystack -> "les_int_api"
            "cwe-200" in haystack || "cwe-209" in haystack || "stack trace" in haystack || "robots" in haystack -> "les_beg_misconfig"
            "csp" in haystack || "frame" in haystack || "nosniff" in haystack || "header" in haystack -> "les_int_headers"
            else -> "les_beg_intro"
        }
        return lessonById(id) ?: allLessons.first()
    }
}
