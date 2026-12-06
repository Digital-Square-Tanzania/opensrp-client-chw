package org.smartregister.chw.repository;


import static org.smartregister.chw.BuildConfig.VERSION_CODE;

import android.content.Context;
import android.database.Cursor;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.smartregister.chw.BuildConfig;
import org.smartregister.chw.anc.repository.VisitDetailsRepository;
import org.smartregister.chw.anc.repository.VisitRepository;
import org.smartregister.chw.application.ChwApplication;
import org.smartregister.chw.core.application.CoreChwApplication;
import org.smartregister.chw.core.repository.StockUsageReportRepository;
import org.smartregister.chw.core.utils.CoreConstants;
import org.smartregister.chw.mothermentor.repository.MotherMentorIitRepository;
import org.smartregister.chw.mothermentor.repository.MotherMentorReportingRepository;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.ncd.util.Constants;
import org.smartregister.chw.util.ChildDBConstants;
import org.smartregister.chw.util.ChwDBConstants;
import org.smartregister.chw.util.RepositoryUtils;
import org.smartregister.chw.util.RepositoryUtilsFlv;
import org.smartregister.domain.db.Column;
import org.smartregister.immunization.repository.RecurringServiceRecordRepository;
import org.smartregister.immunization.repository.VaccineRepository;
import org.smartregister.immunization.util.IMDatabaseUtils;
import org.smartregister.reporting.ReportingLibrary;
import org.smartregister.repository.AlertRepository;
import org.smartregister.repository.EventClientRepository;
import org.smartregister.util.DatabaseMigrationUtils;

import timber.log.Timber;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/**
 * Applies flavor-specific database upgrades, including HPS annual census migrations.
 */
public class ChwRepositoryFlv {
    private static String appVersionCodePref = "APP_VERSION_CODE";

    public static void onUpgrade(Context context, SQLiteDatabase db, int oldVersion, int newVersion) {
        Timber.w(ChwRepository.class.getName(),
                "Upgrading database from version " + oldVersion + " to "
                        + newVersion + ", which will destroy all old data");
        int upgradeTo = oldVersion + 1;
        while (upgradeTo <= newVersion) {
            switch (upgradeTo) {
                case 2:
                    upgradeToVersion2(context, db);
                    break;
                case 3:
                    upgradeToVersion3(db);
                    break;
                case 4:
                    upgradeToVersion4(db);
                    break;
                case 5:
                    upgradeToVersion5(db);
                    break;
                case 7:
                    upgradeToVersion7(db);
                    break;
                case 8:
                    upgradeToVersion8(db);
                    break;
                case 9:
                    upgradeToVersion9(db);
                    break;
                case 10:
                    upgradeToVersion10(db);
                    break;
                case 12:
                    upgradeToVersion12(db);
                    break;
                case 13:
                    upgradeToVersion13(db);
                    break;
                case 14:
                    upgradeToVersion14(db);
                    break;
                case 15:
                    upgradeToVersion15(db);
                    break;
                case 16:
                    upgradeToVersion16(db);
                    break;
                case 17:
                    upgradeToVersion17(db);
                    break;
                case 18:
                    upgradeToVersion18(db);
                    break;
                case 19:
                    upgradeToVersion19(db);
                    break;
                case 20:
                    upgradeToVersion20(db);
                    break;
                case 21:
                    upgradeToVersion21(db);
                    break;
                case 22:
                    upgradeToVersion22(db);
                    break;
                case 23:
                    upgradeToVersion23(db);
                    break;
                case 24:
                    upgradeToVersion24(db);
                    break;
                case 25:
                    upgradeToVersion25(db);
                    break;
                case 26:
                    upgradeToVersion26(db);
                    break;
                case 27:
                    upgradeToVersion27(db);
                    break;
                case 28:
                    upgradeToVersion28(db);
                    break;
                case 29:
                    upgradeToVersion29(db);
                    break;
                case 30:
                    upgradeToVersion30(db);
                    break;
                case 31:
                    upgradeToVersion31(db);
                    break;
                case 32:
                    upgradeToVersion32(db);
                    break;
                case 33:
                    upgradeToVersion33(db);
                    break;
                case 34:
                    upgradeToVersion34(db);
                    break;
                case 35:
                    upgradeToVersion35(db);
                    break;
                case 36:
                    upgradeToVersion36(db);
                    break;
                case 37:
                    upgradeToVersion37(db);
                    break;
                case 38:
                    upgradeToVersion38(db);
                    break;
                case 39:
                    upgradeToVersion39(db);
                    break;
                case 40:
                    upgradeToVersion40(db);
                    break;
                case 41:
                    upgradeToVersion41(db);
                    break;
                case 42:
                    upgradeToVersion42(db);
                    break;
                case 43:
                    upgradeToVersion43(db);
                    break;
                case 44:
                    upgradeToVersion44(db);
                    break;
                case 45:
                    upgradeToVersion45(db);
                    break;
                case 46:
                    upgradeToVersion46(db);
                    break;
                case 47:
                    upgradeToVersion47(db);
                    break;
                case 48:
                    upgradeToVersion48(db);
                    break;
                case 49:
                    upgradeToVersion49(db);
                    break;
                case 50:
                    upgradeToVersion50(db);
                    break;
                case 51:
                    // Development also used version 50, without the Mother Mentor tables.
                    if (newVersion >= 54) {
                        createMotherMentorTables(db);
                    }
                    upgradeToVersion51(db);
                    break;
                case 52:
                    upgradeToVersion52(db);
                    break;
                case 53:
                    upgradeToVersion53(db);
                    break;
                case 54:
                    upgradeToVersion54(db);
                    break;
                case 55:
                    KvpReportingMigration.upgrade(db, ReportingLibrary.getInstance(), newVersion < 76);
                    break;
                case 56:
                    TbLeprosyReportingMigration.upgrade(db, ReportingLibrary.getInstance());
                    break;
                case 57:
                    AgywReportingMigration.upgrade(db, ReportingLibrary.getInstance());
                    break;
                case 58:
                    MotherMentorPartnerWorkflowMigration.upgrade(db);
                    break;
                case 59:
                    org.smartregister.chw.mothermentor.repository.VisitDetailsRepository.createReportIndex(db);
                    break;
                case 60:
                    upgradeToVersion60(db);
                    break;
                case 61:
                    org.smartregister.chw.mothermentor.repository.MotherMentorPartnerClosureRepository.upgrade(db);
                    break;
                case 62:
                    org.smartregister.chw.mothermentor.repository.MotherMentorHouseholdClosureRepository.upgrade(db);
                    break;
                case 63:
                    org.smartregister.chw.mothermentor.repository.MotherMentorMotherDeliveryRepository.upgrade(db);
                    break;
                case 64:
                    org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository.upgrade(db);
                    break;
                case 65:
                    org.smartregister.chw.mothermentor.repository.MotherMentorMotherClosureRepository.upgrade(db);
                    break;
                case 66:
                    org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository.upgrade(db);
                    break;
                case 68:
                    // Backfill reciprocal exits even on devices that already ran the return-only migration.
                    MotherMentorIitRepository.upgrade(db);
                    break;
                case 69:
                    org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository.upgradeExitSchema(db);
                    break;
                case 70:
                    org.smartregister.chw.mothermentor.repository.MotherMentorHouseholdClosureRepository.rebuildMemberExits(db);
                    break;
                case 71:
                    org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository.upgradeDirectEnrollmentSchema(db);
                    break;
                case 72:
                    MotherMentorPartnerWorkflowMigration.upgradeReferralSchema(db);
                    break;
                case 73:
                case 74:
                case 75:
                    org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository.upgrade(db);
                    break;
                case 76:
                    KvpReportingMigration.repairOverwrittenVisitDates(db);
                    break;
                default:
                    break;
            }
            upgradeTo++;
        }
    }


