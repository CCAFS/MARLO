-- CHG-SPECSECT-001 (T02): seeds the 12 sections of the Specificities tab and assigns each existing specificity
-- key to its section, reproducing the grouping that specificity-metadata.json defined at 32ecfac691.
-- * Section names are the English labels marloParameters.area.<code> shown before this change (global.properties).
-- * Keys come from the JSON area of each key; a key absent from a database (a fork, a clean schema) matches no row.
--
-- DML only. Safe in every environment: no id of any table is assumed, the INSERTs are guarded by NOT EXISTS on the
-- section code and the UPDATEs by section_id IS NULL, so a second run changes 0 rows and a curated assignment
-- (made later from the admin screen) is never overwritten.

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'projects' AS code, 'Projects' AS name, 1 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'deliverables' AS code, 'Deliverables' AS name, 2 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'innovations' AS code, 'Innovations' AS name, 3 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'oicrs' AS code, 'OICRs' AS name, 4 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'fundingSources' AS code, 'Funding sources' AS name, 5 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'impactPathway' AS code, 'Impact pathway' AS name, 6 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'feedback' AS code, 'Feedback' AS name, 7 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'home' AS code, 'Home' AS name, 8 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'login' AS code, 'Login' AS name, 9 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'emails' AS code, 'Emails' AS name, 10 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'reports' AS code, 'Reports' AS name, 11 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

INSERT INTO parameter_sections (code, name, sort_order)
SELECT v.code, v.name, v.sort_order
FROM (SELECT 'system' AS code, 'System' AS name, 12 AS sort_order) v
WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'projects'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'crp_activities_module',
  'crp_budget_gender',
  'crp_contact_point_edit_project',
  'crp_enable_budget_execution',
  'crp_lessons_active',
  'crp_leverages_module',
  'crp_location_csv_activities',
  'crp_lp6_active',
  'crp_managing_partners_contact_persons',
  'crp_multiple_coa',
  'crp_next_users',
  'crp_nonPPAPartner_resp_required',
  'crp_other_locations',
  'crp_partners_office',
  'crp_ppa_enable_project_description',
  'crp_project_budget_zero',
  'crp_project_page',
  'crp_show_project_outcome_communications',
  'crp_view_highlights',
  'journal_articles_indicator_popup_active',
  'partner_requests_to_clarisa',
  'previous_project_id_field_active',
  'project_activity_creation_active',
  'project_website_year_value',
  'show_contribution_performance_indicator_deprecated_tab_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'deliverables'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'crp_custom_gender',
  'crp_deliverable_intellectual_asset',
  'crp_has_disemination',
  'crp_has_specific_management_deliverable_type',
  'crp_one_gender',
  'deliverable_completed_in_previous_phases_active',
  'deliverable_melia_module_active',
  'deliverable_participants_general_info_active',
  'deliverable_shared_clusters_trainees_active',
  'duplicated_deliverables_functionality_active',
  'handle_wos_service_active',
  'notify_deliverable_status_change',
  'shfrm_contribution_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'innovations'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'innovation_alliance_alignment_active',
  'innovation_co_developing_institutions_active',
  'innovation_cross_cutting_alignment_active',
  'innovation_link_to_other_reported_in_prms_active',
  'innovation_section_active',
  'innovation_value_chains_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'oicrs'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'oicr_alliance_alignment_active',
  'oicr_cross_cutting_alignment_active',
  'oicr_score_field_active',
  'oicr_tag_field_manual_manage_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'fundingSources'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'crp_division_fs',
  'crp_email_funding_source',
  'crp_fs_w1w2_cofinancing',
  'crp_has_research_human',
  'crp_status_funding_sources'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'impactPathway'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'crp_baseline_indicators',
  'crp_cluster_leader',
  'crp_ip_outcome_indicator',
  'impact_pathway_cross_cutting_markets_active',
  'portfolio_feature_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'feedback'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'feedback_active',
  'feedback_clarification_needed_active',
  'feedback_draft_active',
  'feedback_new_comment_field_active',
  'highlight_comments_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'home'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'homepage_hide_section_map',
  'homepage_timeline_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'login'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'cognito_auth_active',
  'system_otp_excluded_email_domains',
  'system_otp_login_active',
  'system_password_login_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'emails'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'crp_email_support_team',
  'crp_enable_email_notification',
  'tip_notification_email_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'reports'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'crp_reports_description',
  'generate_pentaho_OICRs_report_active',
  'generate_pentaho_innovations_report_active',
  'local_pdf_report_engine_active',
  'show_gender_keywords_summaries',
  'summary_ai_report_tab_active'
  )
  AND p.section_id IS NULL;

UPDATE parameters p
JOIN parameter_sections s ON s.code = 'system'
SET p.section_id = s.id
WHERE p.category = 2
  AND p.`key` IN (
  'ai_section_active',
  'button_guide_active',
  'crp_bi_module_active',
  'crp_has_contact_point',
  'crp_has_regions',
  'crp_pmu_closed',
  'crp_powb_program_change',
  'tip_section_active',
  'tip_security_active'
  )
  AND p.section_id IS NULL;
