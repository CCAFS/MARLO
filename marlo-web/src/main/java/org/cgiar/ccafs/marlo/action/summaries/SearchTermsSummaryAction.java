/*****************************************************************
 * This file is part of Managing Agricultural Research for Learning &
 * Outcomes Platform (MARLO).
 * MARLO is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * at your option) any later version.
 * MARLO is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with MARLO. If not, see <http://www.gnu.org/licenses/>.
 *****************************************************************/

package org.cgiar.ccafs.marlo.action.summaries;

import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.CrossCuttingScoringManager;
import org.cgiar.ccafs.marlo.data.manager.CrpProgramManager;
import org.cgiar.ccafs.marlo.data.manager.DeliverableCrossCuttingMarkerManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.PhaseManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectManager;
import org.cgiar.ccafs.marlo.data.model.Activity;
import org.cgiar.ccafs.marlo.data.model.Deliverable;
import org.cgiar.ccafs.marlo.data.model.DeliverableCrossCuttingMarker;
import org.cgiar.ccafs.marlo.data.model.DeliverableUserPartnership;
import org.cgiar.ccafs.marlo.data.model.DeliverableUserPartnershipPerson;
import org.cgiar.ccafs.marlo.data.model.ProgramType;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectBudget;
import org.cgiar.ccafs.marlo.data.model.ProjectFocus;
import org.cgiar.ccafs.marlo.data.model.ProjectInfo;
import org.cgiar.ccafs.marlo.data.model.ProjectPartner;
import org.cgiar.ccafs.marlo.data.model.ProjectPartnerPerson;
import org.cgiar.ccafs.marlo.data.model.ProjectPhase;
import org.cgiar.ccafs.marlo.utils.APConfig;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.inject.Inject;

import org.pentaho.reporting.engine.classic.core.CompoundDataFactory;
import org.pentaho.reporting.engine.classic.core.Element;
import org.pentaho.reporting.engine.classic.core.ItemBand;
import org.pentaho.reporting.engine.classic.core.MasterReport;
import org.pentaho.reporting.engine.classic.core.SubReport;
import org.pentaho.reporting.engine.classic.core.TableDataFactory;
import org.pentaho.reporting.engine.classic.core.modules.output.table.xls.ExcelReportUtil;
import org.pentaho.reporting.engine.classic.core.util.TypedTableModel;
import org.pentaho.reporting.libraries.resourceloader.Resource;
import org.pentaho.reporting.libraries.resourceloader.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author Andrés Felipe Valencia Rivera. CCAFS
 */

public class SearchTermsSummaryAction extends BaseSummariesAction implements Summary {

  private static Logger LOG = LoggerFactory.getLogger(SearchTermsSummaryAction.class);
  /**
   *
   */
  private static final long serialVersionUID = 1L;

  // rep_ind_gender_youth_focus_levels ids that state the deliverable does not target the dimension:
  // 1 = "0 - Not Targeted", 4 = "Too early to tell" / "N/A - Not applicable"
  private static final Set<Long> NOT_TARGETED_FOCUS_LEVEL_IDS = new HashSet<>(Arrays.asList(1L, 4L));

  // A blank cell must still carry visible content (a non-breaking space), see addRowWithVisibleCells
  static final String BLANK_CELL = "<font size=2 face='Segoe UI' color='#000000'>&nbsp;</font>";
  static final String PLAIN_BLANK_CELL = "\u00a0";
  private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
  private static final Pattern WHITESPACE = Pattern.compile("\\s+");

  // Deliverable columns a key never highlights. SearchTerms.prpt renders them as plain text instead of HTML: Pentaho
  // lays out every HTML cell as a tree of boxes, and counting those boxes took most of the generation time.
  // Must match the message elements without core:rich-text-type="text/html" in SearchTerms.prpt, entry
  // subreport2/layout.xml (the deliverables sheet); change both together. A column listed here but still HTML in the
  // report loses its blank-cell padding, and an HTML value in a plain element prints its tags literally. The plain
  // elements use Arial 10, the font the HTML cells showed: the server has no Segoe UI, so Pentaho wrote their inline
  // face='Segoe UI' as Arial. SearchTermsSummaryActionPlainCellTest checks this set against the report.
  static final Set<String> PLAIN_DELIVERABLE_COLUMNS =
    new HashSet<>(Arrays.asList("project_id", "title", "dev_id", "dev_type", "dev_sub_type", "lead_ins", "leader"));

  // Variables
  private long startTime;
  private Boolean hasW1W2Co;
  private Boolean hasRegions;
  Integer countMatches;
  // Keys to be searched
  List<String> keys = new ArrayList<String>();


  // Managers
  private final CrpProgramManager programManager;
  private final CrossCuttingScoringManager crossCuttingScoringManager;
  private final DeliverableCrossCuttingMarkerManager deliverableCrossCuttingMarkerManager;
  private final ResourceManager resourceManager;
  // XLSX bytes
  private byte[] bytesXLSX;
  // Streams
  InputStream inputStream;

  @Inject
  public SearchTermsSummaryAction(APConfig config, GlobalUnitManager crpManager, CrpProgramManager programManager,
    PhaseManager phaseManager, CrossCuttingScoringManager crossCuttingScoringManager, ResourceManager resourceManager,
    ProjectManager projectManager, DeliverableCrossCuttingMarkerManager deliverableCrossCuttingMarkerManager) {
    super(config, crpManager, phaseManager, projectManager);
    this.programManager = programManager;
    this.crossCuttingScoringManager = crossCuttingScoringManager;
    this.resourceManager = resourceManager;
    this.deliverableCrossCuttingMarkerManager = deliverableCrossCuttingMarkerManager;
  }

