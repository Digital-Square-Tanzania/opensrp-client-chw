package org.smartregister.chw.fragment;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Test;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.R;
import org.smartregister.chw.model.IccmRegisterFragmentModel;
import org.smartregister.chw.presenter.IccmRegisterFragmentPresenter;
import org.smartregister.commonregistry.CommonRepository;
import org.smartregister.cursoradapter.RecyclerViewPaginatedAdapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Config(sdk = 28)
public class IccmRegisterDueFilterTest extends BaseUnitTest {
    @Test
    public void dueActionDoesNotActivateAMalariaDateFilter() {
        TestRegister fragment = new TestRegister();
        FrameLayout dueControl = new FrameLayout(RuntimeEnvironment.getApplication());
        TextView label = new TextView(dueControl.getContext());
        label.setId(R.id.due_only_text_view);
        dueControl.addView(label);

        fragment.toggleFilterSelection(dueControl);

        assertNull(dueControl.getTag());
        String query = ReflectionHelpers.callInstanceMethod(fragment, "defaultFilterAndSortQuery");
        assertFalse(query.contains("malaria_test_date"));
    }

    private static class TestRegister extends IccmRegisterFragment {
        private final CommonRepository repository = mock(CommonRepository.class);

        TestRegister() {
            IccmRegisterFragmentModel model = new IccmRegisterFragmentModel();
            IccmRegisterFragmentPresenter registerPresenter = new IccmRegisterFragmentPresenter(this, model, null);
            presenter = registerPresenter;
            clientAdapter = mock(RecyclerViewPaginatedAdapter.class);
            when(clientAdapter.getCurrentlimit()).thenReturn(20);
            String table = registerPresenter.getMainTable();
            initializeQueryParams(table, "", model.mainSelect(table, registerPresenter.getMainCondition()));
        }

        @Override
        public CommonRepository commonRepository() {
            return repository;
        }

        @Override
        protected void filterDue(String filter, String joinTable, String mainCondition) {
            // Inspect the resulting browse query without scheduling a loader.
        }
    }
}
