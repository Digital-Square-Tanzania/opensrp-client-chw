package org.smartregister.chw.model;

import static org.smartregister.AllConstants.TEAM_ROLE_IDENTIFIER;

import android.content.SharedPreferences;

import org.smartregister.chw.R;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.core.model.NavigationModel;
import org.smartregister.chw.core.model.NavigationOption;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.util.Constants;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.util.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NavigationModelFlv implements NavigationModel.Flavor {

    private static final List<NavigationOption> navigationOptions = new ArrayList<>();

    public static void resetNavigationOptions() {
        navigationOptions.clear();
    }

    public static List<NavigationOption> refreshNavigationOptions() {
        resetNavigationOptions();
        return new NavigationModelFlv().getNavigationItems();
    }

    @Override
    public List<NavigationOption> getNavigationItems() {
        if (navigationOptions.isEmpty()) {
            NavigationOption op1 = new NavigationOption(R.mipmap.sidemenu_families, R.mipmap.sidemenu_families_active, R.string.menu_all_families, Constants.DrawerMenu.ALL_FAMILIES, 0);
            NavigationOption op2 = new NavigationOption(R.mipmap.sidemenu_children, R.mipmap.sidemenu_children_active, R.string.menu_child_clients, Constants.DrawerMenu.CHILD_CLIENTS, 0);

            NavigationOption op3 = new NavigationOption(R.mipmap.sidemenu_anc, R.mipmap.sidemenu_anc_active, R.string.menu_anc, Constants.DrawerMenu.ANC, 0);
            NavigationOption op5 = new NavigationOption(R.mipmap.sidemenu_pnc, R.mipmap.sidemenu_pnc_active, R.string.menu_pnc, Constants.DrawerMenu.PNC, 0);
            NavigationOption op6 = new NavigationOption(R.mipmap.sidemenu_fp, R.mipmap.sidemenu_fp_active, R.string.menu_family_planing, Constants.DrawerMenu.FAMILY_PLANNING, 0);
            NavigationOption op7 = new NavigationOption(R.mipmap.sidemenu_malaria, R.mipmap.sidemenu_malaria_active, R.string.menu_malaria, Constants.DrawerMenu.MALARIA, 0);
            NavigationOption op8 = new NavigationOption(R.mipmap.sidemenu_referrals, R.mipmap.sidemenu_referrals_active, R.string.menu_referrals, Constants.DrawerMenu.REFERRALS, 0);
            NavigationOption op9 = new NavigationOption(R.mipmap.sidemenu_updates, R.mipmap.sidemenu_updates_active, R.string.updates, CoreConstants.DrawerMenu.UPDATES, 0);
            NavigationOption op10 = new NavigationOption(R.drawable.sidemenu_all_clients, R.drawable.sidemenu_all_clients_active, R.string.menu_all_clients, CoreConstants.DrawerMenu.ALL_CLIENTS, 0);
            NavigationOption op11 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.menu_hiv, CoreConstants.DrawerMenu.CBHS_CLIENTS, 0);
            NavigationOption op12 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.menu_hiv_index_contacts, CoreConstants.DrawerMenu.HIV_INDEX_CLIENTS, 0);
            NavigationOption op13 = new NavigationOption(R.drawable.sidemenu_pmtct, R.drawable.sidemenu_pmtct_active, R.string.mother_mentor, CoreConstants.DrawerMenu.MOTHER_MENTOR, 0);
            NavigationOption op14 = new NavigationOption(R.mipmap.sidemenu_tb, R.mipmap.sidemenu_tb_active, R.string.menu_tb, CoreConstants.DrawerMenu.TB_CLIENTS, 0);
            NavigationOption op15 = new NavigationOption(R.mipmap.sidemenu_referrals, R.mipmap.sidemenu_referrals_active, R.string.menu_ltfu, Constants.DrawerMenu.LTFU, 0);
            NavigationOption op16 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.menu_hivst, CoreConstants.DrawerMenu.HIV_SELF_TESTING, 0);
            NavigationOption op17 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.menu_cdp, CoreConstants.DrawerMenu.CDP, 0);
            NavigationOption op18 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.menu_kvp, CoreConstants.DrawerMenu.KVP_PrEP, 0);
            NavigationOption op19 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.menu_AGYW, CoreConstants.DrawerMenu.AGYW, 0);
            NavigationOption op20 = new NavigationOption(R.mipmap.sidemenu_malaria, R.mipmap.sidemenu_malaria_active, R.string.menu_iccm, CoreConstants.DrawerMenu.ICCM, 0);

            NavigationOption op21 = new NavigationOption(R.mipmap.sidemenu_updates, R.mipmap.sidemenu_updates_active, R.string.sbc, CoreConstants.DrawerMenu.SBC, 0);
            NavigationOption op22 = new NavigationOption(R.mipmap.sidemenu_updates, R.mipmap.sidemenu_updates_active, R.string.sbc_monthly_social_media_report, CoreConstants.DrawerMenu.SBC_MONTHLY_SOCIAL_MEDIA_REPORT, 0);
            NavigationOption op23 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.asrh, CoreConstants.DrawerMenu.AYSRH, 0);
            NavigationOption op24 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.cecap, CoreConstants.DrawerMenu.CECAP, 0);
            NavigationOption op25 = new NavigationOption(R.drawable.hps_disactive, R.drawable.hps_active, R.string.hps, CoreConstants.DrawerMenu.HPS, 0);

            NavigationOption op26 = new NavigationOption(R.drawable.ic_linkage_gray, R.drawable.ic_linkage, R.string.nav_menu_linkage, CoreConstants.DrawerMenu.ADDO_LINKAGE, 0);
            NavigationOption op27 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, org.smartregister.chw.core.R.string.menu_ayp_inschool, CoreConstants.DrawerMenu.AYP_IN_SCHOOL, 0);
            NavigationOption op28 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, org.smartregister.chw.core.R.string.menu_ayp_outschool, CoreConstants.DrawerMenu.AYP_OUT_SCHOOL, 0);
            NavigationOption op29 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, org.smartregister.chw.core.R.string.menu_ayp_parental, CoreConstants.DrawerMenu.AYP_PARENTAL, 0);
            NavigationOption op30 = new NavigationOption(R.mipmap.sidemenu_tb, R.mipmap.sidemenu_tb_active, R.string.menu_tbleprosy, CoreConstants.DrawerMenu.TBLEPROSY, 0);
            NavigationOption op31 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, org.smartregister.chw.core.R.string.menu_harm_reduction, CoreConstants.DrawerMenu.HARM_REDUCTION, 0);
            NavigationOption op32 = new NavigationOption(R.mipmap.sidemenu_hiv, R.mipmap.sidemenu_hiv_active, R.string.harm_reduction_sober_house, CoreConstants.DrawerMenu.HARM_REDUCTION_SOBER_HOUSE, 0);
            NavigationOption op33 = new NavigationOption(R.drawable.ic_ncd, R.drawable.ic_ncd_blue, R.string.nav_menu_ncd, CoreConstants.DrawerMenu.NCD, 0);

            AllSharedPreferences allSharedPreferences = Utils.getAllSharedPreferences();
            SharedPreferences preferences = allSharedPreferences.getPreferences();
            String teamRoleIdentifier = "";
            if (preferences != null) {
                teamRoleIdentifier = preferences.getString(TEAM_ROLE_IDENTIFIER, "");
            }

            if (!teamRoleIdentifier.isEmpty()) {
                switch (teamRoleIdentifier) {
                    case "PE_MAMA_KINARA":
                        navigationOptions.addAll(Arrays.asList(op10,op1));
                        if (ChwApplication.getApplicationFlavor().hasMotherMentor()) {
                            navigationOptions.add(op13);
                        }
                        navigationOptions.addAll(Arrays.asList(op8, op9));
                        break;
                    case "cbhs_provider":
                        navigationOptions.addAll(Arrays.asList(op10, op11, op12, op8, op9, op15));
                        break;
                    case "iccm_provider":
                        navigationOptions.addAll(Arrays.asList(op10, op20, op8, op9));
                        break;
                    case "rmncah_provider":
                        navigationOptions.addAll(Arrays.asList(op10, op1, op3, op5, op2, op25, op8, op9));
                        break;
                    case "AYP_OUT_OF_SCHOOL":
                        navigationOptions.addAll(Arrays.asList(op10, op28, op16, op9, op8));
                        break;
                    default:
                        navigationOptions.addAll(Arrays.asList(op10, op1, op11, op12, op3, op5, op2));
                        if (ChwApplication.getApplicationFlavor().hasMotherMentor()) {
                            navigationOptions.add(op13);
                        }
                        if (ChwApplication.getApplicationFlavor().hasNCD()) {
                            navigationOptions.add(3, op33);
                        }
                        if (ChwApplication.getApplicationFlavor().hasHIVST()) {
                            navigationOptions.add(op16);
                        }
                        if (ChwApplication.getApplicationFlavor().hasCdp()) {
                            navigationOptions.add(op17);
                        }
                        if (ChwApplication.getApplicationFlavor().hasAGYW()) {
                            navigationOptions.add(op19);
                        }
                        if (ChwApplication.getApplicationFlavor().hasKvp()) {
                            navigationOptions.add(op18);
                        }
                        if (ChwApplication.getApplicationFlavor().hasTbLeprosy()) {
                            navigationOptions.add(op30);
                        }
                        if (ChwApplication.getApplicationFlavor().hasHarmReduction()) {
                            navigationOptions.add(op31);
                        }
                        if (ChwApplication.getApplicationFlavor().hasHarmReductionSoberHouse()) {
                            navigationOptions.add(op32);
                        }
                        if (ChwApplication.getApplicationFlavor().hasMalaria()) {
                            navigationOptions.add(op7);
                        }
                        if (ChwApplication.getApplicationFlavor().hasSbc()) {
                            navigationOptions.add(op22);
                            navigationOptions.add(op21);
                        }

                        if (teamRoleIdentifier.contains("icchw") && ChwApplication.getApplicationFlavor().hasHps()) {
                            navigationOptions.add(2, op25);
                        }

                        if (teamRoleIdentifier.contains("icchw") && ChwApplication.getApplicationFlavor().hasICCM()) {
                            navigationOptions.add(3, op20);
                        }

                        if (ChwApplication.getApplicationFlavor().hasFamilyPlanning()) {
                            navigationOptions.add(op6);
                        }

                        if (ChwApplication.getApplicationFlavor().hasAyp()) {
                            navigationOptions.add(op28);
//                            DISABLED AYP PARENTAL AND IN-SCHOOL
//                            navigationOptions.add(op27);
//                            navigationOptions.add(op29);
                        }
                        if (ChwApplication.getApplicationFlavor().hasADDO()) {
                            navigationOptions.add(op26);
                        }

                        navigationOptions.addAll(Arrays.asList(op8, op9, op15));
                        break;
                }
            } else {
                navigationOptions.addAll(Arrays.asList(op10, op1, op11, op12, op3, op5, op2));
                if (ChwApplication.getApplicationFlavor().hasMotherMentor()) {
                    navigationOptions.add(op13);
                }
                if (ChwApplication.getApplicationFlavor().hasNCD()) {
                    navigationOptions.add(3, op33);
                }
                if (ChwApplication.getApplicationFlavor().hasHIVST()) {
                    navigationOptions.add(op16);
                }
                if (ChwApplication.getApplicationFlavor().hasCdp()) {
                    navigationOptions.add(op17);
                }
                if (ChwApplication.getApplicationFlavor().hasAGYW()) {
                    navigationOptions.add(op19);
                }
                if (ChwApplication.getApplicationFlavor().hasKvp()) {
                    navigationOptions.add(op18);
                }
                if (ChwApplication.getApplicationFlavor().hasTbLeprosy()) {
                    navigationOptions.add(op30);
                }
                if (ChwApplication.getApplicationFlavor().hasHarmReduction()) {
                    navigationOptions.add(op31);
                }
                if (ChwApplication.getApplicationFlavor().hasHarmReductionSoberHouse()) {
                    navigationOptions.add(op32);
                }
                if (ChwApplication.getApplicationFlavor().hasMalaria()) {
                    navigationOptions.add(op7);
                }
                if (ChwApplication.getApplicationFlavor().hasCecap()) {
                    navigationOptions.add(op24);
                }

                if (ChwApplication.getApplicationFlavor().hasAsrh()) {
                    navigationOptions.add(op23);
                }
                if (ChwApplication.getApplicationFlavor().hasAyp()) {
                    navigationOptions.add(op28);
//                    DISABLED AYP PARENTAL AND IN-SCHOOL
//                    navigationOptions.add(op27);
//                    navigationOptions.add(op29);
                }
                if (ChwApplication.getApplicationFlavor().hasSbc()) {
                    navigationOptions.add(op21);
                }
                if (ChwApplication.getApplicationFlavor().hasFamilyPlanning()) {
                    navigationOptions.add(op6);
                }
                if (ChwApplication.getApplicationFlavor().hasADDO()) {
                    navigationOptions.add(op26);
                }
                navigationOptions.addAll(Arrays.asList(op8, op9, op15));
            }
        }

        return navigationOptions;
    }
}