  /**
   * Method to add i8n parameters to masterReport in Pentaho
   * 
   * @param masterReport
   * @return masterReport with i8n parameters added
   */
  private MasterReport addi8nParameters(MasterReport masterReport) {
    masterReport.getParameterValues().put("i8nSearchTermsProjectID", this.getText("searchTerms.projectId"));
    masterReport.getParameterValues().put("i8nSearchTermsProjectTitle", this.getText("project.title.readText"));
    masterReport.getParameterValues().put("i8nSearchTermsSummary", this.getText("project.summary.readText"));
    masterReport.getParameterValues().put("i8nSearchTermsStartDate", this.getText("project.startDate"));
    masterReport.getParameterValues().put("i8nSearchTermsEndDate", this.getText("project.endDate"));
    masterReport.getParameterValues().put("i8nSearchTermsFlagships", this.getText("project.Flagships"));
    masterReport.getParameterValues().put("i8nSearchTermsRegions", this.getText("project.Regions"));
    masterReport.getParameterValues().put("i8nSearchTermsLeadOrg", this.getText("project.leadOrg"));
    masterReport.getParameterValues().put("i8nSearchTermsPL", this.getText("projectPartners.types.PL"));
    masterReport.getParameterValues().put("i8nSearchTermsTotalW1W2",
      this.getText("searchTerms.totalBudget") + this.getText("projectsList.W1W2projectBudget"));
    masterReport.getParameterValues().put("i8nSearchTermsTotalW1W2Cofinancing",
      this.getText("searchTerms.totalBudget") + this.getText("budget.w1w2cofinancing"));
    masterReport.getParameterValues().put("i8nSearchTermsTotalW3",
      this.getText("searchTerms.totalBudget") + this.getText("projectsList.W3projectBudget"));
    masterReport.getParameterValues().put("i8nSearchTermsTotalBilateral",
      this.getText("searchTerms.totalBudget") + this.getText("projectsList.BILATERALprojectBudget"));
    masterReport.getParameterValues().put("i8nSearchTermsTotalCenter",
      this.getText("searchTerms.totalBudget") + this.getText("budget.centerFunds"));
    masterReport.getParameterValues().put("i8nSearchTermsActivityID", this.getText("searchTerms.activityId"));
    masterReport.getParameterValues().put("i8nSearchTermsInputTitle", this.getText("project.activities.inputTitle"));
    masterReport.getParameterValues().put("i8nSearchTermsInputDescription",
      this.getText("project.activities.inputDescription.readText"));
    masterReport.getParameterValues().put("i8nSearchTermsInputStartDate",
      this.getText("project.activities.inputStartDate"));
    masterReport.getParameterValues().put("i8nSearchTermsInputEndDate",
      this.getText("project.activities.inputEndDate"));
    masterReport.getParameterValues().put("i8nSearchTermsInputLeader", this.getText("project.activities.inputLeader"));
    masterReport.getParameterValues().put("i8nSearchTermsDeliverableID", this.getText("searchTerms.deliverableId"));
    masterReport.getParameterValues().put("i8nSearchTermsTitle",
      this.getText("project.deliverable.generalInformation.title"));
    masterReport.getParameterValues().put("i8nSearchTermsType",
      this.getText("project.deliverable.generalInformation.type"));
    masterReport.getParameterValues().put("i8nSearchTermsSubType",
      this.getText("project.deliverable.generalInformation.subType"));
    masterReport.getParameterValues().put("i8nSearchTermsDeliverableLeader", this.getText("deliverable.individual"));
    masterReport.getParameterValues().put("i8nSearchTermsGender", this.getText("summaries.gender"));
    masterReport.getParameterValues().put("i8nSearchTermsYouth", this.getText("summaries.youth"));
    masterReport.getParameterValues().put("i8nSearchTermsCapacityDevelopment",
      this.getText("summaries.capacityDevelopment"));


    return masterReport;
  }

  @Override
  public String execute() throws Exception {

    if (this.getSelectedPhase() == null) {
      return NOT_FOUND;
    }

    ByteArrayOutputStream os = new ByteArrayOutputStream();
    try {
      Resource reportResource = resourceManager
        .createDirectly(this.getClass().getResource("/pentaho/crp/SearchTerms.prpt"), MasterReport.class);
      MasterReport masterReport = (MasterReport) reportResource.getResource();
      String center = this.getLoggedCrp().getAcronym();
      // Get datetime
      ZonedDateTime timezone = ZonedDateTime.now();
      DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-d 'at' HH:mm ");
      String zone = timezone.getOffset() + "";
      if (zone.equals("Z")) {
        zone = "+0";
      }
      String currentDate = timezone.format(format) + "(GMT" + zone + ")";
      String parameters = this.getRequest().getParameter("keys");
      if (parameters != null) {
        if (parameters.isEmpty()) {
          // Empty keys
        } else {
          // Keys are matched literally later on, so they only need trimming here
          keys = Arrays.stream(parameters.split(",")).map(String::trim).filter(key -> !key.isEmpty())
            .collect(Collectors.toList());
        }
      }
      // Set Main_Query
      CompoundDataFactory cdf = CompoundDataFactory.normalize(masterReport.getDataFactory());
      String masterQueryName = "main";
      TableDataFactory sdf = (TableDataFactory) cdf.getDataFactoryForQuery(masterQueryName);
      TypedTableModel model = this.getMasterTableModel(center, currentDate);
      sdf.addTable(masterQueryName, model);
      masterReport.setDataFactory(cdf);
      // Set i8n for pentaho
      masterReport = this.addi8nParameters(masterReport);
      // Get details band
      ItemBand masteritemBand = masterReport.getItemBand();
      // Create new empty subreport hash map
      HashMap<String, Element> hm = new HashMap<String, Element>();
      // method to get all the subreports in the prpt and store in the HashMap
      this.getAllSubreports(hm, masteritemBand);
      // Uncomment to see which Subreports are detecting the method getAllSubreports
      // System.out.println("Pentaho SubReports: " + hm);
      this.fillSubreport((SubReport) hm.get("projects_details"), "project");
      this.fillSubreport((SubReport) hm.get("projects_activities"), "activities");
      this.fillSubreport((SubReport) hm.get("projects_deliverables"), "deliverables");
      ExcelReportUtil.createXLSX(masterReport, os);
      bytesXLSX = os.toByteArray();
      os.close();
    } catch (Exception e) {
      LOG.error("Error generating PDF " + e.getMessage());
      throw e;
    }
    // Calculate time of generation
    long stopTime = System.currentTimeMillis();
    stopTime = stopTime - startTime;
    LOG.info("Downloaded successfully: {}. CRP: {}. Cycle: {}. Time to generate: {}ms.", this.getFileName(),
      this.getLoggedCrp() != null ? this.getLoggedCrp().getAcronym() : null, this.getSelectedCycle(), stopTime);
    return SUCCESS;
  }

