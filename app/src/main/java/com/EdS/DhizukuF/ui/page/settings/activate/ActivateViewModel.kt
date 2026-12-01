package com.EdS.DhizukuF.ui.page.settings.activate

import com.EdS.DhizukuF.R
import android.annotation.SuppressLint
import android.app.admin.DeviceAdminInfo
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.app.admin.IDevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.IInterface
import android.system.Os

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.rosan.dhizuku.api.Dhizuku
import com.EdS.DhizukuF.data.common.util.has
import com.EdS.DhizukuF.data.common.util.requireDhizukuPermissionGranted
import com.EdS.DhizukuF.data.common.util.requireShizukuPermissionGranted
import com.EdS.DhizukuF.data.common.util.shizukuExec
import com.EdS.DhizukuF.server.DhizukuDAReceiver
import com.EdS.DhizukuF.server.DhizukuState
import com.EdS.DhizukuF.ui.page.settings.SettingsRoute

import kotlin.time.Duration.Companion.milliseconds

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import com.EdS.DhizukuF.data.account.repo.UserService

import org.xmlpull.v1.XmlPullParserException

import java.io.IOException
import java.lang.reflect.Field
import java.lang.reflect.InvocationTargetException

import rikka.shizuku.ShizukuBinderWrapper

class ActivateViewModel : ViewModel(), KoinComponent {
    private val context by inject<Context>()

    private val userService by inject<UserService>()

    private val packageManager by lazy {
        context.packageManager
    }

    private val devicePolicyManager by lazy {
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    }

    var state by mutableStateOf(ActivateViewState())
        private set

    fun collect() {
        collectData()
    }

    private var collectDataJob: Job? = null

    enum class OwnerType {
        Device,
        Profile,
        Administrator
    }

    var ownerType: OwnerType? = null
        private set

