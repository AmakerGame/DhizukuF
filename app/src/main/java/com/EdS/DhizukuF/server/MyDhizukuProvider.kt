package com.EdS.DhizukuF.server

import com.EdS.DhizukuF.logging.LogManager

import com.EdS.DhizukuF.logging.LogEvent

import com.EdS.DhizukuF.logging.LogCategory

import android.content.pm.PackageManager
import android.os.Binder
import android.os.Bundle
import android.os.Process
import android.os.RemoteException

import com.rosan.dhizuku.aidl.IDhizukuClient
import com.rosan.dhizuku.shared.DhizukuVariables
import com.rosan.dhizuku.server_api.DhizukuProvider
import com.rosan.dhizuku.server_api.DhizukuService

import org.koin.core.component.KoinComponent

class MyDhizukuProvider : DhizukuProvider(), KoinComponent {
    private companion object {
        const val HUB_PACKAGE = "com.rosan.dhizuku"
        const val EXTRA_REAL_UID = "dhizukuf_real_uid"
        const val EXTRA_REAL_PID = "dhizukuf_real_pid"
    }

    // Services of clients that came through the compatibility hub, one per real client (uid:pid).
    private val hubServices = HashMap<String, DhizukuService>()

    // The real uid of the client while onCreateService runs for a call that came through the hub.
    private val hubClientUid = ThreadLocal<Int>()

    /**
     * The library keeps one service per calling uid:pid. A call through the hub always has the hub as caller, so
     * every client would get the service (and the client Binder) of the first one: the wrong callbacks, the wrong
     * version, and the first client's death would stop the remote processes of all the others. For a trusted hub
     * the real uid and pid it sends are used as the key instead; everything else is left to the library.
     */
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val real = hubClient(extras) ?: return super.call(method, arg, extras)
        if (method != DhizukuVariables.PROVIDER_METHOD_CLIENT) return null
        val binder = extras?.getBinder(DhizukuVariables.EXTRA_CLIENT) ?: return null
        val key = "${real.first}:${real.second}"
        val service: DhizukuService
        synchronized(hubServices) {
            val known = hubServices[key]
            if (known != null) {
                service = known
            } else {
                hubClientUid.set(real.first)
                val created = try {
                    onCreateService(IDhizukuClient.Stub.asInterface(binder))
                } finally {
                    hubClientUid.remove()
                }
                hubServices[key] = created
                try {
                    binder.linkToDeath({
                        synchronized(hubServices) {
                            if (hubServices[key] === created) hubServices.remove(key)
                        }
                    }, 0)
                } catch (_: RemoteException) {
                    hubServices.remove(key)
                    return null
                }
                service = created
            }
        }
        return Bundle().apply { putBinder(DhizukuVariables.PARAM_DHIZUKU_BINDER, service) }
    }

    /** (uid, pid) of the real client, only when the caller is the hub signed with our key; null otherwise. */
    private fun hubClient(extras: Bundle?): Pair<Int, Int>? {
        if (extras == null || !extras.containsKey(EXTRA_REAL_UID) || !extras.containsKey(EXTRA_REAL_PID)) return null
        val ctx = context ?: return null
        val pm = ctx.packageManager
        val caller = Binder.getCallingUid()
        if (caller == Process.myUid()) return null
        if (pm.getPackagesForUid(caller)?.contains(HUB_PACKAGE) != true) return null
        if (pm.checkSignatures(caller, Process.myUid()) != PackageManager.SIGNATURE_MATCH) return null
        val uid = extras.getInt(EXTRA_REAL_UID, -1)
        val pid = extras.getInt(EXTRA_REAL_PID, -1)
        if (uid < 0 || pid <= 0 || pm.getPackagesForUid(uid).isNullOrEmpty()) return null
        return uid to pid
    }

    override fun onCreateService(client: IDhizukuClient): DhizukuService {
        // Settings > Logs: an app got the binder of the service ("connected"); its death is "disconnected".
        if (LogManager.isActive(LogCategory.AppRequest)) {
            val uid = hubClientUid.get() ?: Binder.getCallingUid()
            LogManager.log(LogEvent.AppConnected, uid = uid)
            try {
                client.asBinder().linkToDeath({ LogManager.log(LogEvent.AppDisconnected, uid = uid) }, 0)
            } catch (_: Throwable) {
                // the client is gone already
                LogManager.log(LogEvent.AppDisconnected, uid = uid)
            }
        }
        val ctx = context ?: error("ContentProvider context is null")
        return MyDhizukuService(ctx, DhizukuState.admin, client)
    }
}