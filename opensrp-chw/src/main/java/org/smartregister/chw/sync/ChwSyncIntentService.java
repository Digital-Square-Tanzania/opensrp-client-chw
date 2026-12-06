package org.smartregister.chw.sync;

import android.content.Intent;

import org.smartregister.domain.FetchStatus;
import org.smartregister.receiver.SyncStatusBroadcastReceiver;
import org.smartregister.sync.helper.ECSyncHelper;
import org.smartregister.sync.intent.SyncIntentService;

public class ChwSyncIntentService extends SyncIntentService {

    @Override
    public int getEventPullLimit() {
        return 500;
    }

    @Override
    protected void complete(FetchStatus status) {
        // The drawer reads this timestamp as soon as it receives completion.
        if (status == FetchStatus.nothingFetched || status == FetchStatus.fetched) {
            ECSyncHelper.getInstance(this).updateLastCheckTimeStamp(System.currentTimeMillis());
        }
        sendBroadcast(new Intent(SyncStatusBroadcastReceiver.ACTION_SYNC_STATUS)
                .putExtra(SyncStatusBroadcastReceiver.EXTRA_FETCH_STATUS, status)
                .putExtra(SyncStatusBroadcastReceiver.EXTRA_COMPLETE_STATUS, true));
    }

    @Override
    public void sendBroadcast(Intent intent) {
        // Core also sends start and progress here. Android 14+ requires a package for our private receiver.
        if (SyncStatusBroadcastReceiver.ACTION_SYNC_STATUS.equals(intent.getAction())) {
            intent.setPackage(getPackageName());
        }
        super.sendBroadcast(intent);
    }
}
