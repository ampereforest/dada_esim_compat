package com.dada.coloros.esim.bridge;

import android.os.Bundle;
import android.os.DeadObjectException;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;

import java.util.List;

import im.angry.openeuicc.bridge.IDadaEsimBridge;

/**
 * Reads the eSIM profile list, re-reading when the bridge answers with nothing.
 *
 * <p>The bridge cannot tell "no profiles" from "eUICC channel briefly unavailable": right after a
 * profile switch the card can refuse ISD-R access for about a second, and the bridge then returns an
 * empty list, which Manage eSIM would show as "No eSIM profiles installed". A bounded re-read (three
 * reads, at most three extra seconds, only when the answer is empty or the call fails) rides out that
 * window. Call it on a background thread only: it sleeps between reads.
 */
public final class ListProfilesRetry {
    private static final String TAG = "DadaListRetry";

    /** Waits before the second and third read. */
    static final long[] BACKOFF_MS = {1000L, 2000L};

    interface Sleeper {
        void sleep(long ms);
    }

    private ListProfilesRetry() {
    }

    public static List<Bundle> read(IDadaEsimBridge bridge) throws RemoteException {
        return read(bridge, SystemClock::sleep);
    }

    static List<Bundle> read(IDadaEsimBridge bridge, Sleeper sleeper) throws RemoteException {
        for (int attempt = 0; ; attempt++) {
            boolean lastRead = attempt >= BACKOFF_MS.length;
            List<Bundle> profiles;
            try {
                profiles = bridge.listProfiles();
            } catch (RemoteException | RuntimeException e) {
                // A dead bridge process will not answer a re-read; the caller reconnects instead.
                if (e instanceof DeadObjectException || lastRead) throw e;
                Log.w(TAG, "listProfiles failed (" + e.getClass().getSimpleName() + "), re-read " + (attempt + 1));
                sleeper.sleep(BACKOFF_MS[attempt]);
                continue;
            }
            if ((profiles != null && !profiles.isEmpty()) || lastRead) return profiles;
            Log.w(TAG, "listProfiles empty, re-read " + (attempt + 1) + " in " + BACKOFF_MS[attempt] + " ms");
            sleeper.sleep(BACKOFF_MS[attempt]);
        }
    }
}