  /**
   * Adds a row after giving every blank text cell a non-breaking space. Pentaho renders a cell with no visible text
   * as a box shorter than its neighbours, which splits the row into two Excel rows joined by merged regions; POI then
   * validates every new merged region against all the previous ones, so generation time grew with the square of the
   * row count (17393 merged regions and about 70 s for 1746 deliverables).
   *
   * @param model the table model receiving the row
   * @param row the row values, in the model column order
   */
  private static void addRowWithVisibleCells(TypedTableModel model, Object[] row) {
    addRowWithVisibleCells(model, row, Collections.emptySet());
  }

  /**
   * Same as {@link #addRowWithVisibleCells(TypedTableModel, Object[])}, for a model where some columns are plain text:
   * a blank plain cell gets a bare non-breaking space instead of the HTML one.
   *
   * @param model the table model receiving the row
   * @param row the row values, in the model column order
   * @param plainColumns the names of the columns rendered as plain text
   */
  static void addRowWithVisibleCells(TypedTableModel model, Object[] row, Set<String> plainColumns) {
    for (int i = 0; i < row.length; i++) {
      if (model.getColumnClass(i) != String.class) {
        continue;
      }
      if (plainColumns.contains(model.getColumnName(i))) {
        if (row[i] == null || ((String) row[i]).trim().isEmpty()) {
          row[i] = PLAIN_BLANK_CELL;
        }
      } else if (row[i] == null || HTML_TAG.matcher((String) row[i]).replaceAll("").trim().isEmpty()) {
        row[i] = BLANK_CELL;
      }
    }
    model.addRow(row);
  }

  /**
   * Builds the case-insensitive pattern that finds any of the user keys. Each key is quoted, so a key holding regex
   * metacharacters such as "(" is searched literally instead of throwing PatternSyntaxException. Lookarounds keep the
   * whole-word behaviour of \b while also working for keys that start or end with a non-word character.
   *
   * @return the pattern; group 1 holds the matched text
   */
  private Pattern buildKeysPattern() {
    String alternatives = keys.stream().map(Pattern::quote).collect(Collectors.joining("|"));
    return Pattern.compile("(?i)(?<!\\w)(" + alternatives + ")(?!\\w)");
  }

  private void fillSubreport(SubReport subReport, String query) {
    CompoundDataFactory cdf = CompoundDataFactory.normalize(subReport.getDataFactory());
    TableDataFactory sdf = (TableDataFactory) cdf.getDataFactoryForQuery(query);
    TypedTableModel model = null;
    switch (query) {
      case "project":
        model = this.getProjectsTableModel();
        break;
      case "activities":
        model = this.getActivitiesTableModel();
        break;
      case "deliverables":
        model = this.getDeliverablesTableModel();
        break;
    }
    sdf.addTable(query, model);
    subReport.setDataFactory(cdf);
  }

  private TypedTableModel getActivitiesTableModel() {

    TypedTableModel model = new TypedTableModel(
      new String[] {"project_id", "title", "act_id", "act_title", "act_desc", "start_date", "end_date", "lead_ins",
        "leader", "project_url", "phaseID"},
      new Class[] {String.class, String.class, String.class, String.class, String.class, String.class, String.class,
        String.class, String.class, String.class, Long.class},
      0);
    if (!keys.isEmpty()) {
      Pattern pattern = this.buildKeysPattern();
      // date format for star and end dates
      SimpleDateFormat dateFormatter = new SimpleDateFormat("MMM yyyy");
      // Search projects with activities
      List<Project> projects = new ArrayList<>();
      if (this.getSelectedPhase() != null) {
        for (ProjectPhase projectPhase : this.getSelectedPhase().getProjectPhases().stream()
          .sorted((pf1, pf2) -> Long.compare(pf1.getProject().getId(), pf2.getProject().getId()))
          .filter(pf -> pf.getProject() != null && pf.getProject().isActive()).collect(Collectors.toList())) {
          projects.add((projectPhase.getProject()));
        }
        for (Project project : projects) {
          ProjectInfo projectInfo = project.getProjecInfoPhase(this.getSelectedPhase());
          // Get active activities
          for (Activity activity : project.getActivities().stream()
            .sorted((a1, a2) -> Long.compare(a1.getId(), a1.getId()))
            .filter(a -> a.isActive() && a.getPhase() != null && a.getPhase().equals(this.getSelectedPhase()))
            .collect(Collectors.toList())) {

            String actTit = activity.getTitle();
            String actDesc = activity.getDescription();
            String startDate = null;
            String endDate = null;
            String projectTitle = projectInfo.getTitle();
            String insLeader = "";
            String leader = "";
            // Search keys in activity title
            // count and store occurrences
            Set<String> matchesTitle = new HashSet<>();
            Set<String> matchesDescription = new HashSet<>();
            if (activity.getTitle() != null) {
              actTit = "<font size=2 face='Segoe UI' color='#000000'>" + activity.getTitle() + "</font>";
              // Find keys in title
              Matcher matcher = pattern.matcher(actTit);
              // while are occurrences
              while (matcher.find()) {
                // add elements to matches
                matchesTitle.add(matcher.group(1));
              }
              actTit = this.highlightMatches(actTit, matchesTitle);
            } else {
              actTit = "<font size=2 face='Segoe UI' color='#000000'></font>";
            }
            if (activity.getDescription() != null) {
              actDesc = "<font size=2 face='Segoe UI' color='#000000'>" + activity.getDescription() + "</font>";
              // Hash set list of matches, avoiding duplicates
              // Find keys in description
              Matcher matcher = pattern.matcher(actDesc);
              // while are occurrences
              while (matcher.find()) {
                // add elements to matches
                matchesDescription.add(matcher.group(1));
              }
              actDesc = this.highlightMatches(actDesc, matchesDescription);
            } else {
              actDesc = "<font size=2 face='Segoe UI' color='#000000'></font>";
            }
            // If matches is found
            if ((matchesDescription.size() + matchesTitle.size()) > 0) {
              // set dates
              if (activity.getStartDate() != null) {
                startDate = "<font size=2 face='Segoe UI' color='#000000'>"
                  + dateFormatter.format(activity.getStartDate()) + "</font>";
              } else {
                startDate = "<font size=2 face='Segoe UI' color='#000000'></font>";
              }
              if (activity.getEndDate() != null) {
                endDate = "<font size=2 face='Segoe UI' color='#000000'>" + dateFormatter.format(activity.getEndDate())
                  + "</font>";
              } else {
                endDate = "<font size=2 face='Segoe UI' color='#000000'></font>";
              }
              if (projectInfo.getTitle() != null) {
                projectTitle = "<font size=2 face='Segoe UI' color='#000000'>" + projectInfo.getTitle() + "</font>";
              } else {
                projectTitle = "<font size=2 face='Segoe UI' color='#000000'></font>";
              }
              String projectId =
                "<font size=2 face='Segoe UI' color='#0000ff'>P" + project.getId().toString() + "</font>";
              String projectU = project.getId().toString();
              String actId = "<font size=2 face='Segoe UI' color='#0000ff'>A" + activity.getId().toString() + "</font>";
              // Set leader
              if (activity.getProjectPartnerPerson() != null) {
                leader = "<font size=2 face='Segoe UI' color='#000000'>"
                  + activity.getProjectPartnerPerson().getUser().getComposedName() + "\n&lt;"
                  + activity.getProjectPartnerPerson().getUser().getEmail() + "&gt;</font>";
              }
              if (leader.isEmpty()) {
                leader = "<font size=2 face='Segoe UI' color='#000000'></font>";
              }
              // Set leader institution
              if (activity.getProjectPartnerPerson() != null) {
                if (activity.getProjectPartnerPerson().getProjectPartner() != null) {
                  if (activity.getProjectPartnerPerson().getProjectPartner().getInstitution() != null) {
                    insLeader = "<font size=2 face='Segoe UI' color='#000000'>";
                    insLeader +=
                      activity.getProjectPartnerPerson().getProjectPartner().getInstitution().getComposedName();
                  }
                }
              }
              if (insLeader.isEmpty()) {
                insLeader = "<font size=2 face='Segoe UI' color='#000000'></font>";
              } else {
                insLeader += "</font>";
              }
              Long phaseID = this.getSelectedPhase().getId();
              addRowWithVisibleCells(model, new Object[] {projectId, projectTitle, actId, actTit, actDesc,
                startDate, endDate, insLeader, leader, projectU, phaseID});
            }
          }
        }
      }
    }
    return model;
  }