    fun collectData() {
        state = state.copy(loading = true)
        collectDataJob?.cancel()
        collectDataJob = viewModelScope.launch(Dispatchers.IO) {
            // https://android.googlesource.com/platform/packages/apps/Settings/+/refs/heads/android14-release/src/com/android/settings/applications/specialaccess/deviceadmin/DeviceAdminListPreferenceController.java#271

            val flags = PackageManager.GET_META_DATA

            val data = try { packageManager.queryBroadcastReceivers(
                Intent(DeviceAdminReceiver.ACTION_DEVICE_ADMIN_ENABLED),
                flags
            ).mapNotNull {
                if (it == null) return@mapNotNull null
                try {
                    return@mapNotNull DeviceAdminInfo(context, it)
                } catch (_: XmlPullParserException) {
                } catch (_: IOException) {
                } catch (_: SecurityException) {
                }
                return@mapNotNull null
            }.filter {
                if (!it.isVisible) return@filter false
                !it.activityInfo.applicationInfo.flags.has(ApplicationInfo.FLAG_SYSTEM)
            }.map {
                val component = it.component
                ActivateViewData(
                    admin = it,
                    enabled = devicePolicyManager.isAdminActive(component)
                            && (devicePolicyManager.isDeviceOwnerApp(component.packageName)
                                || devicePolicyManager.isProfileOwnerApp(component.packageName))
                )
            }.sortedBy {
                it.admin.packageName
            } } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The list could not be read: show an empty list instead of a spinner that never ends.
                emptyList<ActivateViewData>()
            }
            state = state.copy(data = data, loading = false)
        }
    }

    private var activateJob: Job? = null

    /**
     * How many OTHER users and profiles are on the device (secondary users, work profile, clone, Private Space).
     * Asked from the system through Shizuku, which sees every user; if that is not possible, the profiles that
     * this user can see are counted instead, which is less complete but never fails.
     */
    suspend fun countOtherUsers(): Int = withContext(Dispatchers.IO) {
        runCatching { userService.getActiveUserCount() - 1 }.getOrElse {
            runCatching {
                val um = context.getSystemService(Context.USER_SERVICE) as android.os.UserManager
                um.userProfiles.size - 1
            }.getOrDefault(0)
        }.coerceAtLeast(0)
    }

    fun cancel() {
        activateJob?.cancel()
        state = state.copy(status = ActivateViewState.Status.Waiting)
    }

    fun activateAsDeviceOwner(
        mode: SettingsRoute.Activate.Mode,
        comp: ComponentName
    ) {
        ownerType = OwnerType.Device
        expectActivationToast(comp, OwnerType.Device)
        state = state.copy(status = ActivateViewState.Status.Running)
        activateJob?.cancel()
        activateJob = viewModelScope.launch(Dispatchers.IO) {
            val exceptionOrNull = kotlin.runCatching {
                when (mode) {
                    SettingsRoute.Activate.Mode.Dhizuku -> activateByDhizuku(comp, OwnerType.Device)
                    SettingsRoute.Activate.Mode.Shizuku -> activateAsDeviceOwnerByShizuku(comp)
                }
            }.exceptionOrNull().let {
                if (it is InvocationTargetException) it.targetException
                else it
            }
            if (exceptionOrNull is CancellationException || !isActive) return@launch
            state = state.copy(status = ActivateViewState.Status.End(error = exceptionOrNull))
        }
    }

    fun activateAsProfileOwner(
        mode: SettingsRoute.Activate.Mode,
        comp: ComponentName
    ) {
        ownerType = OwnerType.Profile
        expectActivationToast(comp, OwnerType.Profile)
        state = state.copy(status = ActivateViewState.Status.Running)
        activateJob?.cancel()
        activateJob = viewModelScope.launch(Dispatchers.IO) {
            val exceptionOrNull = kotlin.runCatching {
                when (mode) {
                    SettingsRoute.Activate.Mode.Dhizuku -> activateByDhizuku(comp, OwnerType.Profile)
                    SettingsRoute.Activate.Mode.Shizuku -> activateAsProfileOwnerByShizuku(comp)
                }
            }.exceptionOrNull().let {
                if (it is InvocationTargetException) it.targetException
                else it
            }
            if (exceptionOrNull is CancellationException || !isActive) return@launch
            state = state.copy(status = ActivateViewState.Status.End(error = exceptionOrNull))
        }
    }

    /** Grants the picked app the plain device-admin right (the `dpm set-active-admin` equivalent). */
    fun activateAsAdministrator(
        mode: SettingsRoute.Activate.Mode,
        comp: ComponentName
    ) {
        ownerType = OwnerType.Administrator
        expectActivationToast(comp, OwnerType.Administrator)
        state = state.copy(status = ActivateViewState.Status.Running)
        activateJob?.cancel()
        activateJob = viewModelScope.launch(Dispatchers.IO) {
            val exceptionOrNull = kotlin.runCatching {
                when (mode) {
                    SettingsRoute.Activate.Mode.Dhizuku -> activateAsAdministratorByDhizuku(comp)
                    SettingsRoute.Activate.Mode.Shizuku -> activateAsAdministratorByShizuku(comp)
                }
            }.exceptionOrNull().let {
                if (it is InvocationTargetException) it.targetException
                else it
            }
            if (exceptionOrNull is CancellationException || !isActive) return@launch
            state = state.copy(status = ActivateViewState.Status.End(error = exceptionOrNull))
        }
    }

    @SuppressLint("NewApi")
    private suspend fun activateByDhizuku(comp: ComponentName, type: OwnerType) {
        // DevicePolicyManager.transferOwnership was added in Android 8.0 (API 26).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            throw UnsupportedOperationException(
                context.getString(R.string.error_transfer_ownership_requires_android_8)
            )
        }
        requireDhizukuPermissionGranted {
            requireBinderWrapperDevicePolicyManager(wrapper = {
                Dhizuku.binderWrapper(it)
            }) {
                it.transferOwnership(Dhizuku.getOwnerComponent(), comp, null)
            }
            verifyActivated(comp, type)
        }
    }

    @SuppressLint("PrivateApi")
    private suspend fun activateAsDeviceOwnerByShizuku(who: ComponentName) =
        requireShizukuPermissionGranted {
            // wait for the account cache be refreshed
            delay(1500.milliseconds)
            val userId = Os.getuid() / 100000
            val bypassed = bypassUserSetupComplete(userId)
            try {
                requireBinderWrapperDevicePolicyManager(wrapper = {
                    ShizukuBinderWrapper(it)
                }) {
                    it.setActiveAdmin(who, true, userId)
                    it.setDeviceOwner(who, null, userId)
                }
                // The private call's return value is unreliable across Android versions
                // (it may be void); the real system state is the only source of truth.
                verifyActivated(who, OwnerType.Device)
            } finally {
                if (bypassed) restoreUserSetupComplete(userId)
            }
        }

    @SuppressLint("NewApi")
    private suspend fun activateAsAdministratorByDhizuku(comp: ComponentName) =
        requireDhizukuPermissionGranted {
            requireBinderWrapperDevicePolicyManager(wrapper = {
                Dhizuku.binderWrapper(it)
            }) {
                it.setActiveAdmin(comp, true, Os.getuid() / 100000)
            }
            verifyActivated(comp, OwnerType.Administrator)
        }

    @SuppressLint("PrivateApi")
    private suspend fun activateAsAdministratorByShizuku(who: ComponentName) =
        requireShizukuPermissionGranted {
            // wait for the account cache be refreshed
            delay(1500.milliseconds)
            requireBinderWrapperDevicePolicyManager(wrapper = {
                ShizukuBinderWrapper(it)
            }) {
                it.setActiveAdmin(who, true, Os.getuid() / 100000)
            }
            verifyActivated(who, OwnerType.Administrator)
        }

    /**
     * Tells DhizukuDAReceiver which right the Activate page is about to grant to THIS app,
     * so its delayed toast only confirms a matching final state. Targets other than this
     * app never trigger our receiver, so nothing is registered for them.
     */
    private fun expectActivationToast(comp: ComponentName, type: OwnerType) {
        if (comp.packageName != context.packageName) return
        DhizukuDAReceiver.expectActivation(
            when (type) {
                OwnerType.Device -> DhizukuDAReceiver.KIND_DEVICE
                OwnerType.Profile -> DhizukuDAReceiver.KIND_PROFILE
                OwnerType.Administrator -> DhizukuDAReceiver.KIND_ADMIN
            }
        )
    }

    /** Reads the real system state and fails if the requested right was not actually granted. */
    private fun verifyActivated(comp: ComponentName, type: OwnerType) {
        val granted = when (type) {
            OwnerType.Device -> devicePolicyManager.isDeviceOwnerApp(comp.packageName)
            OwnerType.Profile -> devicePolicyManager.isProfileOwnerApp(comp.packageName)
            OwnerType.Administrator -> devicePolicyManager.isAdminActive(comp)
        }
        if (!granted) {
            val res = when (type) {
                OwnerType.Device -> R.string.error_set_device_owner
                OwnerType.Profile -> R.string.error_set_profile_owner
                OwnerType.Administrator -> R.string.error_set_administrator
            }
            throw IllegalStateException(context.getString(res))
        }
        DhizukuState.sync(context)
    }

    @SuppressLint("PrivateApi")
    private suspend fun activateAsProfileOwnerByShizuku(who: ComponentName) =
        requireShizukuPermissionGranted {
            // wait for the account cache be refreshed
            delay(1500.milliseconds)
            val userId = Os.getuid() / 100000
            val bypassed = bypassUserSetupComplete(userId)
            try {
                requireBinderWrapperDevicePolicyManager(wrapper = {
                    ShizukuBinderWrapper(it)
                }) {
                    it.setActiveAdmin(who, true, userId)
                    it.setProfileOwner(who, null, userId)
                }
                verifyActivated(who, OwnerType.Profile)
            } finally {
                if (bypassed) restoreUserSetupComplete(userId)
            }
        }

    /**
     * On Android 12+ the system refuses owner provisioning while user_setup_complete is 1.
     * Shizuku runs as shell, so the flag can be flipped for the duration of the call and
     * restored right after — the same trick upstream Dhizuku uses.
     */
    private fun bypassUserSetupComplete(userId: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val current = shizukuExec(
            "settings", "--user", "$userId", "get", "secure", "user_setup_complete"
        )
        if (current?.output?.trim() != "1") return false
        val put = shizukuExec(
            "settings", "--user", "$userId", "put", "secure", "user_setup_complete", "0"
        )
        if (put == null || put.code != 0) return false
        refreshUserSetupComplete(userId)
        return true
    }

    private fun restoreUserSetupComplete(userId: Int) {
        shizukuExec(
            "settings", "--user", "$userId", "put", "secure", "user_setup_complete", "1"
        )
        refreshUserSetupComplete(userId)
    }

    private fun refreshUserSetupComplete(userId: Int) {
        runCatching {
            requireBinderWrapperDevicePolicyManager(wrapper = {
                ShizukuBinderWrapper(it)
            }) {
                it.forceUpdateUserSetupComplete(userId)
            }
        }
    }

    @SuppressLint("PrivateApi")
    private fun DevicePolicyManager.forceUpdateUserSetupComplete(userId: Int) {
        // https://android.googlesource.com/platform/frameworks/base/+/android-12.0.0_r1/services/devicepolicy/java/com/android/server/devicepolicy/DevicePolicyManagerService.java#14727
        val clazz = this::class.java
        runCatching {
            clazz.getDeclaredMethod("forceUpdateUserSetupComplete", Int::class.javaPrimitiveType!!)
                .also { it.isAccessible = true }.invoke(this, userId)
        }.onFailure {
            clazz.getDeclaredMethod("forceUpdateUserSetupComplete")
                .also { it.isAccessible = true }.invoke(this)
        }
    }

    private fun DevicePolicyManager.setActiveAdmin(
        policyReceiver: ComponentName,
        refreshing: Boolean,
        userHandle: Int
    ) {
        val clazz = this::class.java
        try {
            clazz.getDeclaredMethod(
                "setActiveAdmin",
                ComponentName::class.java,
                Boolean::class.java,
                Int::class.java
            ).also { it.isAccessible = true }
                .invoke(this, policyReceiver, refreshing, userHandle)
        } catch (e: NoSuchMethodException) {
            // Older builds expose only the two-argument form.
            clazz.getDeclaredMethod(
                "setActiveAdmin",
                ComponentName::class.java,
                Boolean::class.java
            ).also { it.isAccessible = true }
                .invoke(this, policyReceiver, refreshing)
        }
    }

    /**
     * The private owner setters changed signature across Android versions and OEM builds,
     * so the SDK level is not a reliable predictor — probe the known shapes instead and use
     * the first one that exists. The result is verified against the real system state
     * afterwards, so a void/odd return value does not matter.
     */
    private fun DevicePolicyManager.invokeOwnerSetter(
        name: String,
        who: ComponentName,
        ownerName: String?,
        userId: Int
    ) {
        val clazz = this::class.java
        val candidates = listOf(
            arrayOf(ComponentName::class.java, String::class.java, Int::class.java) to
                arrayOf<Any?>(who, ownerName, userId),
            arrayOf(ComponentName::class.java, Int::class.java) to
                arrayOf<Any?>(who, userId),
            arrayOf(ComponentName::class.java, String::class.java) to
                arrayOf<Any?>(who, ownerName),
            arrayOf(ComponentName::class.java) to arrayOf<Any?>(who)
        )
        for ((sig, args) in candidates) {
            val method = runCatching {
                clazz.getDeclaredMethod(name, *sig)
            }.getOrNull() ?: continue
            method.isAccessible = true
            method.invoke(this, *args)
            return
        }
        throw NoSuchMethodException("$name (no known signature on this Android build)")
    }

    private fun DevicePolicyManager.setDeviceOwner(
        who: ComponentName,
        ownerName: String?,
        userId: Int
    ) = invokeOwnerSetter("setDeviceOwner", who, ownerName, userId)

    private fun DevicePolicyManager.setProfileOwner(
        who: ComponentName,
        ownerName: String?,
        userId: Int
    ) = invokeOwnerSetter("setProfileOwner", who, ownerName, userId)

    @SuppressLint("PrivateApi")
    private fun requireBinderWrapperDevicePolicyManager(
        wrapper: (IBinder) -> IBinder,
        action: (DevicePolicyManager) -> Unit
    ) {
        val manager =
            context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        var field: Field? = null
        var iInterface: IInterface? = null
        try {
            field = manager.javaClass.getDeclaredField("mService")
            field.isAccessible = true
            iInterface = field.get(manager) as IInterface
            val raw = iInterface.asBinder()
                ?: error("DevicePolicyManager service binder is null")
            val binder = wrapper.invoke(raw)
            field.set(manager, IDevicePolicyManager.Stub.asInterface(binder))
            action.invoke(manager)
        } finally {
            try {
                if (field != null && iInterface != null)
                    field.set(manager, iInterface)
            } catch (_: Throwable) {
            }
        }
    }
}
