package org.sourceowned.n3.runtime.v2;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import com.android.server.SystemService;

/** Genuine system_server lifecycle owner; 100% event-driven, zero polling timers. */
public final class N3SystemService extends SystemService {
    private Handler worker;
    private RoutingOwnerBinder owner;
    private boolean started;
    private boolean receiversRegistered;

    public N3SystemService(Context context) { super(context); }

    @Override public void onStart() {
        // Deliberately no publishBinderService, root bootstrap or routing operation.
    }

    private void sendOffer() {
        try {
            if (android.os.Process.myUid() != 1000) throw new SecurityException("system UID required");
            String context = (String) Class.forName("android.os.SELinux")
                    .getMethod("getContext").invoke(null);
            if (!"u:r:system_server:s0".equals(context)) throw new SecurityException("system_server required");
            if (owner == null) {
                owner = RomOwnerFactory.create(getContext());
                owner.setOnProviderDied(() -> worker.post(this::sendOffer));
            }
            if (!owner.providerConnected()) {
                Intent offer = new Intent().setComponent(new ComponentName(CallerPolicy.PACKAGE,
                        CallerPolicy.PACKAGE + ".service.N3EndpointReceiver"));
                offer.addFlags(0x01000000 | 0x10000000);
                Bundle binders = new Bundle();
                binders.putBinder("n3_offer", owner);
                offer.putExtras(binders);
                android.os.UserHandle sysUser = (android.os.UserHandle) android.os.UserHandle.class
                        .getField("SYSTEM").get(null);
                getContext().sendBroadcastAsUser(offer, sysUser);
                AndroidCallerPackages.slogI("Event-driven n3_offer sent (asUser SYSTEM)");
            } else {
                AndroidCallerPackages.slogI("sendOffer skipped: provider already connected");
            }
        } catch (Exception unavailable) {
            AndroidCallerPackages.slogE("Owner unavailable; no route replay", unavailable);
        }
    }

    private void registerLifecycleReceivers() {
        if (receiversRegistered) return;
        receiversRegistered = true;
        BroadcastReceiver trigger = new BroadcastReceiver() {
            @Override public void onReceive(Context ctx, Intent intent) {
                if (intent == null) return;
                String action = intent.getAction();
                if (Intent.ACTION_USER_UNLOCKED.equals(action)) {
                    worker.post(N3SystemService.this::sendOffer);
                } else if (Intent.ACTION_PACKAGE_ADDED.equals(action)
                        || Intent.ACTION_PACKAGE_REPLACED.equals(action)) {
                    if (intent.getData() != null
                            && CallerPolicy.PACKAGE.equals(intent.getData().getSchemeSpecificPart())) {
                        worker.post(N3SystemService.this::sendOffer);
                    }
                }
            }
        };
        IntentFilter userFilter = new IntentFilter(Intent.ACTION_USER_UNLOCKED);
        getContext().registerReceiver(trigger, userFilter, null, worker);
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pkgFilter.addDataScheme("package");
        getContext().registerReceiver(trigger, pkgFilter, null, worker);
    }

    @Override public void onBootPhase(int phase) {
        if (phase < PHASE_BOOT_COMPLETED) return;
        if (!started) {
            started = true;
            HandlerThread thread = new HandlerThread("N3OwnerLifecycle");
            thread.start();
            worker = new Handler(thread.getLooper());
            worker.post(() -> {
                registerLifecycleReceivers();
                sendOffer();
            });
        }
    }
}
