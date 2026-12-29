package com.msmobile.gsearch.widget

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.msmobile.gsearch.intents.GEMINI_APP
import com.msmobile.gsearch.intents.GOOGLE_APP
import com.msmobile.gsearch.intents.LENS_APP

/**
 * Where the widget learns whether an app is suspended, as Digital Wellbeing does when a time
 * limit runs out. An interface so the rules in [AppSuspension] can be tested without a device.
 */
fun interface PackageSuspension {
    fun isSuspended(packageName: String): Boolean
}

/**
 * Suspension as the platform reports it. Only packages declared in `<queries>` are visible;
 * any other, or one that is not installed, counts as not suspended.
 *
 * The platform does not say who suspended the app or why, so an app timer, focus mode and a
 * device policy all look the same here.
 */
class SystemPackageSuspension(private val packageManager: PackageManager) : PackageSuspension {

    override fun isSuspended(packageName: String): Boolean = try {
        val flags = packageManager.getApplicationInfo(packageName, 0).flags
        flags and ApplicationInfo.FLAG_SUSPENDED != 0
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

/** Works out which buttons lead to a suspended app, and so are drawn greyed out. */
object AppSuspension {

    /**
     * Apps that hand their work to [GOOGLE_APP], so their buttons are just as blocked when only
     * the Google app is suspended.
     */
    private val GOOGLE_APP_SHELLS = setOf(LENS_APP, GEMINI_APP)

    /** The actions that cannot be used right now. */
    fun suspendedActions(context: Context): Set<WidgetAction> = suspendedAmong(
        targets = WidgetAction.entries.associateWith { targetPackage(it.intent(context)) },
        suspension = SystemPackageSuspension(context.packageManager),
    )

    /** @param targets the package each action opens, or null when it is not tied to one. */
    fun suspendedAmong(
        targets: Map<WidgetAction, String?>,
        suspension: PackageSuspension,
    ): Set<WidgetAction> = targets
        .filterValues { target -> requiredPackages(target).any(suspension::isSuspended) }
        .keys

    private fun requiredPackages(target: String?): Set<String> =
        if (target in GOOGLE_APP_SHELLS) setOfNotNull(target, GOOGLE_APP) else setOfNotNull(target)

    private fun targetPackage(intent: Intent): String? =
        intent.component?.packageName ?: intent.`package`
}
