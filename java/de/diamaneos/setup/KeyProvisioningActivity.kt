// SPDX-License-Identifier: Apache-2.0
package de.diamaneos.setup

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.ext.settings.RemoteKeyProvisioningSettings
import android.view.View
import app.grapheneos.setupwizard.R
import app.grapheneos.setupwizard.action.SetupWizard
import app.grapheneos.setupwizard.view.activity.SetupWizardActivity
import com.google.android.setupdesign.GlifLayout

/**
 * Asks about attestation key provisioning where it is off by default. Only Settings may change the
 * setting, so it carries out both answers. Before it turns this on, it shows its dialog if the phone
 * has to store its names for it.
 */
class KeyProvisioningActivity : SetupWizardActivity(
    R.layout.activity_migration,
    R.drawable.baseline_verified_glif,
    R.string.key_provisioning_title,
    R.string.key_provisioning_description
) {
    /** Settings is asked. A second tap would open its dialog twice. */
    private var waiting = false

    override fun bindViews() {
        primaryButton.setText(this, com.android.internal.R.string.data_saver_enable_button)
    }

    override fun onResume() {
        super.onResume()
        if (!isOn()) return
        // The user came back to this page, or left it while Settings was turning it on.
        requireViewById<GlifLayout>(R.id.glif_layout)
            .setDescriptionText(R.string.key_provisioning_is_on)
        primaryButton.setText(this, R.string.next)
        secondaryButton.visibility = View.GONE
    }

    override fun setupActions() {
        primaryButton.setOnClickListener {
            if (isOn()) SetupWizard.next(this) else ask(ACTION_TURN_ON)
        }
        // Off is the default. Stored as a choice, so that no notification asks again.
        secondaryButton.setOnClickListener { ask(ACTION_KEEP_OFF) }
    }

    private fun ask(action: String) {
        if (waiting) return
        try {
            SetupWizard.startActivityForResult(this, Intent(action).setPackage(SETTINGS))
            waiting = true
        } catch (e: ActivityNotFoundException) {
            SetupWizard.next(this)
        }
    }

    private fun isOn() = RemoteKeyProvisioningSettings.SERVER_SETTING.get(this) !=
        RemoteKeyProvisioningSettings.OFF

    override fun onActivityResult(resultCode: Int, data: Intent?) {
        super.onActivityResult(resultCode, data)
        waiting = false
        if (resultCode == Activity.RESULT_OK) SetupWizard.next(this)
    }

    companion object {
        private const val SETTINGS = "com.android.settings"
        private const val ACTION_TURN_ON = "de.diamaneos.settings.TURN_ON_KEY_PROVISIONING"
        private const val ACTION_KEEP_OFF = "de.diamaneos.settings.KEEP_KEY_PROVISIONING_OFF"

        /** Elsewhere it is on by default, and there is nothing to ask. */
        fun isOffered(context: Context) = RemoteKeyProvisioningSettings.needsNames(context)
    }
}
