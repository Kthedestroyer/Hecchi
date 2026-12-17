package eu.kanade.tachiyomi.ui.security

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.addCallback
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import eu.kanade.presentation.tv.PinScreen
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.base.delegate.SecureActivityDelegate
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil.startAuthentication
import eu.kanade.tachiyomi.util.view.setComposeContent
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Asks for the in-app PIN when one is set, otherwise a blank activity with a BiometricPrompt.
 */
class UnlockActivity : BaseActivity() {

    private val pinLock by lazy { PinLock(Injekt.get()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val action = intent.getStringExtra(EXTRA_PIN_ACTION)
        if (action != null || pinLock.isSet) {
            showPinScreen(action)
            return
        }

        startAuthentication(
            stringResource(MR.strings.unlock_app_title, stringResource(MR.strings.app_name)),
            confirmationRequired = false,
            callback = object : AuthenticatorUtil.AuthenticationCallback() {
                override fun onAuthenticationError(
                    activity: FragmentActivity?,
                    errorCode: Int,
                    errString: CharSequence,
                ) {
                    super.onAuthenticationError(activity, errorCode, errString)
                    logcat(LogPriority.ERROR) { errString.toString() }
                    finishAffinity()
                }

                override fun onAuthenticationSucceeded(
                    activity: FragmentActivity?,
                    result: BiometricPrompt.AuthenticationResult,
                ) {
                    super.onAuthenticationSucceeded(activity, result)
                    SecureActivityDelegate.unlock()
                    finish()
                }
            },
        )
    }

    private fun showPinScreen(action: String?) {
        onBackPressedDispatcher.addCallback(this) {
            if (action == null) finishAffinity() else finish()
        }
        setComposeContent {
            PinScreen(
                creating = action == ACTION_CREATE_PIN,
                onSubmit = { pin ->
                    when (action) {
                        ACTION_CREATE_PIN -> {
                            pinLock.set(pin)
                            true
                        }
                        ACTION_REMOVE_PIN -> pinLock.verify(pin).also { if (it) pinLock.clear() }
                        else -> pinLock.verify(pin)
                    }
                },
                onAccepted = {
                    SecureActivityDelegate.unlock()
                    finish()
                },
            )
        }
    }

    companion object {
        private const val EXTRA_PIN_ACTION = "pin_action"
        private const val ACTION_CREATE_PIN = "create"
        private const val ACTION_REMOVE_PIN = "remove"

        fun createPinIntent(context: Context) = pinIntent(context, ACTION_CREATE_PIN)

        fun removePinIntent(context: Context) = pinIntent(context, ACTION_REMOVE_PIN)

        private fun pinIntent(context: Context, action: String): Intent {
            return Intent(context, UnlockActivity::class.java).putExtra(EXTRA_PIN_ACTION, action)
        }
    }
}