  private String getBooleanMatches(Boolean field, Pattern pattern, String stringCrossCutting) {
    Set<String> matchesField = new HashSet<>();
    String crossCutting = "";
    if (field) {
      crossCutting = "<font size=2 face='Segoe UI' color='#000000'>Yes</font>";
    } else {
      return "<font size=2 face='Segoe UI' color='#000000'>No</font>";
    }

    // Hash set list of matches, avoiding duplicates
    // Find keys in title
    Matcher matcher = pattern.matcher(stringCrossCutting);
    // while are occurrences
    while (matcher.find()) {
      // add elements to matches
      matchesField.add(matcher.group(1));
    }
    for (@SuppressWarnings("unused")
    String match : matchesField) {
      if (field) {
        countMatches++;
        crossCutting = crossCutting.replaceAll("\\b" + "Yes" + "\\b",
          "<font size=2 face='Segoe UI' color='#FF0000'><b>$0</b></font>");
      }
    }
    return crossCutting;
  }

  @Override
  public int getContentLength() {
    return bytesXLSX.length;
  }


  @Override
  public String getContentType() {
    return "application/xlsx";
  }

  private TypedTableModel getDeliverablesTableModel() {
    TypedTableModel model = new TypedTableModel(
      new String[] {"project_id", "title", "dev_id", "dev_title", "dev_type", "dev_sub_type", "lead_ins", "leader",
        "project_url", "dev_url", "phaseID", "gender", "youth", "capacityDevelopment"},
      new Class[] {String.class, String.class, String.class, String.class, String.class, String.class, String.class,
        String.class, String.class, String.class, Long.class, String.class, String.class, String.class},
      0);
    if (!keys.isEmpty()) {
      List<Project> projects = new ArrayList<>();
      if (this.getSelectedPhase() != null) {

        for (ProjectPhase projectPhase : this.getSelectedPhase().getProjectPhases().stream()
          .sorted((pf1, pf2) -> Long.compare(pf1.getProject().getId(), pf2.getProject().getId()))
          .filter(pf -> pf.getProject() != null && pf.getProject().isActive()).collect(Collectors.toList())) {
          projects.add((projectPhase.getProject()));
        }
        Map<Long, Map<Long, DeliverableCrossCuttingMarker>> markersByDeliverable = this.getMarkersByDeliverable();
        for (Project project : projects) {
          ProjectInfo projectInfo = project.getProjecInfoPhase(this.getSelectedPhase());
          for (Deliverable deliverable : project.getDeliverables().stream()
            .sorted((d1, d2) -> Long.compare(d1.getId(), d2.getId()))
            .filter(d -> d.isActive() && d.getDeliverableInfo(this.getSelectedPhase()) != null
              && d.getDeliverableInfo().isActive() && d.getDeliverableInfo().getPhase().equals(this.getSelectedPhase()))
            .collect(Collectors.toList())) {
            String devTitle = "";
            Pattern pattern = this.buildKeysPattern();
            // count occurrences
            countMatches = 0;

            devTitle = this.getFieldMatches(deliverable.getDeliverableInfo(this.getSelectedPhase()).getTitle(), pattern,
              "", null, false);
            String gender = "", youth = "", capacityDevelopment = "";
            // gender, youth, capDev matches: a marker only counts as a match when its level targets the dimension
            Map<Long, DeliverableCrossCuttingMarker> deliverableMarkers =
              markersByDeliverable.getOrDefault(deliverable.getId(), Collections.emptyMap());
            DeliverableCrossCuttingMarker deliverableCrossCuttingMarkerGender =
              deliverableMarkers.get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_GENDER);
            DeliverableCrossCuttingMarker deliverableCrossCuttingMarkerYouth =
              deliverableMarkers.get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_YOUTH);
            DeliverableCrossCuttingMarker deliverableCrossCuttingMarkerCapDev =
              deliverableMarkers.get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_CAPDEV);

            if (deliverableCrossCuttingMarkerGender != null
              && deliverableCrossCuttingMarkerGender.getRepIndGenderYouthFocusLevel() != null) {
              gender = this.getFieldMatches(this.isTargeted(deliverableCrossCuttingMarkerGender), pattern,
                this.getText("summaries.gender"),
                deliverableCrossCuttingMarkerGender.getRepIndGenderYouthFocusLevel().getPowbName(), true);
            }
            if (deliverableCrossCuttingMarkerYouth != null
              && deliverableCrossCuttingMarkerYouth.getRepIndGenderYouthFocusLevel() != null) {
              youth = this.getFieldMatches(this.isTargeted(deliverableCrossCuttingMarkerYouth), pattern,
                this.getText("summaries.youth"),
                deliverableCrossCuttingMarkerYouth.getRepIndGenderYouthFocusLevel().getPowbName(), true);
            }
            if (deliverableCrossCuttingMarkerCapDev != null
              && deliverableCrossCuttingMarkerCapDev.getRepIndGenderYouthFocusLevel() != null) {
              capacityDevelopment = this.getFieldMatches(this.isTargeted(deliverableCrossCuttingMarkerCapDev), pattern,
                this.getText("summaries.capacityDevelopment"),
                deliverableCrossCuttingMarkerCapDev.getRepIndGenderYouthFocusLevel().getPowbName(), true);
            }

            if (countMatches > 0) {
              // The columns in PLAIN_DELIVERABLE_COLUMNS are plain text; the report styles them
              String projectId = "P" + project.getId();
              String projectUrl = project.getId().toString();
              String title = plainCell(projectInfo.getTitle());
              String devId = "D" + deliverable.getId();
              String devUrl = deliverable.getId().toString();
              String devType = "";
              String devSubType = "";
              String leadIns = "";
              String leader = "";
              if (deliverable.getDeliverableInfo(this.getSelectedPhase()).getDeliverableType() != null) {
                if (deliverable.getDeliverableInfo(this.getSelectedPhase()).getDeliverableType()
                  .getDeliverableCategory() != null) {
                  devType = plainCell(deliverable.getDeliverableInfo(this.getSelectedPhase()).getDeliverableType()
                    .getDeliverableCategory().getName());
                  devSubType =
                    plainCell(deliverable.getDeliverableInfo(this.getSelectedPhase()).getDeliverableType().getName());
                } else {
                  devType = plainCell(
                    "D" + deliverable.getDeliverableInfo(this.getSelectedPhase()).getDeliverableType().getName());
                }
              }
              // Get partner responsible and institution
              // Set responible;
              DeliverableUserPartnership responisble = this.responsiblePartner(deliverable);
              if (responisble != null) {
                if (responisble.getDeliverableUserPartnershipPersons() != null) {

                  DeliverableUserPartnershipPerson responsibleppp = new DeliverableUserPartnershipPerson();
                  List<DeliverableUserPartnershipPerson> persons = responisble.getDeliverableUserPartnershipPersons()
                    .stream().filter(dp -> dp.isActive()).collect(Collectors.toList());
                  if (persons.size() > 0) {
                    responsibleppp = persons.get(0);
                  }

                  if (responsibleppp != null && responsibleppp.getUser() != null
                    && responsibleppp.getUser().getComposedName() != null
                    && responsibleppp.getUser().getEmail() != null) {
                    leader = plainCell(responsibleppp.getUser().getComposedName());
                  }

                  if (responisble.getInstitution() != null) {
                    leadIns = plainCell(responisble.getInstitution().getComposedName());
                  }

                }
              }

              Long phaseID = projectInfo.getPhase().getId();
              addRowWithVisibleCells(model, new Object[] {projectId, title, devId, devTitle, devType, devSubType,
                leadIns, leader, projectUrl, devUrl, phaseID, gender, youth, capacityDevelopment},
                PLAIN_DELIVERABLE_COLUMNS);
            }
          }
        }
      }
    }
    return model;
  }

  /**
   * Loads the cross-cutting markers of the selected phase in one query, keyed by deliverable and then by CGIAR
   * cross-cutting marker. Looking them up one by one cost three queries per deliverable of the phase, every one a
   * round trip to the database.
   */
  private Map<Long, Map<Long, DeliverableCrossCuttingMarker>> getMarkersByDeliverable() {
    if (this.getSelectedPhase() == null || this.getSelectedPhase().getId() == null) {
      return new HashMap<>();
    }
    return groupMarkersByDeliverable(
      deliverableCrossCuttingMarkerManager.getDeliverableCrossCuttingMarkersByPhase(this.getSelectedPhase().getId()));
  }

  /**
   * Groups cross-cutting markers by deliverable and then by CGIAR cross-cutting marker. When a deliverable has more
   * than one row for the same marker, the first one in the list is kept; the DAO returns the rows ordered by id, so
   * that is the oldest. Rows without a deliverable or a marker are skipped.
   *
   * @param markers the markers of a phase, oldest first; may be null.
   * @return the markers keyed by deliverable id and then by CGIAR cross-cutting marker id, never null.
   */
  static Map<Long, Map<Long, DeliverableCrossCuttingMarker>>
    groupMarkersByDeliverable(List<DeliverableCrossCuttingMarker> markers) {
    Map<Long, Map<Long, DeliverableCrossCuttingMarker>> markersByDeliverable = new HashMap<>();
    if (markers == null) {
      return markersByDeliverable;
    }
    for (DeliverableCrossCuttingMarker marker : markers) {
      if (marker != null && marker.getDeliverable() != null && marker.getCgiarCrossCuttingMarker() != null) {
        markersByDeliverable.computeIfAbsent(marker.getDeliverable().getId(), id -> new HashMap<>())
          .putIfAbsent(marker.getCgiarCrossCuttingMarker().getId(), marker);
      }
    }
    return markersByDeliverable;
  }

  private String getFieldMatches(Object field, Pattern pattern, String stringCrossCutting, String scoring,
    Boolean isScoring) {
    if (field != null) {
      if (isScoring) {
        return this.getScoringMatches((Boolean) field, pattern, stringCrossCutting, scoring);
      } else if (field instanceof Boolean) {
        return this.getBooleanMatches((Boolean) field, pattern, stringCrossCutting);
      } else {
        return this.getStringMatches((String) field, pattern);
      }
    } else {
      return "<font size=2 face='Segoe UI' color='#000000'>&lt;Not Defined&gt;</font>";
    }
  }

  @SuppressWarnings("unused")
  private File getFile(String fileName) {
    // Get file from resources folder
    ClassLoader classLoader = this.getClass().getClassLoader();
    File file = new File(classLoader.getResource(fileName).getFile());
    return file;
  }


  @Override
  public String getFileName() {
    StringBuffer fileName = new StringBuffer();
    fileName.append("SearchTermsSummary-");
    fileName.append(this.getLoggedCrp().getAcronym() + "-");
    fileName.append(this.getSelectedCycle() + "-");
    fileName.append(this.getSelectedYear() + "_");
    fileName.append(new SimpleDateFormat("yyyyMMdd-HHmm").format(new Date()));
    fileName.append(".xlsx");
    return fileName.toString();
  }

  @Override
  public InputStream getInputStream() {
    if (inputStream == null) {
      inputStream = new ByteArrayInputStream(bytesXLSX);
    }
    return inputStream;
  }


  private TypedTableModel getMasterTableModel(String center, String date) {
    // Initialization of Model
    TypedTableModel model = new TypedTableModel(
      new String[] {"center", "date", "keys", "regionalAvailable", "hasW1W2Co", "imageUrl", "phaseID", "baseUrl"},
      new Class[] {String.class, String.class, String.class, Boolean.class, Boolean.class, String.class, Long.class,
        String.class});
    String keysString = "";
    int countKeys = 0;
    for (String key : keys) {
      if (countKeys == 0) {
        keysString += "\"" + key + "\"";
        countKeys++;
      } else {
        keysString += ", \"" + key + "\"";
        countKeys++;
      }
    }
    // set CIAT imgage URL from repo
    String imageUrl =
      this.getBaseUrl() + "/images/global/crps/" + this.getLoggedCrp().getAcronym().toLowerCase() + ".png";
    // baseUrl feeds the project, activity and deliverable links in the subreports (passed through the "*" mapping),
    // so each environment links to its own instance instead of production
    model.addRow(new Object[] {center, date, keysString, hasRegions, hasW1W2Co, imageUrl,
      this.getSelectedPhase().getId(), this.getBaseUrl()});
    return model;
  }

  private TypedTableModel getProjectsTableModel() {
    TypedTableModel model = new TypedTableModel(
      new String[] {"project_id", "title", "summary", "start_date", "end_date", "flagships", "regions", "lead_ins",
        "leader", "w1w2_budget", "w3_budget", "bilateral_budget", "center_budget", "project_url", "w1w2_Co_budget",
        "phaseID", "gender", "youth", "capacityDevelopment"},
      new Class[] {String.class, String.class, String.class, String.class, String.class, String.class, String.class,
        String.class, String.class, Double.class, Double.class, Double.class, Double.class, String.class, Double.class,
        Long.class, String.class, String.class, String.class},
      0);
    if (!keys.isEmpty()) {
      Pattern pattern = this.buildKeysPattern();
      // date format for star and end dates
      SimpleDateFormat dateFormatter = new SimpleDateFormat("MMM yyyy");
      // Decimal format for budgets
      if (this.getSelectedPhase() != null) {

        // Status of projects
        String[] statuses = null;

        // Get projects with the status defined
        List<Project> activeProjects = this.getActiveProjectsByPhase(this.getSelectedPhase(), 0, statuses);

        for (Project project : activeProjects) {
          ProjectInfo projectInfo = project.getProjecInfoPhase(this.getSelectedPhase());
          String title = projectInfo.getTitle();
          String summary = projectInfo.getSummary();
          String startDate = null;
          String endDate = null;
          String flagships = "";
          String regions = "";
          String insLeader = "";
          String leader = "";
          Double w1w2 = null;
          Double w1w2Co = null;
          Double w3 = null;
          Double bilateral = null;
          Double center = null;
          // count occurrences
          countMatches = 0;

          title = this.getFieldMatches(projectInfo.getTitle(), pattern, "", null, false);
          summary = this.getFieldMatches(projectInfo.getSummary(), pattern, "", null, false);

          String gender = "", youth = "", capacityDevelopment = "";

          capacityDevelopment = this.getFieldMatches(projectInfo.getCrossCuttingCapacity(), pattern,
            this.getText("summaries.capacityDevelopment"), null, false);

          if (countMatches > 0) {
            // set dates
            if (projectInfo.getStartDate() != null) {
              startDate = "<font size=2 face='Segoe UI' color='#000000'>"
                + dateFormatter.format(projectInfo.getStartDate()) + "</font>";
            } else {
              startDate = "<font size=2 face='Segoe UI' color='#000000'></font>";
            }
            if (projectInfo.getEndDate() != null) {
              endDate = "<font size=2 face='Segoe UI' color='#000000'>" + dateFormatter.format(projectInfo.getEndDate())
                + "</font>";
            } else {
              endDate = "<font size=2 face='Segoe UI' color='#000000'></font>";
            }
            // get Flagships related to the project sorted by acronym
            int countFlagships = 0;
            for (ProjectFocus projectFocuses : project.getProjectFocuses().stream()
              .sorted((o1, o2) -> o1.getCrpProgram().getAcronym().compareTo(o2.getCrpProgram().getAcronym()))
              .filter(
                c -> c.isActive() && c.getCrpProgram().getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue()
                  && c.getPhase() != null && c.getPhase().equals(this.getSelectedPhase()))
              .collect(Collectors.toList())) {
              if (countFlagships == 0) {
                flagships += "<font size=2 face='Segoe UI' color='#000000'>"
                  + programManager.getCrpProgramById(projectFocuses.getCrpProgram().getId()).getAcronym();
                countFlagships++;
              } else {
                flagships +=
                  ", " + programManager.getCrpProgramById(projectFocuses.getCrpProgram().getId()).getAcronym();
                countFlagships++;
              }
            }
            if (flagships.isEmpty()) {
              flagships = "<font size=2 face='Segoe UI' color='#000000'>&lt;Not Defined&gt;</font>";
            } else {
              flagships += "</font>";
            }
            // If has regions, add the regions to regionsArrayList, else do nothing
            if (hasRegions) {
              if (projectInfo.getNoRegional() != null && projectInfo.getNoRegional()) {
                regions = "<font size=2 face='Segoe UI' color='#000000'>Global";
              } else {
                // Get Regions related to the project sorted by acronym
                int countRegions = 0;
                for (ProjectFocus projectFocuses : project.getProjectFocuses().stream()
                  .sorted((c1, c2) -> c1.getCrpProgram().getAcronym().compareTo(c2.getCrpProgram().getAcronym()))
                  .filter(c -> c.isActive()
                    && c.getCrpProgram().getProgramType() == ProgramType.REGIONAL_PROGRAM_TYPE.getValue()
                    && c.getPhase() != null && c.getPhase().equals(this.getSelectedPhase()))
                  .collect(Collectors.toList())) {
                  if (countRegions == 0) {
                    regions += "<font size=2 face='Segoe UI' color='#000000'>"
                      + programManager.getCrpProgramById(projectFocuses.getCrpProgram().getId()).getAcronym();
                    countRegions++;
                  } else {
                    regions +=
                      ", " + programManager.getCrpProgramById(projectFocuses.getCrpProgram().getId()).getAcronym();
                    countRegions++;
                  }
                }
              }
              if (regions.isEmpty()) {
                regions = "<font size=2 face='Segoe UI' color='#000000'>&lt;Not Defined&gt;</font>";
              } else {
                regions += "</font>";
              }
            }
            // Set leader institution
            ProjectPartner projectLeader = project.getLeader();
            if (projectLeader != null) {
              if (projectLeader.getInstitution() != null) {
                insLeader = "<font size=2 face='Segoe UI' color='#000000'>";
                insLeader += projectLeader.getInstitution().getComposedName();
              }
            }
            if (insLeader.isEmpty()) {
              insLeader = "<font size=2 face='Segoe UI' color='#000000'></font>";
            } else {
              insLeader += "</font>";
            }
            // Set leader
            if (project.getLeaderPerson(this.getSelectedPhase()) != null
              && project.getLeaderPerson(this.getSelectedPhase()).getUser() != null) {
              leader = "<font size=2 face='Segoe UI' color='#000000'>";
              ProjectPartnerPerson ppp = project.getLeaderPerson(this.getSelectedPhase());
              leader = "<font size=2 face='Segoe UI' color='#000000'>" + ppp.getUser().getComposedName() + "\n&lt;"
                + ppp.getUser().getEmail() + "&gt;</font>";
            }
            if (leader.isEmpty()) {
              leader = "<font size=2 face='Segoe UI' color='#000000'></font>";
            }
            // Set budgets
            // coFinancing 1: cofinancing+no cofinancing, 2: cofinancing 3: no cofinancing
            if (hasW1W2Co) {
              w1w2 = this.getTotalYear(this.getSelectedYear(), 1, project, 3);
              w1w2Co = this.getTotalYear(this.getSelectedYear(), 1, project, 2);
            } else {
              w1w2 = this.getTotalYear(this.getSelectedYear(), 1, project, 1);
              if (w1w2 == 0.0) {
                w1w2 = null;
              }
            }
            w3 = this.getTotalYear(this.getSelectedYear(), 2, project, 1);
            bilateral = this.getTotalYear(this.getSelectedYear(), 3, project, 1);
            center = this.getTotalYear(this.getSelectedYear(), 4, project, 1);
            if (w1w2 != null && w1w2 == 0.0) {
              w1w2 = null;
            }
            if (w1w2Co != null && w1w2Co == 0.0) {
              w1w2Co = null;
            }
            if (w3 == 0.0) {
              w3 = null;
            }
            if (bilateral == 0.0) {
              bilateral = null;
            }
            if (center == 0.0) {
              center = null;
            }


            String projectId =
              "<font size=2 face='Segoe UI' color='#0000ff'>P" + project.getId().toString() + "</font>";


            String projectUrl = project.getId().toString();
            Long phaseID = projectInfo.getPhase().getId();
            addRowWithVisibleCells(model, new Object[] {projectId, title, summary, startDate, endDate, flagships,
              regions, insLeader, leader, w1w2, w3, bilateral, center, projectUrl, w1w2Co, phaseID, gender, youth,
              capacityDevelopment});
          }
        }
      }
    }
    return model;
  }

  private String getScoringMatches(Boolean field, Pattern pattern, String stringCrossCutting, String scoring) {
    Set<String> matchesField = new HashSet<>();
    String crossCutting = "";
    if (scoring != null) {
      crossCutting = "<font size=2 face='Segoe UI' color='#000000'>" + scoring + "</font>";
      // Hash set list of matches, avoiding duplicates
      // Find keys in title
      Matcher matcher = pattern.matcher(stringCrossCutting);
      // while are occurrences
      while (matcher.find()) {
        // add elements to matches
        matchesField.add(matcher.group(1));
      }
      for (@SuppressWarnings("unused")
      String match : matchesField) {
        if (field) {
          countMatches++;
          crossCutting = crossCutting.replaceAll(Pattern.quote(scoring),
            "<font size=2 face='Segoe UI' color='#FF0000'><b>$0</b></font>");
        }
      }
    } else {
      return "<font size=2 face='Segoe UI' color='#000000'>&lt;Not Defined&gt;</font>";
    }
    return crossCutting;
  }


  private String getStringMatches(String field, Pattern pattern) {
    Set<String> matchesField = new HashSet<>();

    field = "<font size=2 face='Segoe UI' color='#000000'>" + field + "</font>";
    // Hash set list of matches, avoiding duplicates
    // Find keys in title
    Matcher matcher = pattern.matcher(field);
    // while are occurrences
    while (matcher.find()) {
      // add elements to matches
      matchesField.add(matcher.group(1));
      countMatches++;
    }
    return this.highlightMatches(field, matchesField);
  }

  /**
   * Wraps every occurrence of the matched texts in the red highlight markup. Each match is quoted, so text holding
   * regex metacharacters (parentheses, brackets, plus signs) is highlighted literally instead of failing.
   *
   * @param text the text to highlight
   * @param matches the exact texts found by the keys pattern
   * @return the text with the matches highlighted
   */
  private String highlightMatches(String text, Set<String> matches) {
    String highlighted = text;
    for (String match : matches) {
      highlighted = highlighted.replaceAll("(?<!\\w)" + Pattern.quote(match) + "(?!\\w)",
        "<font size=2 face='Segoe UI' color='#FF0000'><b>$0</b></font>");
    }
    return highlighted;
  }

  /**
   * Turns a value into a plain-text cell laid out as the HTML cells were: no surrounding whitespace, and every inner
   * run of whitespace, line breaks included, collapsed to one space.
   *
   * @param text the value; may be null
   * @return the cell text, empty when there is no value
   */
  static String plainCell(String text) {
    return text == null ? "" : WHITESPACE.matcher(text).replaceAll(" ").trim();
  }

  /**
   * A cross-cutting marker counts as a match only when its focus level states the deliverable targets the
   * dimension. "0 - Not Targeted" and "Too early to tell / N/A" are still shown, but they do not match.
   *
   * @param marker the deliverable cross-cutting marker, never null at the call sites
   * @return true when the marker level targets the dimension
   */
  private boolean isTargeted(DeliverableCrossCuttingMarker marker) {
    return marker.getRepIndGenderYouthFocusLevel() != null
      && marker.getRepIndGenderYouthFocusLevel().getId() != null
      && !NOT_TARGETED_FOCUS_LEVEL_IDS.contains(marker.getRepIndGenderYouthFocusLevel().getId());
  }


  /**
   * Get the total budget per year and type
   * 
   * @param year current year in the platform
   * @param type budget type (W1W2/Bilateral/W3/Center funds)
   * @param coFinancing coFinancing 1: cofinancing+no cofinancing, 2: cofinancing 3: no cofinancing
   * @return total budget in the year and type passed as parameters
   */
  public double getTotalYear(int year, long type, Project project, Integer coFinancing) {
    double total = 0;

    switch (coFinancing) {
      case 1:
        for (ProjectBudget pb : project.getProjectBudgets().stream().filter(pb -> pb.isActive() && pb.getYear() == year
          && pb.getBudgetType() != null && pb.getBudgetType().getId() == type).collect(Collectors.toList())) {
          total = total + pb.getAmount();
        }
        break;
      case 2:
        for (ProjectBudget pb : project.getProjectBudgets().stream()
          .filter(pb -> pb.isActive() && pb.getYear() == year && pb.getBudgetType() != null && pb.getPhase() != null
            && pb.getPhase().equals(this.getSelectedPhase()) && pb.getBudgetType().getId() == type
            && pb.getFundingSource() != null
            && pb.getFundingSource().getFundingSourceInfo(this.getSelectedPhase()) != null
            && pb.getFundingSource().getFundingSourceInfo(this.getSelectedPhase()).getW1w2() != null
            && pb.getFundingSource().getFundingSourceInfo(this.getSelectedPhase()).getW1w2().booleanValue() == true)
          .collect(Collectors.toList())) {
          total = total + pb.getAmount();
        }
        break;
      case 3:
        for (ProjectBudget pb : project.getProjectBudgets().stream()
          .filter(pb -> pb.isActive() && pb.getYear() == year && pb.getBudgetType() != null && pb.getPhase() != null
            && pb.getPhase().equals(this.getSelectedPhase()) && pb.getBudgetType().getId() == type
            && pb.getFundingSource() != null
            && pb.getFundingSource().getFundingSourceInfo(this.getSelectedPhase()) != null
            && pb.getFundingSource().getFundingSourceInfo(this.getSelectedPhase()).getW1w2() != null
            && pb.getFundingSource().getFundingSourceInfo(this.getSelectedPhase()).getW1w2().booleanValue() == false)
          .collect(Collectors.toList())) {
          total = total + pb.getAmount();
        }
        break;

      default:
        break;
    }

    return total;
  }


  @Override
  public void prepare() {
    hasW1W2Co = this.hasSpecificities(APConstants.CRP_FS_W1W2_COFINANCING);
    hasRegions = this.hasSpecificities(APConstants.CRP_HAS_REGIONS);
    this.setGeneralParameters();
    LOG.info("Start report download: {}. CRP: {}. Cycle: {}", this.getFileName(),
      this.getLoggedCrp() != null ? this.getLoggedCrp().getAcronym() : null, this.getSelectedCycle());
    // Calculate time to generate report
    startTime = System.currentTimeMillis();
  }

  private DeliverableUserPartnership responsiblePartner(Deliverable deliverable) {
    try {
      DeliverableUserPartnership partnership = deliverable.getDeliverableUserPartnerships().stream()
        .filter(dp -> dp.isActive() && dp.getPhase().getId().equals(this.getActualPhase().getId())
          && dp.getDeliverablePartnerType().getId().equals(APConstants.DELIVERABLE_PARTNERSHIP_TYPE_RESPONSIBLE))
        .findFirst().orElse(null);
      // A deliverable without a responsible partner answers null, as before, without throwing
      return partnership;
    } catch (Exception e) {
      LOG.warn("Error getting DeliverablePartnership", e);
      return null;
    }
  }


}