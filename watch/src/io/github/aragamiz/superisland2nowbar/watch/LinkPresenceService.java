package io.github.aragamiz.superisland2nowbar.watch;

import android.companion.AssociationInfo;
import android.companion.CompanionDeviceService;
import android.util.Log;

/**
 * Bound by Wear OS Companion Device Manager whenever the paired phone is connected over Bluetooth.
 * Keeps the process alive in Doze with ZERO ongoing foreground-service notification.
 */
public class LinkPresenceService extends CompanionDeviceService {
    private static final String TAG = "SI2NB_Watch";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "CDM LinkPresenceService created (silent keepalive)");
        RfcommClientService.startLink(this);
    }

    @Override
    public void onDeviceAppeared(AssociationInfo associationInfo) {
        Log.i(TAG, "CDM phone appeared: " + associationInfo.getId());
        RfcommClientService.startLink(this);
    }

    @Override
    public void onDeviceDisappeared(AssociationInfo associationInfo) {
        // Intentionally do NOT tear down RFCOMM immediately (avoids Galaxy Watch8 10s CDM flapping).
        Log.i(TAG, "CDM phone disappeared (debounced/ignored): " + associationInfo.getId());
    }
}
