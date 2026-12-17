# T06 area assignment for review (85 keys)

This table is the draft reviewed at sign-off. The final assignment is `specificity-metadata.json` plus `execution.md` Resolution item 2. Six rows changed: the four `oicr_*` keys moved to `oicrs`, and `crp_project_page` and `partner_requests_to_clarisa` moved to `projects`.

| key | area | effects | evidence | confidence |
|---|---|---|---|---|
| crp_activities_module | projects | screen, report | BaseAction; ReportingSummaryAction, ProjectActivitiesSummaryAction | high |
| crp_budget_gender | projects | screen, report | projectBudgetByCoAs.ftl, projectBudgetByPartners.ftl; summary actions | high |
| crp_contact_point_edit_project | projects | screen | Edit*Interceptor (edit vs read-only; no permission effect in the closed set) | low |
| crp_enable_budget_execution | projects | screen, validation | BaseAction; description (block + section completeness) | high |
| crp_lessons_active | projects | screen, validation | BaseAction; SendEmails also reads it (email effect not confirmed) | low |
| crp_leverages_module | projects | screen, report | menu-projects.ftl, boardSummaries.ftl | high |
| crp_location_csv_activities | projects | screen, validation | projectLocations.ftl/.js; BaseAction | high |
| crp_lp6_active | projects | screen, report | menu-projects.ftl, boardSummaries.ftl, deliverableInfo.ftl | high |
| crp_managing_partners_contact_persons | projects | screen, validation | projectPartners.ftl; ProjectPartnersValidator, DeliverableValidator | high |
| crp_multiple_coa | projects | screen | no reader found under its constant; description only | low |
| crp_next_users | projects | screen, validation | projectContributionCrp.ftl; ProjectOutcomeValidator | high |
| crp_nonPPAPartner_resp_required | projects | screen, validation | projectPartners.ftl; ProjectPartnersValidator (constant CRP_PARTNER_CONTRIBUTIONS) | high |
| crp_other_locations | projects | screen | projectLocations.ftl; ProjectLocationAction | high |
| crp_partners_office | projects | screen, validation | projectPartners.ftl; ProjectPartnersValidator | high |
| crp_ppa_enable_project_description | projects | screen | ProjectDescriptionAction | high |
| crp_project_budget_zero | projects | screen, validation | fundingSource.ftl; ProjectBudgetsValidator | high |
| crp_show_project_outcome_communications | projects | screen, validation | projectContributionCrp.ftl; ProjectOutcomeValidator | high |
| crp_view_highlights | projects | screen, report | boardSummaries.ftl, BaseAction | high |
| journal_articles_indicator_popup_active | projects | screen | ProjectOutcomeAction (project outcome pop-up) | high |
| oicr_alliance_alignment_active | projects | screen, validation | projectStudy.ftl; ProjectExpectedStudiesValidator (no OICR area; studies live in projects) | low |
| oicr_cross_cutting_alignment_active | projects | screen, validation | projectStudy.ftl; ProjectExpectedStudiesValidator (no OICR area) | low |
| oicr_score_field_active | projects | screen | projectStudy.ftl (no OICR area) | low |
| oicr_tag_field_manual_manage_active | projects | screen, validation | projectStudy.ftl; ProjectExpectedStudiesAction (no OICR area) | low |
| previous_project_id_field_active | projects | screen | projectDescription.ftl | high |
| project_activity_creation_active | projects | screen | BaseAction, Activity.java; description | high |
| show_contribution_performance_indicator_deprecated_tab_active | projects | screen | projectContributionsCrpList.ftl | high |
| crp_custom_gender | deliverables | screen | DeliverableAction, PublicationAction (gender scale labels) | high |
| crp_deliverable_intellectual_asset | deliverables | screen, report | BaseAction; description (block + Annual Report summary) | high |
| crp_has_disemination | deliverables | screen, validation | deliverableList.ftl, projectDeliverable.ftl; DeliverableValidator | high |
| crp_has_specific_management_deliverable_type | deliverables | screen | DeliverableAction, ProjectInnovationAction | high |
| crp_one_gender | deliverables | screen | deliverableMacros.ftl | high |
| deliverable_completed_in_previous_phases_active | deliverables | screen | projectDeliverable.ftl; EditDeliverableInterceptor | high |
| deliverable_melia_module_active | deliverables | screen, validation | deliverableInfo.ftl; DeliverableValidator | high |
| deliverable_participants_general_info_active | deliverables | screen | projectDeliverable.ftl, deliverableInfo.ftl | high |
| deliverable_shared_clusters_trainees_active | deliverables | screen, validation | deliverableMacros.ftl; DeliverableValidator | high |
| duplicated_deliverables_functionality_active | deliverables | screen | deliverableList.ftl, projectDeliverable.ftl | high |
| handle_wos_service_active | deliverables | screen | DeliverableMetadataByWOS (lookup fills metadata; backend only) | low |
| notify_deliverable_status_change | deliverables | email | DeliverableAction; description | high |
| shfrm_contribution_active | deliverables | screen, validation | deliverableInfo.ftl; DeliverableValidator | high |
| innovation_alliance_alignment_active | innovations | screen, validation | projectInnovation.ftl; ProjectInnovationValidator | high |
| innovation_co_developing_institutions_active | innovations | screen, validation, report | innovationTemplates.ftl; ProjectInnovationValidator, SummaryAction | high |
| innovation_cross_cutting_alignment_active | innovations | screen, validation | projectInnovation.ftl; ProjectInnovationValidator | high |
| innovation_link_to_other_reported_in_prms_active | innovations | screen | innovationTemplates.ftl | high |
| innovation_section_active | innovations | screen | menu-projects.ftl, dashboard.ftl | high |
| innovation_value_chains_active | innovations | screen, validation, report | innovationTemplates.ftl; ProjectInnovationValidator, SummaryAction | high |
| crp_division_fs | fundingSources | screen, validation, report | fundingSource.ftl, projectPartners.ftl; FundingSourceValidator; summaries | high |
| crp_email_funding_source | fundingSources | screen, validation, report | fundingSource.ftl; FundingSourceValidator; summaries | high |
| crp_fs_w1w2_cofinancing | fundingSources | screen, report | fundingSource.ftl, fundingSourcesListTemplate.ftl, budget reports | high |
| crp_has_research_human | fundingSources | screen, validation | fundingSource.ftl; FundingSourceValidator | high |
| crp_status_funding_sources | fundingSources | screen | FundingSourceAction, FundingSourceListAction | high |
| crp_baseline_indicators | impactPathway | screen, validation | outcomes.ftl, management.ftl; ProjectOutcomeValidator | high |
| crp_cluster_leader | impactPathway | screen, validation | clusterActivities.ftl; ClusterActivitiesValidator | high |
| crp_ip_outcome_indicator | impactPathway | screen, report | outcomes.ftl, ImpactPathwayFullGraph; outcome reports | high |
| impact_pathway_cross_cutting_markets_active | impactPathway | screen, validation | outcomes.ftl; OutcomeValidator | high |
| portfolio_feature_active | impactPathway | screen, validation | outcomes.ftl, menu-admin.ftl; OutcomeValidator (also touches projects/studies) | low |
| feedback_active | feedback | screen | 14 readers (messages-projects.ftl, forms and project views) | high |
| feedback_clarification_needed_active | feedback | screen | forms.ftl | high |
| feedback_draft_active | feedback | screen | SaveFeedbackCommentsAction | high |
| feedback_new_comment_field_active | feedback | screen | forms.ftl, projectDeliverable.ftl | high |
| highlight_comments_active | feedback | screen, email | forms.ftl; description (tracking icon + email on reaction) | high |
| homepage_hide_section_map | home | screen | dashboard.ftl | high |
| homepage_timeline_active | home | screen | dashboard.ftl | high |
| cognito_auth_active | login | login | LoginAction, CognitoLoginAction, SignInMethodRule | high |
| system_otp_login_active | login | login | OtpEligibility, SignInMethodRule | high |
| system_password_login_active | login | login | OtpEligibility, SignInMethodRule | high |
| crp_email_support_team | emails | email | SendMailS (redirects every outgoing email) | high |
| crp_enable_email_notification | emails | email | SendMailS, PartnerRequestEmails, 13 readers | high |
| tip_notification_email_active | emails | email | ProjectPartnerAction | high |
| crp_reports_description | reports | report | six summary actions (ProjectsSummaryAction, ...) | high |
| generate_pentaho_OICRs_report_active | reports | report | StudySummaryAction | high |
| generate_pentaho_innovations_report_active | reports | report | ProjectInnovationSummaryAction | high |
| local_pdf_report_engine_active | reports | report | ProjectInnovationSummaryAction, ReportingSummaryAction, BaseStudySummaryData | high |
| show_gender_keywords_summaries | reports | report | boardSummaries.ftl (Search Terms summary) | high |
| summary_ai_report_tab_active | reports | screen | boardSummaries.ftl (tab on the Board summaries screen) | high |
| ai_section_active | system | screen | main-menu.ftl; AiAction.java | high |
| button_guide_active | system | screen | footer.ftl guide button | high |
| crp_bi_module_active | system | screen | main-menu.ftl (BI tab) | high |
| crp_has_contact_point | system | screen | marloParameters.ftl, CrpPpaPartnersAction (admin screen) and FundingSourceListAction; area ambiguous admin vs fundingSources | low |
| crp_has_regions | system | screen, report | Regional Mapping admin, projects, POWB and summary reports (9 readers across areas) | low |
| crp_pmu_closed | system | screen | 18 readers (interceptors, submission, emails); changes who can edit, spans areas | low |
| crp_powb_program_change | system | screen | BaseAction; legacy POWB 2019 tab (no POWB area in the closed set) | low |
| crp_project_page | system | screen | ProjectPageItem (public project page; no matching area) | low |
| partner_requests_to_clarisa | system | screen | projectPartners.ftl, menu-admin.ftl, PartnersSaveAction (partner requests; area ambiguous) | low |
| tip_section_active | system | screen | main-menu.ftl, menu-superadmin.ftl | high |
| tip_security_active | system | screen | TipDinamicUrlGenerationAction (URL token, no screen) | low |

Per area: projects 26, deliverables 13, innovations 6, fundingSources 5, impactPathway 5, feedback 5, home 2, login 3, emails 3, reports 6, system 11
