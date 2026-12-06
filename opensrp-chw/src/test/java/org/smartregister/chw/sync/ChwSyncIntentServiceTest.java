package org.smartregister.chw.sync;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.preference.PreferenceManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.domain.FetchStatus;
import org.smartregister.receiver.SyncStatusBroadcastReceiver;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.sync.helper.ECSyncHelper;
import org.smartregister.util.NetworkUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class ChwSyncIntentServiceTest {
    private static final long PREVIOUS_SYNC = 1234L;

    @Test
    public void upToDateSyncPublishesNewTimestampBeforeCompletionBroadcast() {
        assertTrue(completeAndReadTimestamp(FetchStatus.nothingFetched) > PREVIOUS_SYNC);
    }

    @Test
    public void failedSyncKeepsPreviousTimestamp() {
        assertEquals(PREVIOUS_SYNC, completeAndReadTimestamp(FetchStatus.fetchedFailed));
    }

    @Test
    public void offlineSyncKeepsPreviousTimestamp() {
        assertEquals(PREVIOUS_SYNC, completeAndReadTimestamp(FetchStatus.noConnection));
    }

    @Test
    public void startCompletionAndProgressBroadcastsTargetTheApplication() {
        Context app = RuntimeEnvironment.getApplication();
        List<FetchStatus> sent = new ArrayList<>();
        TestService service = new TestService(new ContextWrapper(app) {
            @Override
            public void sendBroadcast(Intent intent) {
                assertEquals(app.getPackageName(), intent.getPackage());
                sent.add((FetchStatus) intent.getSerializableExtra(SyncStatusBroadcastReceiver.EXTRA_FETCH_STATUS));
            }
        });
        try (MockedStatic<NetworkUtils> network = mockStatic(NetworkUtils.class)) {
            network.when(NetworkUtils::isNetworkAvailable).thenReturn(false);
            service.startSync();
        }
        service.reportUploadProgress();
        assertEquals(Arrays.asList(FetchStatus.fetchStarted, FetchStatus.noConnection, FetchStatus.fetchProgress), sent);
    }

    private long completeAndReadTimestamp(FetchStatus status) {
        Context app = RuntimeEnvironment.getApplication();
        AllSharedPreferences preferences = new AllSharedPreferences(PreferenceManager.getDefaultSharedPreferences(app));
        preferences.updateLastCheckTimeStamp(PREVIOUS_SYNC);
        ECSyncHelper helper = new PreferenceBackedSyncHelper(app, preferences);
        AtomicLong timestampAtBroadcast = new AtomicLong(-1L);
        TestService service = new TestService(new ContextWrapper(app) {
            @Override
            public void sendBroadcast(Intent intent) {
                assertEquals(SyncStatusBroadcastReceiver.ACTION_SYNC_STATUS, intent.getAction());
                assertEquals(status, intent.getSerializableExtra(SyncStatusBroadcastReceiver.EXTRA_FETCH_STATUS));
                assertTrue(intent.getBooleanExtra(SyncStatusBroadcastReceiver.EXTRA_COMPLETE_STATUS, false));
                assertEquals(-1L, timestampAtBroadcast.getAndSet(preferences.fetchLastCheckTimeStamp()));
            }
        });
        try (MockedStatic<ECSyncHelper> helpers = mockStatic(ECSyncHelper.class)) {
            helpers.when(() -> ECSyncHelper.getInstance(any())).thenReturn(helper);
            service.finishSync(status);
        }
        long persisted = preferences.fetchLastCheckTimeStamp();
        assertEquals(persisted, timestampAtBroadcast.get());
        return persisted;
    }

    private static class TestService extends ChwSyncIntentService {
        TestService(Context context) {
            attachBaseContext(context);
        }

        void finishSync(FetchStatus status) {
            complete(status);
        }

        void startSync() {
            handleSync();
        }

        void reportUploadProgress() {
            updateProgress(1, 2);
        }
    }

    private static class PreferenceBackedSyncHelper extends ECSyncHelper {
        PreferenceBackedSyncHelper(Context context, AllSharedPreferences preferences) {
            super(context, null);
            allSharedPreferences = preferences;
        }
    }
}
