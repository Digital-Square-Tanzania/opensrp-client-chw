package org.smartregister.chw.service;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Application;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.core.repository.CoreChwRepository;
import org.smartregister.chw.core.repository.ScheduleRepository;
import org.smartregister.dao.AbstractDao;
import org.smartregister.repository.Repository;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class SchedulesIntentServiceTest {
    private Repository previousDaoRepository;
    private CoreChwApplication application;
    private MockedStatic<CoreChwApplication> applicationSingleton;
    private CoreChwRepository repository;
    private SchedulesIntentService service;

    @Before
    public void setUp() {
        application = mock(CoreChwApplication.class);
        applicationSingleton = mockStatic(CoreChwApplication.class);
        applicationSingleton.when(CoreChwApplication::getInstance).thenReturn(application);
        repository = mock(CoreChwRepository.class, CALLS_REAL_METHODS);
        previousDaoRepository = ReflectionHelpers.getStaticField(AbstractDao.class, "repository");
        ReflectionHelpers.setStaticField(AbstractDao.class, "repository", repository);
        service = spy(new SchedulesIntentService());
        doReturn(false).when(service).isSyncing();
    }

    @After
    public void tearDown() {
        ReflectionHelpers.setStaticField(AbstractDao.class, "repository", previousDaoRepository);
        applicationSingleton.close();
    }

    @Test
    public void schedulesWaitForTheDatabasePassword() {
        when(application.getPassword()).thenReturn(null, " ");

        service.onHandleIntent(null);
        service.onHandleIntent(null);

        verify(repository, never()).getWritableDatabase();
    }

    @Test
    public void schedulesRunOnceTheDatabasePasswordIsAvailable() {
        service.onHandleIntent(null);
        when(application.getPassword()).thenReturn("test-passphrase");
        when(application.getScheduleRepository()).thenReturn(mock(ScheduleRepository.class));
        SQLiteDatabase database = mock(SQLiteDatabase.class);
        when(database.isOpen()).thenReturn(true);
        ReflectionHelpers.setField(repository, "writableDatabase", database);
        ReflectionHelpers.setField(repository, "readableDatabase", database);

        try (MockedStatic<ChwApplication> chwApplication = mockStatic(ChwApplication.class)) {
            chwApplication.when(ChwApplication::getApplicationFlavor)
                    .thenReturn(mock(ChwApplication.Flavor.class));
            service.onHandleIntent(null);
        }

        verify(database).execSQL(startsWith("delete from alerts"));
    }

    @Test
    public void unexpectedDatabaseFailureStillPropagates() {
        when(application.getPassword()).thenReturn("test-passphrase");
        IllegalStateException failure = new IllegalStateException("Unexpected database failure");
        doThrow(failure).when(repository).getWritableDatabase();

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.onHandleIntent(null)));
    }
}
