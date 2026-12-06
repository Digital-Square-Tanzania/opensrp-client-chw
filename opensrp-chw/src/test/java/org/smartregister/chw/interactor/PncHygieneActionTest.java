package org.smartregister.chw.interactor;

import android.content.Context;

import com.vijay.jsonwizard.utils.FormUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.BaseUnitTest;
import org.smartregister.chw.anc.model.BaseAncHomeVisitAction;
import org.smartregister.chw.core.utils.Utils;

import java.util.LinkedHashMap;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@Config(sdk = 28)
public class PncHygieneActionTest extends BaseUnitTest {
    private BaseAncHomeVisitAction action;

    @Before
    public void setUp() throws JSONException {
        Context context = RuntimeEnvironment.application;
        PncHomeVisitInteractorFlv interactor = new PncHomeVisitInteractorFlv();
        LinkedHashMap<String, BaseAncHomeVisitAction> actions = new LinkedHashMap<>();
        ReflectionHelpers.setField(interactor, "context", context);
        ReflectionHelpers.setField(interactor, "actionList", actions);
        FormUtils forms = mock(FormUtils.class);
        ReflectionHelpers.setField(interactor, "formUtils", forms);
        String name = "pnc_hygiene_observation";
        when(forms.getFormJsonFromRepositoryOrAssets(context, name)).thenReturn(form(null, null));

        try (MockedStatic<Utils> coreUtils = mockStatic(Utils.class)) {
            coreUtils.when(() -> Utils.getLocalForm(name)).thenReturn(name);
            ReflectionHelpers.callInstanceMethod(interactor, "evaluateEnvironmentalHygiene");
        }
        action = actions.values().iterator().next();
    }

    @Test
    public void missingLatrineAnswerLeavesTheActionPending() throws JSONException {
        assertStatus(BaseAncHomeVisitAction.Status.PENDING, null, null);
    }

    @Test
    public void aNegativeLatrineAnswerCompletesTheAction() throws JSONException {
        assertStatus(BaseAncHomeVisitAction.Status.COMPLETED, "No", null);
    }

    @Test
    public void aPositiveLatrineAnswerRequiresAType() throws JSONException {
        assertStatus(BaseAncHomeVisitAction.Status.PENDING, "Yes", null);
        assertStatus(BaseAncHomeVisitAction.Status.COMPLETED, "Yes", "[\"pit\"]");
    }

    private void assertStatus(BaseAncHomeVisitAction.Status expected, String answer, String types) throws JSONException {
        action.setJsonPayload(form(answer, types).toString());
        action.evaluateStatus();
        assertEquals(expected, action.getActionStatus());
    }

    private JSONObject form(String answer, String types) throws JSONException {
        JSONArray fields = new JSONArray();
        if (answer != null) {
            fields.put(new JSONObject().put("key", "is_latrine_present").put("value", answer));
        }
        if (types != null) {
            fields.put(new JSONObject().put("key", "latrine_type").put("value", types));
        }
        return new JSONObject().put("count", "1").put("step1", new JSONObject().put("fields", fields));
    }
}
