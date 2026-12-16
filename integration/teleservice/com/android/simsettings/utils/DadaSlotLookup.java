package com.android.simsettings.utils;

import android.telephony.SubscriptionInfo;
import android.telephony.UiccCardInfo;
import android.telephony.UiccPortInfo;

import java.util.List;

/**
 * Which subscription ColorOS SIM settings shows on a logical SIM slot (Mobile network cards, QS Mobile data).
 *
 * <p>Stock TeleService only trusts logical slots when the device declares
 * {@code android.hardware.telephony.euicc.mep} and the live map equals its own MEP layout; otherwise it picks the
 * UiccCardInfo whose physical slot index equals the logical one. On dada the eUICC (physical slot 1) can serve both
 * logical slots, so that physical lookup shows "No eSIM" on SIM 1 and SIM 1's profile on SIM 2.
 *
 * <p>Rule: the active subscription on the logical slot wins; otherwise the subscription whose ICCID sits on the
 * active port mapped to that logical slot (a physical SIM with UICC applications disabled is inactive but still on
 * its port, so it keeps its "Disabled" card).
 */
public final class DadaSlotLookup {
    private DadaSlotLookup() {
    }

    public static SubscriptionInfo find(int logicalSlot, List<SubscriptionInfo> subs, List<UiccCardInfo> cards) {
        if (subs == null) {
            return null;
        }
        for (SubscriptionInfo sub : subs) {
            if (sub != null && sub.getSimSlotIndex() == logicalSlot) {
                return sub;
            }
        }
        if (cards == null) {
            return null;
        }
        for (UiccCardInfo card : cards) {
            if (card == null) {
                continue;
            }
            for (UiccPortInfo port : card.getPorts()) {
                if (port == null || port.getLogicalSlotIndex() != logicalSlot) {
                    continue;
                }
                String portIccid = normalizedIccid(port.getIccId());
                if (portIccid.isEmpty()) {
                    continue;
                }
                for (SubscriptionInfo sub : subs) {
                    if (sub != null && portIccid.equals(normalizedIccid(sub.getIccId()))) {
                        return sub;
                    }
                }
            }
        }
        return null;
    }

    /** Same normalisation as the stock matcher: ICCIDs compare without trailing F padding. */
    private static String normalizedIccid(String iccid) {
        return iccid == null ? "" : iccid.replaceAll("(?i)f*$", "");
    }
}
