package im.angry.openeuicc.ui;

import android.content.Context;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.telephony.UiccPortInfo;
import android.util.Log;

import java.util.Collection;

/** Additional UI preflight veto only. Not an owner lease, quiescence proof or race fence. */
public final class RouteChoiceSafety {
    private static final String TAG = "DadaRouteSafety";
    /** android.telephony.UiccSlotInfo#CARD_STATE_INFO_ABSENT (SystemApi, read reflectively). */
    static final int CARD_STATE_INFO_ABSENT = 1;
    static final int CARD_STATE_UNAVAILABLE = -1;

    public interface Probe {
        boolean callIdle() throws Exception;
        boolean slotSafe(int slot) throws Exception;
        boolean noNativeVsim() throws Exception;
        boolean airplaneOff() throws Exception;
        /** Raw GET values for the single veto log line; never used for the decision. */
        default String describe() { return ""; }
    }

    private RouteChoiceSafety() {}

    public static boolean allowed(Probe probe) {
        if (probe == null) {
            Log.w(TAG, "veto: probe unavailable");
            return false;
        }
        String failed;
        try {
            if (!probe.callIdle()) failed = "call";
            else if (!probe.slotSafe(0)) failed = "slot0";
            else if (!probe.slotSafe(1)) failed = "slot1";
            else if (!probe.noNativeVsim()) failed = "vsim";
            else if (!probe.airplaneOff()) failed = "airplane";
            else return true;
        } catch (Exception | LinkageError unavailable) {
            failed = "GET " + unavailable.getClass().getSimpleName() + ": " + unavailable.getMessage();
        }
        Log.w(TAG, "veto " + failed + " " + describeSafely(probe));
        return false;
    }

    /**
     * The owner's rule (n3-runtime-v2 RealReadback#safeToRoute): only a SIM waiting for PIN/PUK/network
     * unlock, or a genuinely unknown slot, vetoes. TeleService reports a placeholder UNKNOWN for a logical
     * slot routed to an empty port (SIM 2 on an empty pSIM2 tray); when the slot GET says that active port's
     * card is ABSENT there is nothing to disturb, so it counts as ABSENT. NOT_READY (UICC apps disabled or an
     * eSIM with no enabled profile) is a steady state, not a hazard.
     */
    static boolean simStateSafe(int simState, int activePortCardState) {
        switch (simState) {
            case TelephonyManager.SIM_STATE_PIN_REQUIRED:
            case TelephonyManager.SIM_STATE_PUK_REQUIRED:
            case TelephonyManager.SIM_STATE_NETWORK_LOCKED:
                return false;
            case TelephonyManager.SIM_STATE_UNKNOWN:
                return activePortCardState == CARD_STATE_INFO_ABSENT;
            default:
                return true;
        }
    }

    /** Card state of the UICC slot whose active port serves {@code logicalSlot}, or -1 when not readable. */
    @SuppressWarnings("unchecked")
    static int activePortCardState(TelephonyManager tm, int logicalSlot) {
        try {
            Object[] slots = (Object[]) TelephonyManager.class.getMethod("getUiccSlotsInfo").invoke(tm);
            if (slots == null) return CARD_STATE_UNAVAILABLE;
            Class<?> type = Class.forName("android.telephony.UiccSlotInfo");
            for (Object slot : slots) {
                if (slot == null) continue;
                for (UiccPortInfo port : (Collection<UiccPortInfo>) type.getMethod("getPorts").invoke(slot)) {
                    if (port.isActive() && port.getLogicalSlotIndex() == logicalSlot) {
                        return (Integer) type.getMethod("getCardStateInfo").invoke(slot);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            Log.w(TAG, "slot GET unavailable; UNKNOWN stays a veto", unavailable);
        }
        return CARD_STATE_UNAVAILABLE;
    }

    private static String describeSafely(Probe probe) {
        try {
            return probe.describe();
        } catch (Exception | LinkageError unavailable) {
            return "describe unavailable: " + unavailable.getClass().getSimpleName();
        }
    }

    /** The one production probe, shared by DadaEsimBridgeService and DadaRouteChoiceActivity. */
    public static final class SystemProbe implements Probe {
        private final Context context;
        private final TelephonyManager tm;

        public SystemProbe(Context context) {
            this.context = context;
            this.tm = context.getSystemService(TelephonyManager.class);
        }

        @SuppressWarnings("deprecation")
        @Override
        public boolean callIdle() {
            return tm != null && tm.getCallState() == TelephonyManager.CALL_STATE_IDLE;
        }

        @Override
        public boolean slotSafe(int slot) {
            if (tm == null) return false;
            int state = tm.getSimState(slot);
            int card = state == TelephonyManager.SIM_STATE_UNKNOWN ? activePortCardState(tm, slot) : CARD_STATE_UNAVAILABLE;
            return simStateSafe(state, card);
        }

        @Override
        public boolean noNativeVsim() throws Exception {
            try {
                Class<?> type = Class.forName("android.telephony.OplusTelephonyManager");
                Object singleton = type.getMethod("getInstance", Context.class).invoke(null, context);
                return singleton != null && (Integer) type.getMethod("getVsimId").invoke(singleton) != 1;
            } catch (ClassNotFoundException absentOnMagicOs) {
                return "HNPTP".equals(android.os.Build.DEVICE)
                        && android.os.Build.FINGERPRINT.startsWith("HONOR//HNPTP:17/");
            }
        }

        @Override
        public boolean airplaneOff() {
            return Settings.Global.getInt(context.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, -1) == 0;
        }

        @SuppressWarnings("deprecation")
        @Override
        public String describe() {
            if (tm == null) return "telephony=null";
            StringBuilder out = new StringBuilder("call=").append(tm.getCallState());
            for (int slot = 0; slot < 2; slot++) {
                out.append(" sim").append(slot).append('=').append(tm.getSimState(slot))
                        .append(" card").append(slot).append('=').append(activePortCardState(tm, slot));
            }
            return out.append(" airplane=").append(Settings.Global.getInt(context.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, -1)).toString();
        }
    }
}
