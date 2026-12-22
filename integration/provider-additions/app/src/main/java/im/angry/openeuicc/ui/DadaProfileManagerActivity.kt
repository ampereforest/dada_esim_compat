package im.angry.openeuicc.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import im.angry.openeuicc.R
import im.angry.openeuicc.bridge.IDadaEsimBridge
import im.angry.openeuicc.service.DadaEsimBridgeService
import im.angry.openeuicc.util.bindServiceSuspended
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** OpenEUICC entry for exercising the same privileged backend as native SIM management. */
class DadaProfileManagerActivity : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Manage eSIM profiles"
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (16 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
        setContentView(ScrollView(this).apply { addView(content) })
        refresh()
    }

    private suspend fun <T> withBridge(operation: (IDadaEsimBridge) -> T): T =
        withContext(Dispatchers.IO) {
            val (binder, unbind) = bindServiceSuspended(
                Intent(this@DadaProfileManagerActivity, DadaEsimBridgeService::class.java),
                Context.BIND_AUTO_CREATE,
            )
            try {
                operation(checkNotNull(IDadaEsimBridge.Stub.asInterface(binder)))
            } finally {
                unbind()
            }
        }

    private fun addLabel(value: String, viewId: Int = android.view.View.NO_ID) {
        content.addView(TextView(this).apply { id = viewId; text = value })
    }

    private fun addButton(value: String, viewId: Int = android.view.View.NO_ID, operation: () -> Unit) {
        content.addView(Button(this).apply {
            id = viewId
            text = value
            filterTouchesWhenObscured = true
            setOnClickListener { if (!busy) operation() }
        })
    }

    private suspend fun displayState() {
        val (state, profiles) = withBridge { bridge ->
            val state = bridge.routeState
            val profiles = if (state.getBoolean("is_esim")) bridge.listProfiles() else emptyList()
            state to profiles
        }
        content.removeAllViews()
        if (!state.getBoolean("ok") || !state.getBoolean("owner_available") || state.getBoolean("durable_pending")) {
            addLabel("Route unavailable or pending. Read status before another operation.")
            addButton("Refresh", R.id.dada_refresh, ::refresh)
            return
        }
        val master = state.getBoolean("is_esim")
        val mode = state.getString("mode", "")
        addLabel(when (mode) {
            "DUAL_ESIM" -> "SIM 1 and SIM 2: eSIM"
            "ESIM" -> "SIM 2: eSIM"
            "PSIM2" -> "SIM 2: Physical SIM"
            else -> "SIM route unavailable"
        }, R.id.dada_route_state)
        addButton(if (master) "Disable eSIM" else "Enable eSIM", R.id.dada_master) {
            if (master) mutate { it.switchSlot2Route(false) }
            else AlertDialog.Builder(this)
                .setTitle("Enable eSIM?")
                .setMessage("Turning on eSIM will disable Physical SIM 2.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Enable") { _, _ -> mutate { it.switchSlot2Route(true) } }
                .show()
        }
        for (profile in profiles) {
            val identifier = profile.getString("iccid") ?: continue
            val name = profile.getString("display_name").orEmpty().ifBlank { profile.getString("name").orEmpty() }
            val enabled = profile.getBoolean("enabled")
            val logicalSlot = profile.getInt("active_slot", -1)
            addLabel(name, R.id.dada_profile_name)
            addLabel(if (enabled) "Enabled — SIM ${logicalSlot + 1}" else "Disabled", R.id.dada_profile_state)
            content.addView(TextView(this).apply {
                id = R.id.dada_profile_iccid
                text = identifier
                transformationMethod = PasswordTransformationMethod.getInstance()
                isSaveEnabled = false
                filterTouchesWhenObscured = true
                setOnClickListener {
                    transformationMethod = if (transformationMethod == null) PasswordTransformationMethod.getInstance() else null
                }
            })
            addButton(if (enabled) "Disable $name" else "Enable $name", R.id.dada_profile_action) {
                mutate(identifier, !enabled) { it.setProfileEnabled(identifier, !enabled) }
            }
        }
        addButton("Refresh", R.id.dada_refresh, ::refresh)
    }

    private fun refresh() = mutate { Bundle().apply { putBoolean("ok", true) } }

    private fun mutate(profile: String? = null, enabled: Boolean = false,
                       operation: (IDadaEsimBridge) -> Bundle) {
        if (busy) return
        busy = true
        content.removeAllViews()
        addLabel("Reading or updating SIM state…")
        lifecycleScope.launch {
            try {
                val result = withBridge(operation)
                displayState()
                if (result.getString("status") == "SLOT_PICKER_REQUIRED" && profile != null && enabled) {
                    AlertDialog.Builder(this@DadaProfileManagerActivity)
                        .setTitle("Choose SIM slot")
                        .setItems(arrayOf("SIM 1", "SIM 2")) { _, slot ->
                            mutate(profile, true) { it.setProfileEnabledOnSlot(profile, true, slot) }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                } else if (!result.getBoolean("ok")) {
                    addLabel("Operation could not be verified. Refresh the route before retrying.")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                content.removeAllViews()
                addLabel("SIM state unavailable.")
                addButton("Refresh", R.id.dada_refresh, ::refresh)
            } finally {
                busy = false
            }
        }
    }
}