    private static void upgradeToVersion2(Context context, SQLiteDatabase db) {
        try {
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_EVENT_ID_COL);
            db.execSQL(VaccineRepository.EVENT_ID_INDEX);
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_FORMSUBMISSION_ID_COL);
            db.execSQL(VaccineRepository.FORMSUBMISSION_INDEX);

            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_OUT_OF_AREA_COL);
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_OUT_OF_AREA_COL_INDEX);

//            EventClientRepository.createTable(db, EventClientRepository.Table.path_reports, EventClientRepository.report_column.values());
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_HIA2_STATUS_COL);

            IMDatabaseUtils.accessAssetsAndFillDataBaseForVaccineTypes(context, db);

        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion2 ");
        }

    }

    private static void upgradeToVersion3(SQLiteDatabase db) {
        try {
            Column[] columns = {EventClientRepository.event_column.formSubmissionId};
            EventClientRepository.createIndex(db, EventClientRepository.Table.event, columns);

            db.execSQL(VaccineRepository.ALTER_ADD_CREATED_AT_COLUMN);
            VaccineRepository.migrateCreatedAt(db);

            db.execSQL(RecurringServiceRecordRepository.ALTER_ADD_CREATED_AT_COLUMN);
            RecurringServiceRecordRepository.migrateCreatedAt(db);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion3 ");
        }
        try {
            Column[] columns = {EventClientRepository.event_column.formSubmissionId};
            EventClientRepository.createIndex(db, EventClientRepository.Table.event, columns);


        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion3 " + e.getMessage());
        }
    }

    private static void upgradeToVersion4(SQLiteDatabase db) {
        try {
            db.execSQL(AlertRepository.ALTER_ADD_OFFLINE_COLUMN);
            db.execSQL(AlertRepository.OFFLINE_INDEX);
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_TEAM_COL);
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_TEAM_ID_COL);
            db.execSQL(RecurringServiceRecordRepository.UPDATE_TABLE_ADD_TEAM_COL);
            db.execSQL(RecurringServiceRecordRepository.UPDATE_TABLE_ADD_TEAM_ID_COL);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion4 ");
        }

    }

    private static void upgradeToVersion5(SQLiteDatabase db) {
        try {
            db.execSQL(VaccineRepository.UPDATE_TABLE_ADD_CHILD_LOCATION_ID_COL);
            db.execSQL(RecurringServiceRecordRepository.UPDATE_TABLE_ADD_CHILD_LOCATION_ID_COL);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion5 ");
        }
    }

    private static void upgradeToVersion7(SQLiteDatabase db) {
        try {
            for (String query : RepositoryUtilsFlv.UPGRADE_V8) {
                db.execSQL(query);
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion7 ");
        }
    }

    private static void upgradeToVersion8(SQLiteDatabase db) {
        try {
            for (String query : RepositoryUtilsFlv.UPGRADE_V9) {
                db.execSQL(query);
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion8 ");
        }
    }

    private static void upgradeToVersion9(SQLiteDatabase db) {
        try {
            VisitRepository.createTable(db);
            VisitDetailsRepository.createTable(db);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion9 ");
        }
    }

    private static void upgradeToVersion10(SQLiteDatabase db) {
        try {
            for (String query : RepositoryUtils.UPGRADE_V10) {
                db.execSQL(query);
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion10 ");
        }
    }

    private static void upgradeToVersion12(SQLiteDatabase db) {
        try {
            // add missing columns
            List<String> columns = new ArrayList<>();
            columns.add(ChildDBConstants.KEY.RELATIONAL_ID);
            DatabaseMigrationUtils.addFieldsToFTSTable(db, CoreChwApplication.createCommonFtsObject(), CoreConstants.TABLE_NAME.FAMILY_MEMBER, columns);

            // add missing columns
            List<String> child_columns = new ArrayList<>();
            child_columns.add(DBConstants.KEY.DOB);
            child_columns.add(DBConstants.KEY.DATE_REMOVED);
            DatabaseMigrationUtils.addFieldsToFTSTable(db, CoreChwApplication.createCommonFtsObject(), CoreConstants.TABLE_NAME.CHILD, child_columns);

        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion12 ");
        }
    }

    private static void upgradeToVersion13(SQLiteDatabase db) {
        try {
            // delete possible duplication
            db.execSQL(RepositoryUtils.ADD_MISSING_REPORTING_COLUMN);
        } catch (Exception e) {
            Timber.e(e);
        }
    }

    private static boolean checkIfAppUpdated() {
        String savedAppVersion = ReportingLibrary.getInstance().getContext().allSharedPreferences().getPreference(appVersionCodePref);
        if (savedAppVersion.isEmpty()) {
            return true;
        } else {
            int savedVersion = Integer.parseInt(savedAppVersion);
            return (VERSION_CODE > savedVersion);
        }
    }

    private static void upgradeToVersion14(SQLiteDatabase db) {
        try {
            StockUsageReportRepository.createTable(db);
        } catch (Exception e) {
            Timber.e(e);
        }
    }

    private static void upgradeToVersion15(SQLiteDatabase db) {
        try {
            String indicatorsConfigFile = "config/indicator-definitions.yml";
            String indicatorDataInitialisedPref = "INDICATOR_DATA_INITIALISED";
            ReportingLibrary reportingLibraryInstance = ReportingLibrary.getInstance();

            boolean indicatorDataInitialised = Boolean.parseBoolean(reportingLibraryInstance.getContext().allSharedPreferences().getPreference(indicatorDataInitialisedPref));
            boolean isUpdated = checkIfAppUpdated();
            if (!indicatorDataInitialised || isUpdated) {
                reportingLibraryInstance.readConfigFile(indicatorsConfigFile, db);
                reportingLibraryInstance.initIndicatorData(indicatorsConfigFile, db); // This will persist the data in the DB
                reportingLibraryInstance.getContext().allSharedPreferences().savePreference(indicatorDataInitialisedPref, "true");
                reportingLibraryInstance.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
            }

            for (String query : RepositoryUtilsFlv.UPGRADE_V15) {
                db.execSQL(query);
            }
        } catch (Exception e) {
            Timber.e(e);
        }
    }

    private static void upgradeToVersion16(SQLiteDatabase db) {
        try {
            db.execSQL(RepositoryUtils.FAMILY_MEMBER_ADD_REASON_FOR_REGISTRATION);
        } catch (Exception e) {
            Timber.e(e);
        }
    }

    private static void upgradeToVersion17(SQLiteDatabase db) {
        try {
            RepositoryUtils.addDetailsColumnToFamilySearchTable(db);
            String addMissingColumnsQuery = "ALTER TABLE ec_family_member\n" +
                    "    ADD COLUMN has_primary_caregiver VARCHAR;\n" +
                    "ALTER TABLE ec_family_member\n" +
                    "    ADD COLUMN primary_caregiver_name VARCHAR;";
            db.execSQL(addMissingColumnsQuery);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion17 ");
        }
    }

    private static void upgradeToVersion18(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_not_yet_done_referral", "ec_family_planning", "ec_sick_child_followup", "ec_malaria_followup_hf", "ec_pnc_danger_signs_outcome", "ec_anc_danger_signs_outcome", "ec_referral", "ec_family_planning_update")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion18");
        }
    }

    private static void upgradeToVersion19(SQLiteDatabase db) {
        try {
            RepositoryUtils.addDetailsColumnToFamilySearchTable(db);
            String addMissingColumnsQuery = "ALTER TABLE ec_family_member\n" +
                    " ADD COLUMN primary_caregiver_name VARCHAR;\n";
            db.execSQL(addMissingColumnsQuery);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion19");
        }
    }

    private static void upgradeToVersion20(SQLiteDatabase db) {
        try {
            db.execSQL(RepositoryUtils.EC_REFERRAL_ADD_FP_METHOD_COLUMN);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion20");
        }
    }

    private static void upgradeToVersion21(SQLiteDatabase db) {
        try {
            db.execSQL("ALTER TABLE ec_family ADD COLUMN event_date VARCHAR; ");
            // add missing columns
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion21 ");
        }

        try {
            db.execSQL("UPDATE ec_family SET event_date = (select min(eventDate) from event where event.baseEntityId = ec_family.base_entity_id and event.eventType = 'Family Registration') where event_date is null;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion21 ");
        }

    }

    private static void upgradeToVersion22(SQLiteDatabase db) {
        try {
            List<String> columns = new ArrayList<>();
            columns.add(DBConstants.KEY.VILLAGE_TOWN);
            columns.add(ChwDBConstants.NEAREST_HEALTH_FACILITY);
            DatabaseMigrationUtils.addFieldsToFTSTable(db, CoreChwApplication.createCommonFtsObject(), CoreConstants.TABLE_NAME.FAMILY, columns);

        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion22 ");
        }
    }

    private static void upgradeToVersion23(SQLiteDatabase db) {
        try {
            db.execSQL(VisitRepository.ADD_VISIT_GROUP_COLUMN);
            db.execSQL("ALTER TABLE ec_anc_register ADD COLUMN delivery_kit VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion23");
        }
    }


    private static void upgradeToVersion24(SQLiteDatabase db) {
        // setup reporting
        ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
        String motherChampionIndicatorsConfigFile = "config/mother_champion-reporting-indicator-definitions.yml";
        for (String configFile : Collections.unmodifiableList(
                Arrays.asList(motherChampionIndicatorsConfigFile))) {
            reportingLibrary.readConfigFile(configFile, db);
        }

        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_hiv_register", "ec_hiv_community_followup", "ec_hiv_community_feedback", "ec_tb_register", "ec_tb_community_followup", "ec_tb_community_feedback", "ec_hiv_outcome", "ec_tb_outcome", "ec_hiv_index", "ec_hiv_index_contact_community_followup")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion24");
        }
    }

    private static void upgradeToVersion25(SQLiteDatabase db) {
        try {
            // add missing columns
            db.execSQL("ALTER TABLE ec_cdp_orders ADD COLUMN receiving_order_facility TEXT NULL;");
            db.execSQL("ALTER TABLE ec_cdp_stock_log ADD COLUMN other_issuing_organization TEXT NULL;");
            db.execSQL("ALTER TABLE ec_cdp_stock_log ADD COLUMN condom_brand TEXT NULL;");

        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion25");
        }
    }

    private static void upgradeToVersion26(SQLiteDatabase db) {
        try {
            // add missing columns
            db.execSQL("ALTER TABLE ec_kvp_prep_followup ADD COLUMN kits_distributed TEXT NULL;");

        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion26");
        }

        // setup reporting
        ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
        String iccmClientReportIndicatorConfigFile = "config/iccm-monthly-report.yml";
        String iccmDispensingSummaryReportIndicatorConfigFile = "config/iccm-dispensing-monthly-report.yml";
        for (String configFile : Collections.unmodifiableList(Arrays.asList(iccmClientReportIndicatorConfigFile, iccmDispensingSummaryReportIndicatorConfigFile))) {
            reportingLibrary.readConfigFile(configFile, db);
        }

        try {
            DatabaseMigrationUtils.createAddedECTables(db, new HashSet<>(Arrays.asList("ec_iccm_enrollment", "ec_iccm_service", "ec_cdp_outlet_stock_count")), ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion26");
        }
    }

    private static void upgradeToVersion27(SQLiteDatabase db) {
        try {

            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_sbc_register", "ec_sbc_visit", "ec_sbc_monthly_social_media_report")),
                    ChwApplication.createCommonFtsObject());

            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String indicatorDataInitialisedPref = "INDICATOR_DATA_INITIALISED";

            String sbcIndicatorsConfigFile = "config/sbc-monthly-report.yml";
            for (String configFile : Collections.singletonList(sbcIndicatorsConfigFile)) {
                reportingLibrary.readConfigFile(configFile, db);
            }

            reportingLibrary.initIndicatorData(sbcIndicatorsConfigFile, db); // This will persist the data in the DB
            reportingLibrary.getContext().allSharedPreferences().savePreference(indicatorDataInitialisedPref, "true");
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));

        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion27");
        }
    }

    private static void upgradeToVersion28(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_cecap_register", "ec_cecap_visit", "ec_asrh_register", "ec_asrh_follow_up_visit", "ec_cecap_mobilization_session")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion28");
        }

        try {
            String addMissingColumnsQuery = "ALTER TABLE ec_kvp_prep_followup ADD COLUMN sbcc_services_offered VARCHAR; " +
                    " ALTER TABLE ec_kvp_prep_followup ADD COLUMN number_of_male_condoms_issued VARCHAR;" +
                    " ALTER TABLE ec_kvp_prep_followup ADD COLUMN number_of_female_condoms_issued VARCHAR;" +
                    " ALTER TABLE ec_kvp_prep_followup ADD COLUMN number_of_iec_distributed VARCHAR;" +
                    " ALTER TABLE ec_kvp_prep_followup ADD COLUMN number_of_coupons_distributed_for_social_network VARCHAR;" +
                    " ALTER TABLE ec_kvp_prep_followup ADD COLUMN referral_to_structural_services VARCHAR;";
            db.execSQL(addMissingColumnsQuery);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion28");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();

            String asrhIndicatorsConfigFile = "config/asrh-monthly-report.yml";
            String asrhOtherMonthlyReportsIndicatorsConfigFile = "config/asrh-other-monthly-report.yml";
            String cecapIndicatorsConfigFile = "config/cecap-monthly-report.yml";
            String cecapOtherMonthlyReportsIndicatorsConfigFile = "config/cecap-other-monthly-report.yml";
            String kvpIndicatorsConfigFile = "config/kvp-monthly-report.yml";
            String aypOutSchoolIndicatorsConfigFile = "config/ayp-out-school-monthly-report.yml";
            for (String configFile : Collections.unmodifiableList(Arrays.asList(asrhIndicatorsConfigFile, asrhOtherMonthlyReportsIndicatorsConfigFile, cecapIndicatorsConfigFile, cecapOtherMonthlyReportsIndicatorsConfigFile, kvpIndicatorsConfigFile, aypOutSchoolIndicatorsConfigFile))) {
                reportingLibrary.readConfigFile(configFile, db);
            }
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion28");
        }
    }


    private static void upgradeToVersion29(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_hps_client_register", "ec_hps_household_register", "ec_hps_client_services", "ec_hps_household_services", "ec_hps_mobilization", "ec_hps_death_register", "ec_hps_annual_census_register")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion29");
        }

        try {
            String addMissingColumnsQuery = "ALTER TABLE ec_family_member ADD COLUMN occupation VARCHAR; "+
                    " ALTER TABLE ec_kvp_prep_followup ADD COLUMN kvp_visit_date VARCHAR;";

            db.execSQL(addMissingColumnsQuery);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion29");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String hpsIndicatorsConfigFile = "config/hps-monthly-report.yml";
            String hpsAnnualIndicatorsConfigFile = "config/hps-annual-report.yml";
            for (String configFile : Collections.unmodifiableList(Arrays.asList(hpsIndicatorsConfigFile, hpsAnnualIndicatorsConfigFile))) {
                reportingLibrary.readConfigFile(configFile, db);
            }
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion29");
        }
    }


    private static void upgradeToVersion30(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_ayp_in_school_enrollment", "ec_ayp_in_school_group_details", "ec_ayp_parental_enrollment", "ec_ayp_out_school_enrollment", "ec_ayp_out_school_group_details",
                            "ec_ayp_in_school_group_members", "ec_ayp_out_school_group_members", "ec_ayp_out_school_client_followup_visits", "ec_ayp_out_school_group_followup_visits")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion30");
        }
    }

    private static void upgradeToVersion31(SQLiteDatabase db) {
        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            List<String> configFiles = Arrays.asList(
                    "config/ayp-in-school-monthly-report.yml",
                    "config/ayp-parental-monthly-report.yml"
            );
            for (String configFile : configFiles) {
                reportingLibrary.readConfigFile(configFile, db);
            }
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion31");
        }
    }

    private static void upgradeToVersion32(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Collections.singletonList("ec_ayp_parenting_services_parental_group_exit")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion32-create-tables");
        }

        try {
            String migrationQuery = "INSERT INTO ec_ayp_parenting_services_parental_group_exit (\n" +
                    "event_id, form_submission_id, base_entity_id, event_type, event_date, provider_id, location_id, entity_type, last_interacted_with,\n" +
                    "region, council, cso, ward, village, group_name, age_group, date_group_formation, current_members, members_in_assessment, dropouts,\n" +
                    "mentor, chairperson, chair_phone, date_assessment, duration_assessment, q1_completed_6months, q2_basic_services, q3_constitution,\n" +
                    "q4_registered, q5_rules_familiar, q6_leadership_training, q7_elections, q8_saving, q9_records, q10_financial_mgmt, q11_grants,\n" +
                    "q12_repayments, q13_dividends, q14_investments, q15_business_plan, q16_health_services, q17_hiv_protection, q18_sti_protection,\n" +
                    "q19_understand_abuse, q20_report_abuse, total_score, score_category)\n" +
                    "SELECT event_id, form_submission_id, base_entity_id, event_type, event_date, provider_id, location_id, entity_type, last_interacted_with,\n" +
                    "region, council, cso, ward, village, group_name, age_group, date_group_formation, current_members, members_in_assessment, dropouts,\n" +
                    "mentor, chairperson, chair_phone, date_assessment, duration_assessment, q1_completed_6months, q2_basic_services, q3_constitution,\n" +
                    "q4_registered, q5_rules_familiar, q6_leadership_training, q7_elections, q8_saving, q9_records, q10_financial_mgmt, q11_grants,\n" +
                    "q12_repayments, q13_dividends, q14_investments, q15_business_plan, q16_health_services, q17_hiv_protection, q18_sti_protection,\n" +
                    "q19_understand_abuse, q20_report_abuse, total_score, score_category\n" +
                    "FROM ec_ayp_parental_services\n" +
                    "WHERE lower(event_type) = 'parents and guardians’ group exit assessment tool'";
            db.execSQL(migrationQuery);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion32-migrate-data");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/ayp-parental-monthly-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion32-config");
        }
    }

    private static void upgradeToVersion33(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList(
                            "ec_tbleprosy_register",
                            "ec_tbleprosy_mobilization",
                            "ec_tbleprosy_screening",
                            "ec_tbleprosy_contacts",
                            "ec_tbleprosy_observation_results",
                            "ec_tbleprosy_followup_visit",
                            "ec_tbleprosy_visit",
                            "ec_tbleprosy_contact_visit")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion33-create-tables");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String tbLeprosyConfigFile = "config/tbleprosy-monthly-report.yml";
            reportingLibrary.readConfigFile(tbLeprosyConfigFile, db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion33-config");
        }
    }

    private static void upgradeToVersion34(SQLiteDatabase db) {
        try {
            String addMissingColumnsQuery = "ALTER TABLE location ADD COLUMN status VARCHAR;";
            db.execSQL(addMissingColumnsQuery);


            db.execSQL("ALTER TABLE ec_hps_death_register ADD COLUMN age VARCHAR;");
            db.execSQL("ALTER TABLE ec_kvp_prep_followup ADD COLUMN hiv_test_conducted VARCHAR;");
            db.execSQL("ALTER TABLE ec_kvp_prep_followup ADD COLUMN hiv_test_location VARCHAR;");
            db.execSQL("ALTER TABLE ec_kvp_prep_followup ADD COLUMN client_hiv_status VARCHAR;");
            db.execSQL("ALTER TABLE ec_kvp_prep_followup ADD COLUMN ctc_number VARCHAR;");
            db.execSQL("ALTER TABLE ec_kvp_prep_followup ADD COLUMN next_visit_date VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion34");
        }

        try {
            String addMissingColumnsQuery = "ALTER TABLE ec_hivst_results ADD COLUMN source_form_submission_id VARCHAR;";
            db.execSQL(addMissingColumnsQuery);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion34");
        }
    }

    private static void upgradeToVersion35(SQLiteDatabase db) {
        String firstQuarterColumn = "number_of_committee_members_attended_first_quarter";
        String legacyFirstQuarterColumn = firstQuarterColumn.replace("first", "f" + "isrt");

        try {
            db.execSQL("ALTER TABLE ec_hps_annual_census_register ADD COLUMN " + firstQuarterColumn + " VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion35-add-column");
        }

        try {
            db.execSQL("UPDATE ec_hps_annual_census_register " +
                    "SET " + firstQuarterColumn + " = " + legacyFirstQuarterColumn + " " +
                    "WHERE (" + firstQuarterColumn + " IS NULL OR " + firstQuarterColumn + " = '') " +
                    "AND " + legacyFirstQuarterColumn + " IS NOT NULL " +
                    "AND " + legacyFirstQuarterColumn + " != '';");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion35-migrate-data");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/hps-annual-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion35-config");
        }
    }

    private static void upgradeToVersion36(SQLiteDatabase db) {
        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/hps-annual-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion36-config");
        }
    }

    // Reload the monthly HPS report config after fixing household totals.
    private static void upgradeToVersion37(SQLiteDatabase db) {
        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/hps-monthly-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion37-config");
        }
    }

    private static void upgradeToVersion38(SQLiteDatabase db) {

        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_harm_reduction_safety_box_collection", "ec_harm_reduction_sober_house_enrollment")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion38");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String harmReductionIndicatorsConfigFile = "config/harm-reduction-monthly-report.yml";
            reportingLibrary.readConfigFile(harmReductionIndicatorsConfigFile, db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(BuildConfig.VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion38");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String soberHouseIndicatorsConfigFile = "config/harm-reduction-sober-house-monthly-report.yml";
            reportingLibrary.readConfigFile(soberHouseIndicatorsConfigFile, db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(BuildConfig.VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion38");
        }

        try {
            db.execSQL("ALTER TABLE ec_close_referral ADD COLUMN outcomes VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion38-add-column");
        }

        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Collections.singletonList("ec_facility_to_community_linkage")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion38-create-table");
        }
    }

    private static void upgradeToVersion39(SQLiteDatabase db) {
        try {
            if (!columnExists(db, "ec_harm_reduction_sober_house_enrollment", "uic_id")) {
                db.execSQL("ALTER TABLE ec_harm_reduction_sober_house_enrollment ADD COLUMN uic_id VARCHAR;");
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion39-add-sober-house-uic-id");
        }

        // setup ecd reporting
        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/ecd-monthly-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion39");
        }

        try {
            DatabaseMigrationUtils.createAddedECTables(db, new HashSet<>(Collections.singletonList("ec_ecd_activities")), ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion39");
        }
    }

    private static boolean columnExists(SQLiteDatabase db, String tableName, String columnName) {
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("PRAGMA table_info(" + tableName + ")", null);
            while (cursor != null && cursor.moveToNext()) {
                int nameIndex = cursor.getColumnIndex("name");
                if (nameIndex >= 0 && columnName.equalsIgnoreCase(cursor.getString(nameIndex))) {
                    return true;
                }
            }
        } catch (Exception e) {
            Timber.e(e, "columnExists");
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return false;
    }


    private static void upgradeToVersion40(SQLiteDatabase db) {
        try {
            db.execSQL("ALTER TABLE ec_hps_client_services ADD COLUMN malaria_drugs_treatment VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion40");
        }
    }

    private static void upgradeToVersion41(SQLiteDatabase db) {
        String[] newAttendanceColumns = {
                "number_of_committee_members_attended_second_quarter",
                "number_of_committee_members_attended_third_quarter",
                "number_of_committee_members_attended_fourth_quarter"
        };
        String[] attendanceColumnsToBackfill = {
                "number_of_committee_members_attended_first_quarter",
                "number_of_committee_members_attended_second_quarter",
                "number_of_committee_members_attended_third_quarter",
                "number_of_committee_members_attended_fourth_quarter"
        };

        for (String column : newAttendanceColumns) {
            try {
                db.execSQL("ALTER TABLE ec_hps_annual_census_register ADD COLUMN " + column + " VARCHAR;");
            } catch (Exception e) {
                Timber.e(e, "upgradeToVersion41-add-" + column);
            }
        }

        backfillAnnualCensusQuarterAttendance(db, attendanceColumnsToBackfill);

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/hps-annual-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion41-config");
        }
    }

    private static void backfillAnnualCensusQuarterAttendance(SQLiteDatabase db, String[] attendanceColumns) {
        Cursor cursor = null;
        try {
            String[] selectionArgs = new String[attendanceColumns.length + 1];
            selectionArgs[0] = "HPS Annual Census";

            StringBuilder inClause = new StringBuilder();
            for (int i = 0; i < attendanceColumns.length; i++) {
                selectionArgs[i + 1] = attendanceColumns[i];
                if (i > 0) {
                    inClause.append(", ");
                }
                inClause.append("?");
            }

            cursor = db.rawQuery(
                    "SELECT v.base_entity_id, vd.visit_key, " +
                            "COALESCE(NULLIF(vd.human_readable_details, ''), NULLIF(vd.details, ''), '') AS value " +
                            "FROM visits v " +
                            "INNER JOIN visit_details vd ON vd.visit_id = v.visit_id " +
                            "WHERE v.visit_type = ? AND vd.visit_key IN (" + inClause + ")",
                    selectionArgs
            );

            while (cursor.moveToNext()) {
                String baseEntityId = cursor.getString(cursor.getColumnIndex("base_entity_id"));
                String visitKey = cursor.getString(cursor.getColumnIndex("visit_key"));
                String value = cursor.getString(cursor.getColumnIndex("value"));

                if (baseEntityId == null || visitKey == null || value == null || value.trim().isEmpty()) {
                    continue;
                }

                db.execSQL(
                        "UPDATE ec_hps_annual_census_register " +
                                "SET " + visitKey + " = ? " +
                                "WHERE base_entity_id = ? " +
                                "AND (" + visitKey + " IS NULL OR " + visitKey + " = '')",
                        new Object[]{value.trim(), baseEntityId}
                );
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion41-backfill");
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private static void upgradeToVersion42(SQLiteDatabase db) {
        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList("ec_harm_reduction_risk_assessment","ec_harm_reduction_followup_visit","ec_harm_reduction_safety_box_collection", "ec_harm_reduction_sober_house_enrollment","ec_harm_reduction_sober_house_services")),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion42");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String harmReductionIndicatorsConfigFile = "config/harm-reduction-monthly-report.yml";
            reportingLibrary.readConfigFile(harmReductionIndicatorsConfigFile, db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(BuildConfig.VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion42");
        }

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            String soberHouseIndicatorsConfigFile = "config/harm-reduction-sober-house-monthly-report.yml";
            reportingLibrary.readConfigFile(soberHouseIndicatorsConfigFile, db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(BuildConfig.VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion42");
        }
    }

    private static void upgradeToVersion43(SQLiteDatabase db) {
        try {
            db.execSQL("ALTER TABLE ec_family_member ADD COLUMN caregiver_relationship VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion43-add-caregiver-relationship");
        }

        try {
            DatabaseMigrationUtils.createAddedECTables(db,
                    new HashSet<>(Arrays.asList(Constants.TABLES.NCD_ENROLLMENT,
                            Constants.TABLES.DIABETES_HYPERTENSION_FOLLOWUP,
                            Constants.TABLES.DIABETES_HYPERTENSION_CONFIRMATION,
                            org.smartregister.chw.util.Constants.TableName.NCD_CASE_MANAGEMENT_FOLLOWUP)
                    ),
                    ChwApplication.createCommonFtsObject());
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion43");
        }
    }

    private static void upgradeToVersion44(SQLiteDatabase db) {
        try {
            if (!columnExists(db, org.smartregister.chw.util.Constants.TableName.NCD_CASE_MANAGEMENT_FOLLOWUP,
                    "medication_side_effects")) {
                db.execSQL("ALTER TABLE ec_ncd_case_management_followup ADD COLUMN medication_side_effects VARCHAR;");
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion44-add-medication-side-effects");
        }

        try {
            db.execSQL(RepositoryUtils.EC_REFERRAL_ADD_IS_EMERGENCY_COLUMN);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion44");
        }
    }

    /**
     * Adds the caregiver_relationship column captured at client registration so it
     * can be pulled to pre-populate referral forms. Idempotent: the ALTER fails
     * harmlessly if the column was already added on the merging-apks-ncd line
     * (where it ships as part of upgradeToVersion43).
     */
    private static void upgradeToVersion45(SQLiteDatabase db) {
        try {
            db.execSQL("ALTER TABLE ec_family_member ADD COLUMN caregiver_relationship VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion45-add-caregiver-relationship");
        }

        try {
            db.execSQL("ALTER TABLE ec_referral ADD COLUMN is_emergency_case VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion45-add-is_emergency_case");
        }
    }

    private static void upgradeToVersion46(SQLiteDatabase db) {
        addColumnIfMissing(db, "ec_kvp_prep_register", "hiv_status");
        addColumnIfMissing(db, "ec_kvp_prep_register", "ctc_number");
        addColumnIfMissing(db, "ec_kvp_prep_register", "hiv_positive");

        addColumnIfMissing(db, "ec_kvp_prep_followup", "hiv_positive");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "hiv_tested_within_last_3_months");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "hiv_result_recent");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "ctc_number_a");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "on_prep");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_facility_a");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "linked_to_prep_recent");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "referred_for_hiv_test");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "tested_for_hiv");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "testing_location");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "facility_name");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "test_date");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "hiv_result");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "ctc_number_b");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_follow_up");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_facility_b");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "linked_to_prep");
    }

    private static void upgradeToVersion48(SQLiteDatabase db) {
        String tableName = "ec_harm_reduction_sober_house_services";
        addColumnIfMissing(db, tableName, "screening_tests_done");
        addColumnIfMissing(db, tableName, "other_conditions_specify");
        addColumnIfMissing(db, tableName, "mental_health_result");
        addColumnIfMissing(db, tableName, "mental_health_treatment_after_screening");
        addColumnIfMissing(db, tableName, "diabetes_result");
        addColumnIfMissing(db, tableName, "diabetes_treatment_after_screening");
        addColumnIfMissing(db, tableName, "other_conditions_result");
        addColumnIfMissing(db, tableName, "other_conditions_treatment_after_screening");
    }

    private static void upgradeToVersion49(SQLiteDatabase db) {
        String tableName = "ec_ayp_out_school_client_followup_visits";
        addColumnIfMissing(db, tableName, "hiv_positive");
        addColumnIfMissing(db, tableName, "client_hiv_status");
        addColumnIfMissing(db, tableName, "ctc_number");
        addColumnIfMissing(db, tableName, "hiv_tested_within_last_3_months");
        addColumnIfMissing(db, tableName, "hiv_result_recent");
        addColumnIfMissing(db, tableName, "ctc_number_a");
        addColumnIfMissing(db, tableName, "on_prep");
        addColumnIfMissing(db, tableName, "prep_facility_a");
        addColumnIfMissing(db, tableName, "linked_to_prep_recent");
        addColumnIfMissing(db, tableName, "tested_for_hiv");
        addColumnIfMissing(db, tableName, "testing_location");
        addColumnIfMissing(db, tableName, "facility_name");
        addColumnIfMissing(db, tableName, "test_date");
        addColumnIfMissing(db, tableName, "hiv_result");
        addColumnIfMissing(db, tableName, "ctc_number_b");
        addColumnIfMissing(db, tableName, "prep_follow_up");
        addColumnIfMissing(db, tableName, "prep_facility_b");
        addColumnIfMissing(db, tableName, "linked_to_prep");
    }

    private static void upgradeToVersion50(SQLiteDatabase db) {
        try {
            createMotherMentorTables(db);
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion50");
        }
        try {
            db.execSQL("ALTER TABLE ec_mothermentor_contacts ADD COLUMN "
                    + DBConstants.KEY.SCREENING_STATUS + " VARCHAR;");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion50-add-contact-screening-status");
        }
    }

    private static void createMotherMentorTables(SQLiteDatabase db) {
        DatabaseMigrationUtils.createAddedECTables(db,
                new HashSet<>(Arrays.asList(
                        "ec_mothermentor_enrollment",
                        "ec_mothermentor_contacts",
                        "ec_mothermentor_observation_results",
                        "ec_mothermentor_followup_visit",
                        "ec_mothermentor_visit",
                        "ec_mothermentor_contact_visit",
                        "ec_mothermentor_mobilization",
                        "ec_mothermentor_enroll_it",
                        "ec_mothermentor_enroll_partner",
                        "ec_mothermentor_enroll_child_eid")),
                ChwApplication.createCommonFtsObject());
        org.smartregister.chw.mothermentor.repository.MotherMentorMotherDeliveryRepository.upgrade(db);
        org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository.upgrade(db);
        org.smartregister.chw.mothermentor.repository.MotherMentorMotherClosureRepository.upgrade(db);
        org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository.upgrade(db);
    }

    private static void upgradeToVersion51(SQLiteDatabase db) {
        String tableName = "ec_mothermentor_followup_visit";
        for (String column : Arrays.asList(
                DBConstants.KEY.FOLLOW_UP_CATEGORY,
                DBConstants.KEY.FOLLOW_UP_STATUS,
                DBConstants.KEY.SERVICE_INTERRUPTION_REASON,
                DBConstants.KEY.SERVICE_INTERRUPTION_REASON_OTHER,
                DBConstants.KEY.EXPECTED_FACILITY_VISIT_DATE,
                DBConstants.KEY.RETURNED_TO_FACILITY,
                DBConstants.KEY.FACILITY_RETURN_DATE,
                DBConstants.KEY.PARTNER_NON_ATTENDANCE_REASON,
                DBConstants.KEY.PARTNER_NON_ATTENDANCE_REASON_OTHER,
                DBConstants.KEY.PARTNER_EXPECTED_FACILITY_VISIT_DATE,
                DBConstants.KEY.PARTNER_ARRIVED_AT_FACILITY,
                DBConstants.KEY.PARTNER_FACILITY_ARRIVAL_DATE,
                DBConstants.KEY.COMMENTS)) {
            addColumnIfMissing(db, tableName, column);
        }
    }

    private static void upgradeToVersion52(SQLiteDatabase db) {
        for (String column : Arrays.asList(
                DBConstants.KEY.CHILD_EID_TEST_TYPE,
                DBConstants.KEY.CHILD_EID_NON_ATTENDANCE_REASON,
                DBConstants.KEY.CHILD_EID_NON_ATTENDANCE_REASON_OTHER,
                DBConstants.KEY.CHILD_EID_EXPECTED_FACILITY_VISIT_DATE,
                DBConstants.KEY.CHILD_EID_ARRIVED_AT_FACILITY,
                DBConstants.KEY.CHILD_EID_FACILITY_ARRIVAL_DATE)) {
            addColumnIfMissing(db, "ec_mothermentor_followup_visit", column);
        }
    }

    private static void upgradeToVersion53(SQLiteDatabase db) {
        MotherMentorReportingRepository.ensureMobilizationColumns(db);
    }

    /**
     * Reconcile the development and Mother Mentor version-50 migrations. Both branches
     * used version 50, so devices already at versions 50-53 need the combined schema.
     */
    private static void upgradeToVersion54(SQLiteDatabase db) {
        createMotherMentorTables(db);
        DatabaseMigrationUtils.createAddedECTables(
                db,
                new HashSet<>(Arrays.asList(
                        "ec_mothermentor_household_enrolment",
                        "ec_referral_followup",
                        "ec_kvp_prep_followup")),
                ChwApplication.createCommonFtsObject());
        addColumnIfMissing(db, "ec_mothermentor_contacts", DBConstants.KEY.SCREENING_STATUS);
        upgradeToVersion51(db);
        upgradeToVersion52(db);
        upgradeToVersion53(db);

        addColumnIfMissing(db, "ec_kvp_prep_followup", "branch_a_test_date");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "branch_b_test_date");
        for (String column : Arrays.asList(
                "referral_task_id",
                "client_attended_referral",
                "reason_not_attended",
                "attended_assigned_facility",
                "reason_different_facility",
                "facility_attended",
                "services_received",
                "client_condition",
                "client_satisfied")) {
            addColumnIfMissing(db, "ec_referral_followup", column);
        }
    }

    private static void upgradeToVersion60(SQLiteDatabase db) {
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_type_a");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_type_b");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_type");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "prep_facility");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "currently_on_prep");
        addColumnIfMissing(db, "ec_kvp_prep_followup", "linked_to_prep_services");

        // Backfill reporting columns while preserving the originally captured branch answers.
        String eligible = "LOWER(COALESCE(hiv_positive, '')) != 'true' "
                + "AND LOWER(COALESCE(client_hiv_status, '')) != 'positive' ";
        String branchA = eligible
                + "AND LOWER(COALESCE(hiv_tested_within_last_3_months, '')) = 'yes' "
                + "AND LOWER(COALESCE(hiv_result_recent, '')) = 'negative' ";
        String branchB = eligible
                + "AND LOWER(COALESCE(hiv_tested_within_last_3_months, '')) = 'no' "
                + "AND LOWER(COALESCE(referred_for_hiv_test, '')) = 'yes' "
                + "AND LOWER(COALESCE(tested_for_hiv, '')) = 'yes' "
                + "AND LOWER(COALESCE(hiv_result, '')) = 'negative' ";
        String usingPrepA = branchA + "AND LOWER(COALESCE(on_prep, '')) = 'yes' ";
        String usingPrepB = branchB + "AND LOWER(COALESCE(prep_follow_up, '')) = 'yes' ";
        try {
            db.execSQL("UPDATE ec_kvp_prep_followup SET "
                    + "prep_type = CASE WHEN " + usingPrepA + "THEN COALESCE(prep_type_a, '') "
                    + "WHEN " + usingPrepB + "THEN COALESCE(prep_type_b, '') ELSE '' END, "
                    + "prep_facility = CASE WHEN " + usingPrepA + "THEN COALESCE(prep_facility_a, '') "
                    + "WHEN " + usingPrepB + "THEN COALESCE(prep_facility_b, '') ELSE '' END, "
                    + "currently_on_prep = CASE WHEN " + branchA + "THEN COALESCE(on_prep, '') "
                    + "WHEN " + branchB + "THEN COALESCE(prep_follow_up, '') ELSE '' END, "
                    + "linked_to_prep_services = CASE WHEN " + branchA
                    + "AND LOWER(COALESCE(on_prep, '')) = 'no' THEN COALESCE(linked_to_prep_recent, '') "
                    + "WHEN " + branchB
                    + "AND LOWER(COALESCE(prep_follow_up, '')) = 'no' THEN COALESCE(linked_to_prep, '') ELSE '' END");
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion60-prep-reporting");
        }
    }

    private static void addColumnIfMissing(SQLiteDatabase db, String tableName, String columnName) {
        try {
            if (!columnExists(db, tableName, columnName)) {
                db.execSQL("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " VARCHAR;");
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion46-add-" + tableName + "-" + columnName);
        }
    }


    private static void upgradeToVersion47(SQLiteDatabase db) {
        addHarmReductionFollowupVisitColumn(db, "linkage_to_other_services_provided");
        addHarmReductionFollowupVisitColumn(db, "linkage_to_other_services");
        addHarmReductionFollowupVisitColumn(db, "linkage_to_other_services_specify");
        addColumnIfMissing(db, "ec_harm_reduction_risk_assessment", "nickname");

        try {
            ReportingLibrary reportingLibrary = ReportingLibrary.getInstance();
            reportingLibrary.readConfigFile("config/harm-reduction-monthly-report.yml", db);
            reportingLibrary.getContext().allSharedPreferences().savePreference(appVersionCodePref, String.valueOf(BuildConfig.VERSION_CODE));
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion47-config");
        }
    }

    private static void addHarmReductionFollowupVisitColumn(SQLiteDatabase db, String columnName) {
        try {
            if (!columnExists(db, "ec_harm_reduction_followup_visit", columnName)) {
                db.execSQL("ALTER TABLE ec_harm_reduction_followup_visit ADD COLUMN " + columnName + " VARCHAR;");
            }
        } catch (Exception e) {
            Timber.e(e, "upgradeToVersion47-add-" + columnName);
        }
    }

}
