package org.smartregister.chw.fragment;

import androidx.fragment.app.FragmentActivity;

import junit.framework.TestCase;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;
import org.smartregister.chw.BaseUnitTest;

public class PncRegisterFragmentTest extends BaseUnitTest {

    @Mock
    private FragmentActivity activity;

    private PncRegisterFragment pncRegisterFragment;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        PncRegisterFragment objct = new PncRegisterFragment();
        pncRegisterFragment = Mockito.spy(objct);
    }

    @Test
    public void searchUsesAnEscapedSqlPatternForApostrophesInNames() {
        String filter = ReflectionHelpers.callInstanceMethod(pncRegisterFragment, "getSearchFilter",
                ClassParameter.from(String.class, "O'Neil"));

        TestCase.assertEquals("ec_family_member.first_name like '%O''Neil%' "
                + "or ec_family_member.last_name like '%O''Neil%' "
                + "or ec_family_member.middle_name like '%O''Neil%' "
                + "or ec_family_member.unique_id like '%O''Neil%'", filter.trim().replaceAll(" +", " "));
    }


    @Test
    public void testInitializePresenter() {
        Mockito.doReturn(activity).when(pncRegisterFragment).getActivity();

        pncRegisterFragment.initializePresenter();
        TestCase.assertNotNull(pncRegisterFragment.presenter());
    }


}


