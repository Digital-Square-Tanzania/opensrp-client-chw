package org.smartregister.chw.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mockStatic;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.Context;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.R;
import org.smartregister.chw.application.TestChwApplication;
import org.smartregister.chw.core.adapter.NotificationListAdapter;
import org.smartregister.chw.core.utils.ChwNotificationUtil;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.hiv.domain.HivMemberObject;
import org.smartregister.chw.hiv.util.Constants;
import org.smartregister.chw.shadows.ContextShadow;

@Config(sdk = 28, application = HivProfileSessionTest.SessionApplication.class,
        shadows = HivProfileSessionTest.SessionContext.class)
public class HivProfileSessionTest extends BaseUnitTest {
    @Before
    public void setUp() {
        SessionContext.loggedOut = false;
    }

    @Test
    public void expiredSessionRedirectsWithoutBindingOrRefreshingNotifications() {
        SessionContext.loggedOut = true;
        SessionApplication application = (SessionApplication) RuntimeEnvironment.getApplication();
        try (MockedStatic<ChwNotificationUtil> notifications = mockStatic(ChwNotificationUtil.class)) {
            ActivityController<HivProfileActivity> controller = Robolectric.buildActivity(HivProfileActivity.class)
                    .create().start().resume();

            assertEquals(2, application.logoutCount);
            assertNull(controller.get().findViewById(R.id.notification_and_referral_recycler_view));
            notifications.verifyNoInteractions();
            controller.pause().stop().destroy();
        }
    }

    @Test
    public void authenticatedCreationBindsNotificationsAndFamilyToolbarTitle() {
        ActivityController<LayoutProfile> controller = create(LayoutProfile.class);
        HivProfileActivity profile = controller.get();

        RecyclerView notifications = profile.findViewById(R.id.notification_and_referral_recycler_view);
        assertTrue(notifications.getLayoutManager() instanceof LinearLayoutManager);
        NotificationListAdapter adapter = ReflectionHelpers.getField(profile, "notificationListAdapter");
        assertSame(adapter, notifications.getAdapter());
        assertSame(profile, ReflectionHelpers.getField(adapter, "onClickListener"));
        TextView title = profile.findViewById(org.smartregister.chw.core.R.id.toolbar_title);
        assertEquals(profile.getString(org.smartregister.chw.core.R.string.return_to_family_name, "Test family"),
                title.getText().toString());
        controller.destroy();
    }

    @Test
    public void authenticatedCreationToleratesAnUnavailableNotificationList() {
        ActivityController<ProfileWithoutNotificationList> controller = create(ProfileWithoutNotificationList.class);

        assertNull(controller.get().findViewById(R.id.notification_and_referral_recycler_view));
        controller.destroy();
    }

    private <T extends HivProfileActivity> ActivityController<T> create(Class<T> type) {
        HivMemberObject member = new HivMemberObject(null);
        member.setBaseEntityId("test-member");
        member.setFamilyName("Test family");
        member.setGender("Male");
        member.setCtcNumber("");
        Intent intent = new Intent().putExtra(Constants.ActivityPayload.HIV_MEMBER_OBJECT, member)
                .putExtra(CoreConstants.INTENT_KEY.TOOLBAR_TITLE, org.smartregister.chw.core.R.string.return_to_family_name);
        ActivityController<T> controller = Robolectric.buildActivity(type, intent);
        controller.get().setTheme(org.smartregister.family.R.style.FamilyTheme_NoActionBar);
        return controller.create();
    }

    public static class SessionApplication extends TestChwApplication {
        int logoutCount;

        @Override
        public void logoutCurrentUser() {
            logoutCount++;
        }
    }

    @Implements(Context.class)
    public static class SessionContext extends ContextShadow {
        static boolean loggedOut;

        @Implementation
        public boolean IsUserLoggedOut() {
            return loggedOut;
        }
    }

    public static class LayoutProfile extends HivProfileActivity {
        @Override
        public void setupViews() {
            // Leave follow-up jobs out of the layout lifecycle test.
        }

        @Override
        protected void initializePresenter() {
            // Profile data is supplied through the intent.
        }

        @Override
        protected void fetchProfileData() {
            // Avoid asynchronous data access while verifying the creation hook.
        }
    }

    public static class ProfileWithoutNotificationList extends LayoutProfile {
        @Override
        public <T extends View> T findViewById(int id) {
            return id == R.id.notification_and_referral_recycler_view ? null : super.findViewById(id);
        }
    }
}
