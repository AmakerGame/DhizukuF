package com.EdS.DhizukuF.ui.page.settings.logs

import android.content.Context
import com.EdS.DhizukuF.R

/**
 * Journal texts are saved in English (stable for exported files and bug reports). The screen shows them in the
 * language of the app: a known text is replaced by its string resource, anything else is shown as it was saved.
 */
private val exactTexts: Map<String, Int> = mapOf(
    "Needs \"Enable dangerous commands\" in Security" to R.string.log_msg_needs_dangerous,
    "Permission check passed" to R.string.log_msg_check_passed,
    "Foreground service created" to R.string.log_msg_service_created,
    "Foreground service destroyed" to R.string.log_msg_service_destroyed,
    "Changed in App management" to R.string.log_msg_app_mgmt_changed,
    "Blocked in App management" to R.string.log_msg_app_mgmt_blocked,
    "Unblocked in App management (not allowed)" to R.string.log_msg_app_mgmt_unblocked,
    "Decision in the permission dialog" to R.string.log_msg_dialog_decision,
    "dish terminal asks for approval" to R.string.log_msg_dish_asks,
    "Permission dialog" to R.string.log_msg_perm_dialog,
    "Dhizuku is switched off in Settings" to R.string.log_msg_dhizuku_off,
    "The app is not approved" to R.string.log_msg_not_approved,
    "The app is blocked" to R.string.log_msg_blocked,
    "The app is not allowed" to R.string.log_msg_not_allowed,
    "The signature of the app cannot be read" to R.string.log_msg_sig_unreadable,
    "The app was updated with another signature" to R.string.log_msg_sig_changed,
    "The system refused the call" to R.string.log_msg_refused,
    "Exception" to R.string.log_msg_exception,
    "Another dish request of this app is already waiting" to R.string.log_msg_dish_waiting,
    "Too many dish requests are waiting, try again later" to R.string.log_msg_dish_too_many,
    "Waiting for the approval was interrupted" to R.string.log_msg_wait_interrupted,
    "dish terminal access switched on" to R.string.log_msg_dish_on,
    "dish terminal access switched off" to R.string.log_msg_dish_off,
    "Dhizuku API access switched on" to R.string.log_msg_api_on,
    "Dhizuku API access switched off" to R.string.log_msg_api_off,
)

private val ownerNames: Map<String, Int> = mapOf(
    "Device Owner" to R.string.log_owner_device,
    "Profile Owner" to R.string.log_owner_profile,
    "Administrator" to R.string.log_owner_admin,
    "not an owner" to R.string.log_owner_none,
)

private val ownerStart = Regex("^Owner status at start: (.+)$")
private val ownerChange = Regex("^(.+) -> (.+)$")
private val dishExit = Regex("^dish, exit code (-?\\d+)$")
private val exitCode = Regex("^exit code (-?\\d+)$")
private val internalError = Regex("^Internal error \\((.+)\\)$")
private val crash = Regex("^Crash in thread (.+)$")

fun Context.localizedLog(text: String): String {
    exactTexts[text]?.let { return getString(it) }
    ownerStart.matchEntire(text)?.let { m ->
        val owner = ownerNames[m.groupValues[1]] ?: return text
        return getString(R.string.log_msg_owner_start, getString(owner))
    }
    ownerChange.matchEntire(text)?.let { m ->
        val from = ownerNames[m.groupValues[1]] ?: return text
        val to = ownerNames[m.groupValues[2]] ?: return text
        return getString(R.string.log_msg_owner_change, getString(from), getString(to))
    }
    dishExit.matchEntire(text)?.let { return getString(R.string.log_msg_dish_exit, it.groupValues[1].toInt()) }
    exitCode.matchEntire(text)?.let { return getString(R.string.log_msg_exit_code, it.groupValues[1].toInt()) }
    internalError.matchEntire(text)?.let { return getString(R.string.log_msg_internal_error, it.groupValues[1]) }
    crash.matchEntire(text)?.let { return getString(R.string.log_msg_crash, it.groupValues[1]) }
    return text
}
