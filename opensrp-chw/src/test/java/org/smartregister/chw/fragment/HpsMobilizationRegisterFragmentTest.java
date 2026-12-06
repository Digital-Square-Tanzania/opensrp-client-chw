package org.smartregister.chw.fragment;

import android.view.View;

import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.Test;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.hps.dao.HpsDao;
import org.smartregister.chw.hps.domain.HpsMobilizationSessionModel;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@Config(sdk = 28)
public class HpsMobilizationRegisterFragmentTest extends BaseUnitTest {
    @Test
    public void delayedAdapterSetupAfterDetachSkipsTheQuery() {
        HpsMobilizationRegisterFragment fragment = mock(
                HpsMobilizationRegisterFragment.class, CALLS_REAL_METHODS);

        try (MockedStatic<HpsDao> dao = mockStatic(HpsDao.class)) {
            dao.when(HpsDao::getHpsMobilizationSessions)
                    .thenReturn(Collections.singletonList(new HpsMobilizationSessionModel()));

            fragment.setUpAdapter();

            dao.verifyNoInteractions();
        }
    }

    @Test
    public void attachedFragmentStillLoadsMobilizationSessions() {
        FragmentActivity activity = Robolectric.buildActivity(FragmentActivity.class).get();
        HpsMobilizationRegisterFragment fragment = mock(
                HpsMobilizationRegisterFragment.class, CALLS_REAL_METHODS);
        RecyclerView clientsView = new RecyclerView(activity);
        ReflectionHelpers.setField(fragment, "clientsView", clientsView);
        when(fragment.getActivity()).thenReturn(activity);
        when(fragment.getView()).thenReturn(new View(activity));
        assertNull(clientsView.getAdapter());

        try (MockedStatic<HpsDao> dao = mockStatic(HpsDao.class)) {
            dao.when(HpsDao::getHpsMobilizationSessions)
                    .thenReturn(Collections.singletonList(new HpsMobilizationSessionModel()));

            fragment.setUpAdapter();

            assertEquals(1, clientsView.getAdapter().getItemCount());
        }
    }
}
