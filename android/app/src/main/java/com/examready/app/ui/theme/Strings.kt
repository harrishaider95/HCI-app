package com.examready.app.ui.theme

object ExamStrings {
    fun tabHome(lang: String) = if (lang == "ur") "ہوم" else "Home"
    fun tabStudy(lang: String) = if (lang == "ur") "مطالعہ" else "Study"
    fun tabPractice(lang: String) = if (lang == "ur") "مشق" else "Practice"
    fun tabProgress(lang: String) = if (lang == "ur") "پیشرفت" else "Progress"
    fun tabProfile(lang: String) = if (lang == "ur") "پروفائل" else "Profile"

    fun nextUp(lang: String) = if (lang == "ur") "اگلا اہم باب" else "Next up for you"
    fun todaysGoal(lang: String) = if (lang == "ur") "آج کا ہدف" else "Today's goal"
    fun startLearning(lang: String) = if (lang == "ur") "مطالعہ جاری رکھیں" else "Continue learning"
    fun pastPapers(lang: String) = if (lang == "ur") "گزشتہ پرچے" else "Past papers"
    fun guessPaper(lang: String) = if (lang == "ur") "گیس پیپر" else "Guess paper"
    fun syllabusCovered(lang: String) = if (lang == "ur") "نصاب مکمل" else "Syllabus covered"
    fun averageScore(lang: String) = if (lang == "ur") "اوسط اسکور" else "Average score"
    fun studyOrderTitle(lang: String) = if (lang == "ur") "مطالعے کی ترتیب" else "Study order"
    fun practiceTitle(lang: String) = if (lang == "ur") "امتحانی مشق" else "Practice"
    fun profileSettingsTitle(lang: String) = if (lang == "ur") "پروفائل اور ترتیبات" else "Profile & settings"
    fun remindersTitle(lang: String) = if (lang == "ur") "یاد دہانیاں" else "Reminders"
    fun notificationsTitle(lang: String) = if (lang == "ur") "اطلاعات" else "Notifications"
    fun accountSettingsTitle(lang: String) = if (lang == "ur") "اکاؤنٹ کی ترتیبات" else "Account settings"
    fun saveChanges(lang: String) = if (lang == "ur") "تبدیلیاں محفوظ کریں" else "Save changes"
    fun offlineBanner(lang: String) =
        if (lang == "ur") "آپ آف لائن ہیں — محفوظ ابواب اور مشق اب بھی دستیاب ہیں"
        else "You are offline"
}
