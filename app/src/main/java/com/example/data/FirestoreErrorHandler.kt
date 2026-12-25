package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

/**
 * Translates Firestore, authentication, network, and validation failures into
 * clear user-facing Arabic or English messages so buttons never show vague errors.
 */
fun firestoreUserErrorMessage(error: Throwable, isArabic: Boolean): String {
    val causes = generateSequence(error) { it.cause }
    val fsEx = causes.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
    if (fsEx != null) {
        return when (fsEx.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                if (isArabic) "لا تملك صلاحية تنفيذ هذا الإجراء. تأكد من تسجيل الدخول بحساب مشرف مخوّل."
                else "Permission denied. Sign in with an authorized admin account."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول مجدداً ثم إعادة المحاولة."
                else "Your session expired. Please sign in again and retry."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                if (isArabic) "لا يوجد اتصال بالإنترنت أو تعذر الوصول للخادم حالياً."
                else "You appear to be offline or the server is unreachable."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                if (isArabic) "انتهت مهلة الاتصال بالخادم. تحقق من الشبكة وحاول مرة أخرى."
                else "Request timed out. Check your connection and try again."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                if (isArabic) "العنصر المطلوب غير موجود أو تم حذفه مسبقاً."
                else "The requested item was not found or was already removed."
            FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                if (isArabic) "هذا السجل موجود مسبقاً."
                else "This record already exists."
            FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                if (isArabic) "البيانات المدخلة غير صالحة أو ناقصة. راجع الحقول ثم أعد المحاولة."
                else "Invalid or incomplete data. Review the fields and try again."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                if (isArabic) "تم تجاوز حد الطلبات مؤقتاً. انتظر قليلاً ثم أعد المحاولة."
                else "Service quota reached temporarily. Please wait and retry."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                if (isArabic) "تعذر تنفيذ العملية في الحالة الحالية. حدّث الصفحة وحاول مجدداً."
                else "Operation cannot complete in the current state. Refresh and retry."
            else ->
                if (isArabic) "تعذر إتمام العملية (${fsEx.code.name}). حاول مرة أخرى."
                else "Operation failed (${fsEx.code.name}). Please try again."
        }
    }
    val root = causes.firstOrNull { it !is CancellationException } ?: error
    return when (root) {
        is IllegalArgumentException -> {
            val msg = root.message?.trim().orEmpty()
            if (msg.isNotBlank()) msg
            else if (isArabic) "تحقق من صحة البيانات المدخلة." else "Please verify the entered fields."
        }
        is IllegalStateException -> {
            val msg = root.message?.trim().orEmpty()
            if (msg.contains("sign", ignoreCase = true) || msg.contains("auth", ignoreCase = true) || msg.contains("تسجيل")) {
                if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف."
                else "Session expired. Please sign in with an admin account."
            } else if (msg.isNotBlank()) msg
            else if (isArabic) "تعذر تنفيذ الطلب في الحالة الحالية." else "Unable to complete the request right now."
        }
        else -> {
            val msg = root.localizedMessage?.trim().orEmpty()
            if (msg.isNotBlank()) msg
            else if (isArabic) "حدث خطأ غير متوقع. حاول مرة أخرى." else "An unexpected error occurred. Please try again."
        }
    }
}

