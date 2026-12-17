package androidx.wear.ongoing;

import android.app.Notification;
import android.app.PendingIntent;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.SystemClock;

import androidx.versionedparcelable.ParcelUtils;

public final class OngoingBridgeHelper {
    private static final String EXTRA_ONGOING_ACTIVITY = "android.wearable.ongoingactivities.EXTENSIONS";

    private OngoingBridgeHelper() {}

    /**
     * Attaches an AndroidX Wear OngoingActivity payload to a standard Notification.Builder.
     *
     * @param timerMode 0 = plain text, 1 = stopwatch (count up), -1 = countdown timer
     * @param timerDeltaMs (timerWallMs - phoneNowMs), immune to phone/watch wall-clock skew
     */
    public static void attach(
            Notification.Builder builder,
            Icon staticIcon,
            PendingIntent touchIntent,
            int ongoingId,
            String category,
            String title,
            String shortText,
            int timerMode,
            long timerDeltaMs
    ) {
        Status.Builder sb = new Status.Builder();
        if (timerMode == 1) {
            long elapsed = SystemClock.elapsedRealtime() + timerDeltaMs;
            if (shortText != null && !shortText.isEmpty()) {
                sb.addTemplate("#label# #time#")
                  .addPart("label", new Status.TextPart(shortText))
                  .addPart("time", new Status.StopwatchPart(elapsed));
            } else {
                sb.addTemplate("#time#")
                  .addPart("time", new Status.StopwatchPart(elapsed));
            }
        } else if (timerMode == -1) {
            long elapsed = SystemClock.elapsedRealtime() + timerDeltaMs;
            if (shortText != null && !shortText.isEmpty()) {
                sb.addTemplate("#label# #time#")
                  .addPart("label", new Status.TextPart(shortText))
                  .addPart("time", new Status.TimerPart(elapsed));
            } else {
                sb.addTemplate("#time#")
                  .addPart("time", new Status.TimerPart(elapsed));
            }
        } else {
            String display = (shortText != null && !shortText.isEmpty()) ? shortText : (title != null ? title : "Live");
            sb.addTemplate("#text#")
              .addPart("text", new Status.TextPart(display));
        }

        Status status = sb.build();
        OngoingActivityData data = new OngoingActivityData(
                null,
                staticIcon,
                status.toVersionedParcelable(),
                touchIntent,
                null,
                ongoingId,
                category,
                SystemClock.elapsedRealtime(),
                title
        );

        Bundle extras = new Bundle();
        ParcelUtils.putVersionedParcelable(extras, EXTRA_ONGOING_ACTIVITY, data);
        builder.addExtras(extras);
    }
}
