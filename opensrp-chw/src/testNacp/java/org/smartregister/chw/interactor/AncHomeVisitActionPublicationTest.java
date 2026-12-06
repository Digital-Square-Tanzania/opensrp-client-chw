package org.smartregister.chw.interactor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.Context;
import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.os.Looper;

import com.vijay.jsonwizard.utils.FormUtils;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.annotation.LooperMode;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.R;
import org.smartregister.chw.anc.contract.BaseAncHomeVisitContract;
import org.smartregister.chw.anc.domain.MemberObject;
import org.smartregister.chw.anc.model.BaseAncHomeVisitAction;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.util.Constants;
import org.smartregister.domain.Location;
import org.smartregister.repository.LocationRepository;
import org.smartregister.view.activity.DrishtiApplication;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, shadows = AncHomeVisitActionPublicationTest.EmptyLocationRepository.class)
@LooperMode(LooperMode.Mode.PAUSED)
public class AncHomeVisitActionPublicationTest {
    private static final String REFERRAL_ANSWER = "{\"count\":\"1\",\"step1\":{\"fields\":["
            + "{\"key\":\"danger_signs_present\",\"type\":\"check_box\",\"value\":[\"chk_bleeding\"],"
            + "\"options\":[{\"key\":\"chk_bleeding\",\"text\":\"Bleeding\",\"value\":true}]}]}}";

    private AncHomeVisitInteractorFlv flavor;
    private Context english;
    private MemberObject member;
    private FormUtils formUtils;
    private DrishtiApplication previousApplication;
    private Locale previousLocale;
    private AssetManager previousAssets;

    @Before
    public void setUp() throws Exception {
        flavor = new AncHomeVisitInteractorFlv();
        english = contextFor(Locale.ENGLISH);
        CoreChwApplication application = mock(CoreChwApplication.class);
        when(application.getResources()).thenReturn(english.getResources());
        when(application.getApplicationContext()).thenReturn(english);
        previousApplication = ReflectionHelpers.getStaticField(DrishtiApplication.class, "mInstance");
        ReflectionHelpers.setStaticField(DrishtiApplication.class, "mInstance", application);
        previousLocale = Constants.JSON_FORM.locale;
        previousAssets = Constants.JSON_FORM.assetManager;
        Constants.JSON_FORM.setLocaleAndAssetManager(Locale.ENGLISH, english.getAssets());
        member = mock(MemberObject.class);
        when(member.getLastMenstrualPeriod()).thenReturn("01-01-2026");
        formUtils = mock(FormUtils.class);
        when(formUtils.getFormJsonFromRepositoryOrAssets(any(Context.class), anyString()))
                .thenAnswer(invocation -> new JSONObject("{\"count\":\"1\",\"step1\":{\"fields\":[]}}"));
        ReflectionHelpers.setField(flavor, "formUtils", formUtils);
    }

    @After
    public void tearDown() {
        ReflectionHelpers.setStaticField(DrishtiApplication.class, "mInstance", previousApplication);
        Constants.JSON_FORM.setLocaleAndAssetManager(previousLocale, previousAssets);
    }

    @Test
    public void initialActionsStayInOrderWhenDangerSignsAddAReferral() throws Exception {
        BaseAncHomeVisitContract.InteractorCallBack callback = mock(BaseAncHomeVisitContract.InteractorCallBack.class);
        LinkedHashMap<String, BaseAncHomeVisitAction> initial = flavor.calculateActions(viewFor(english), member, callback);
        String visitLocation = english.getString(R.string.pnc_hv_location);
        String dangerSigns = english.getString(R.string.anc_home_visit_danger_signs);
        initial.get(dangerSigns).setJsonPayload(REFERRAL_ANSWER);

        assertEquals(Arrays.asList(visitLocation, dangerSigns), new ArrayList<>(initial.keySet()));
    }

    @Test
    public void savedDangerSignsArePublishedWithTheCompleteInitialActions() throws Exception {
        String dangerSignsForm = Constants.JSON_FORM.ANC_HOME_VISIT.getDangerSigns();
        when(formUtils.getFormJsonFromRepositoryOrAssets(any(Context.class), eq(dangerSignsForm)))
                .thenAnswer(invocation -> new JSONObject(REFERRAL_ANSWER));
        ReflectionHelpers.setField(flavor, "details", Collections.singletonMap("saved-detail", Collections.emptyList()));
        BaseAncHomeVisitContract.InteractorCallBack callback = mock(BaseAncHomeVisitContract.InteractorCallBack.class);

        LinkedHashMap<String, BaseAncHomeVisitAction> initial = flavor.calculateActions(viewFor(english), member, callback);
        shadowOf(Looper.getMainLooper()).idle();

        verifyNoInteractions(callback);
        assertEquals(Arrays.asList(english.getString(R.string.pnc_hv_location),
                english.getString(R.string.home_visit_facility_referral),
                english.getString(R.string.anc_home_visit_danger_signs)), new ArrayList<>(initial.keySet()));
    }

    @Test
    public void dangerSignCallbackCanIterateWhileAnotherCalculationChangesTheActions() throws Exception {
        BaseAncHomeVisitContract.InteractorCallBack callback = mock(BaseAncHomeVisitContract.InteractorCallBack.class);
        BaseAncHomeVisitContract.InteractorCallBack nextCallback = mock(BaseAncHomeVisitContract.InteractorCallBack.class);
        LinkedHashMap<String, BaseAncHomeVisitAction> initial = flavor.calculateActions(viewFor(english), member, callback);
        String visitLocation = english.getString(R.string.pnc_hv_location);
        String dangerSigns = english.getString(R.string.anc_home_visit_danger_signs);
        String referral = english.getString(R.string.home_visit_facility_referral);
        Context swahili = contextFor(new Locale("sw"));

        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            doAnswer(invocation -> {
                LinkedHashMap<String, BaseAncHomeVisitAction> published = invocation.getArgument(0);
                Iterator<String> keys = published.keySet().iterator();
                List<String> displayed = new ArrayList<>();
                displayed.add(keys.next());

                worker.submit(() -> flavor.calculateActions(viewFor(swahili), member, nextCallback))
                        .get(5, TimeUnit.SECONDS);

                keys.forEachRemaining(displayed::add);
                assertEquals(Arrays.asList(visitLocation, dangerSigns, referral), displayed);
                assertSame(initial.get(dangerSigns), published.get(dangerSigns));
                return null;
            }).when(callback).preloadActions(any());

            initial.get(dangerSigns).setJsonPayload(REFERRAL_ANSWER);
            shadowOf(Looper.getMainLooper()).idle();

            verify(callback).preloadActions(any());
        } finally {
            worker.shutdownNow();
        }
    }

    private BaseAncHomeVisitContract.View viewFor(Context context) {
        BaseAncHomeVisitContract.View view = mock(BaseAncHomeVisitContract.View.class);
        when(view.getContext()).thenReturn(context);
        return view;
    }

    private Context contextFor(Locale locale) {
        Context application = RuntimeEnvironment.getApplication();
        Configuration localized = new Configuration(application.getResources().getConfiguration());
        localized.setLocale(locale);
        return application.createConfigurationContext(localized);
    }

    @Implements(LocationRepository.class)
    public static class EmptyLocationRepository {
        @Implementation
        protected List<Location> getAllLocations() {
            return Collections.emptyList();
        }
    }
}
