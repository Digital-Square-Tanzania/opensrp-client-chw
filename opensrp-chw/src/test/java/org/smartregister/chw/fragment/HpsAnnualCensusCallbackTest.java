package org.smartregister.chw.fragment;

import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.robolectric.Robolectric;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.domain.HpsAnnualCensusListItem;
import org.smartregister.chw.interactor.HpsAnnualCensusRegisterInteractor;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Config(sdk = 28)
public class HpsAnnualCensusCallbackTest extends BaseUnitTest {
    private HpsAnnualCensusRegisterFragment fragment;
    private FragmentActivity activity;
    private RecyclerView clientsView;
    private LinearLayout emptyView;
    private ImageView syncButton;

    @Before
    public void setUp() {
        activity = Robolectric.buildActivity(FragmentActivity.class).get();
        fragment = mock(HpsAnnualCensusRegisterFragment.class, CALLS_REAL_METHODS);
        clientsView = new RecyclerView(activity);
        emptyView = new LinearLayout(activity);
        emptyView.setVisibility(View.GONE);
        syncButton = new ImageView(activity);
        syncButton.setVisibility(View.GONE);
        View rootView = new View(activity);
        ReflectionHelpers.setField(fragment, "clientsView", clientsView);
        ReflectionHelpers.setField(fragment, "emptyViewLayout", emptyView);
        ReflectionHelpers.setField(fragment, "syncButton", syncButton);
        ReflectionHelpers.setField(fragment, "rootView", rootView);
        when(fragment.isAdded()).thenReturn(true);
        when(fragment.getView()).thenReturn(rootView);
        when(fragment.getActivity()).thenReturn(activity);
    }

    @Test
    public void emptyResultAfterDetachDoesNotRefreshSyncButton() {
        try (MockedConstruction<HpsAnnualCensusRegisterInteractor> construction =
                     mockConstruction(HpsAnnualCensusRegisterInteractor.class)) {
            fragment.setUpAdapter();
            HpsAnnualCensusRegisterInteractor.Callback callback = captureCallback(construction);
            when(fragment.isAdded()).thenReturn(false);
            when(fragment.getActivity()).thenReturn(null);
            when(fragment.getView()).thenReturn(null);

            callback.onData(Collections.emptyList());

            assertEquals(View.GONE, emptyView.getVisibility());
            assertEquals(View.GONE, syncButton.getVisibility());
        }
    }

    @Test
    public void populatedResultAfterViewReplacementDoesNotReplaceAdapter() {
        try (MockedConstruction<HpsAnnualCensusRegisterInteractor> construction =
                     mockConstruction(HpsAnnualCensusRegisterInteractor.class)) {
            fragment.setUpAdapter();
            HpsAnnualCensusRegisterInteractor.Callback callback = captureCallback(construction);
            when(fragment.getView()).thenReturn(new View(activity));

            callback.onData(Collections.singletonList(new HpsAnnualCensusListItem("test-census", "2025")));

            assertNull(clientsView.getAdapter());
        }
    }

    @Test
    public void activeViewShowsEmptyStateAndAddButton() {
        try (MockedConstruction<HpsAnnualCensusRegisterInteractor> construction =
                     mockConstruction(HpsAnnualCensusRegisterInteractor.class)) {
            View rootView = fragment.getView();
            when(fragment.getView()).thenReturn(null);
            fragment.setUpAdapter();
            when(fragment.getView()).thenReturn(rootView);
            captureCallback(construction).onData(Collections.emptyList());

            assertEquals(View.VISIBLE, emptyView.getVisibility());
            assertEquals(View.VISIBLE, syncButton.getVisibility());
        }
    }

    private HpsAnnualCensusRegisterInteractor.Callback captureCallback(
            MockedConstruction<HpsAnnualCensusRegisterInteractor> construction) {
        ArgumentCaptor<HpsAnnualCensusRegisterInteractor.Callback> callback =
                ArgumentCaptor.forClass(HpsAnnualCensusRegisterInteractor.Callback.class);
        verify(construction.constructed().get(0)).fetchItems(callback.capture());
        return callback.getValue();
    }
}
