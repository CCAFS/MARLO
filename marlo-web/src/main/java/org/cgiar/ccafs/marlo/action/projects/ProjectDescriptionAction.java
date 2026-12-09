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

package org.cgiar.ccafs.marlo.action.projects;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.AuditLogManager;
import org.cgiar.ccafs.marlo.data.manager.ClusterTypeManager;
import org.cgiar.ccafs.marlo.data.manager.CrpClusterOfActivityManager;
import org.cgiar.ccafs.marlo.data.manager.CrpProgramManager;
import org.cgiar.ccafs.marlo.data.manager.FileDBManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitProjectManager;
import org.cgiar.ccafs.marlo.data.manager.ICenterOutcomeManager;
import org.cgiar.ccafs.marlo.data.manager.LiaisonInstitutionManager;
import org.cgiar.ccafs.marlo.data.manager.LiaisonUserManager;
import org.cgiar.ccafs.marlo.data.manager.LocElementTypeManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectCenterOutcomeManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectClusterActivityManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectFocusManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectInfoManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectScopeManager;
import org.cgiar.ccafs.marlo.data.manager.SectionStatusManager;
import org.cgiar.ccafs.marlo.data.manager.UserManager;
import org.cgiar.ccafs.marlo.data.model.CenterOutcome;
import org.cgiar.ccafs.marlo.data.model.CenterTopic;
import org.cgiar.ccafs.marlo.data.model.ClusterType;
import org.cgiar.ccafs.marlo.data.model.CrpClusterOfActivity;
import org.cgiar.ccafs.marlo.data.model.CrpProgram;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.GlobalUnitProject;
import org.cgiar.ccafs.marlo.data.model.LiaisonInstitution;
import org.cgiar.ccafs.marlo.data.model.LiaisonUser;
import org.cgiar.ccafs.marlo.data.model.ProgramType;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectCenterOutcome;
import org.cgiar.ccafs.marlo.data.model.ProjectClusterActivity;
import org.cgiar.ccafs.marlo.data.model.ProjectFocus;
import org.cgiar.ccafs.marlo.data.model.ProjectInfo;
import org.cgiar.ccafs.marlo.data.model.ProjectScope;
import org.cgiar.ccafs.marlo.data.model.ProjectStatusEnum;
import org.cgiar.ccafs.marlo.security.Permission;
import org.cgiar.ccafs.marlo.utils.APConfig;
import org.cgiar.ccafs.marlo.utils.AutoSaveReader;
import org.cgiar.ccafs.marlo.utils.HistoryComparator;
import org.cgiar.ccafs.marlo.validation.projects.ProjectDescriptionValidator;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.inject.Inject;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * @author Sebastian Amariles - CIAT/CCAFS
 * @author Christian Garcia- CIAT/CCAFS
 */
public class ProjectDescriptionAction extends BaseAction {


  private static final long serialVersionUID = -793652591843623397L;


  private static final Logger LOG = LoggerFactory.getLogger(ProjectDescriptionAction.class);
  // Acronym of the Project Development Objective component, listed first in the component list
  private static final String PDO_ACRONYM = "PDO";
  private static final Pattern COMPONENT_NUMBER_PATTERN = Pattern.compile("\\d+");
  // PDO first, then the numbered components in numeric order, then the rest by their displayed label
  static final Comparator<CrpProgram> COMPONENT_ORDER =
    Comparator.comparingInt((CrpProgram p) -> getComponentSortGroup(p.getAcronym(), p.getComposedName()))
      .thenComparingInt(p -> getComponentNumber(p.getComposedName()))
      .thenComparing(CrpProgram::getComposedName, String.CASE_INSENSITIVE_ORDER);
  // Same rule for the Management Liaison component options; the other options tie, so their label decides
  static final Comparator<LiaisonInstitution> LIAISON_COMPONENT_ORDER =
    Comparator.comparingInt(ProjectDescriptionAction::getLiaisonComponentSortGroup)
      .thenComparingInt(ProjectDescriptionAction::getLiaisonComponentNumber);

  // Managers
  private ProjectManager projectManager;


  private ProjectInfoManager projectInfoManagerManager;


  private SectionStatusManager sectionStatusManager;


  private ProjectFocusManager projectFocusManager;

  private FileDBManager fileDBManager;


  private GlobalUnitManager crpManager;

  private CrpProgramManager programManager;
  private ProjectClusterActivityManager projectClusterActivityManager;

  private CrpClusterOfActivityManager crpClusterOfActivityManager;
  private ClusterTypeManager clusterTypeManager;
  private GlobalUnitProjectManager globalUnitProjectManager;
  private ProjectCenterOutcomeManager projectCenterOutcomeManager;

  private AuditLogManager auditLogManager;
  private ProjectScopeManager projectScopeManager;
  private LocElementTypeManager locationTypeManager;
  private String transaction;
  private LiaisonInstitutionManager liaisonInstitutionManager;
  private ICenterOutcomeManager centerOutcomeManager;
  private LiaisonUserManager liaisonUserManager;
  private HistoryComparator historyComparator;

  private List<CrpProgram> centerPrograms;
  private List<CrpProgram> regionPrograms;
  private List<ClusterType> clusterTypes;
  // Front-end
  private long projectID;
  private GlobalUnit loggedCrp;
  private Project project;
  private List<CrpProgram> programFlagships;
  private List<CrpProgram> regionFlagships;
  private List<LiaisonInstitution> liaisonInstitutions;
  // Management Liaison option labels, keyed by liaison institution id, in display order
  private Map<String, String> liaisonInstitutionLabels;
  private List<CrpClusterOfActivity> clusterofActivites;
  private Project projectDB;

  /*
   * private LiaisonInstitutionManager liaisonInstitutionManager;
   * private LiaisonUserManager liaisonUserManager;
   * private UserManager userManager;
   */

  private Map<String, String> projectStatuses;
  private List<LiaisonUser> allOwners;
  private Map<String, String> projectTypes;
  private Map<String, String> projectScales;
  private List<CenterOutcome> centerOutcomes;
  private File file;
  private File fileReporting;

  private String fileContentType;

  private String fileFileName;


  private String fileReportingFileName;


  private ProjectDescriptionValidator validator;

  @Inject
  public ProjectDescriptionAction(APConfig config, ProjectManager projectManager, GlobalUnitManager crpManager,
    CrpProgramManager programManager, LiaisonUserManager liaisonUserManager,
    LiaisonInstitutionManager liaisonInstitutionManager, UserManager userManager,
    SectionStatusManager sectionStatusManager, ProjectFocusManager projectFocusManager, FileDBManager fileDBManager,
    AuditLogManager auditLogManager, ProjectDescriptionValidator validator,
    ProjectClusterActivityManager projectClusterActivityManager,
    CrpClusterOfActivityManager crpClusterOfActivityManager, LocElementTypeManager locationManager,
    ProjectScopeManager projectLocationManager, HistoryComparator historyComparator,
    ProjectInfoManager projectInfoManagerManager, GlobalUnitProjectManager globalUnitProjectManager,
    ICenterOutcomeManager centerOutcomeManager, ProjectCenterOutcomeManager projectCenterOutcomeManager,
    ClusterTypeManager clusterTypeManager) {
    super(config);
    this.projectManager = projectManager;
    this.projectInfoManagerManager = projectInfoManagerManager;
    this.programManager = programManager;
    this.crpManager = crpManager;
    // this.userManager = userManager;
    this.liaisonInstitutionManager = liaisonInstitutionManager;
    this.projectManager = projectManager;
    this.projectFocusManager = projectFocusManager;
    this.validator = validator;
    this.sectionStatusManager = sectionStatusManager;
    this.crpClusterOfActivityManager = crpClusterOfActivityManager;
    this.auditLogManager = auditLogManager;
    this.projectClusterActivityManager = projectClusterActivityManager;
    this.fileDBManager = fileDBManager;
    this.historyComparator = historyComparator;
    // this.liaisonUserManager = liaisonUserManager;
    this.liaisonUserManager = liaisonUserManager;
    this.projectScopeManager = projectLocationManager;
    this.locationTypeManager = locationManager;
    this.globalUnitProjectManager = globalUnitProjectManager;
    this.projectCenterOutcomeManager = projectCenterOutcomeManager;
    this.centerOutcomeManager = centerOutcomeManager;
    this.clusterTypeManager = clusterTypeManager;
  }

  /**
   * In this method it is checked if there is a draft file and it is eliminated
   * 
   * @return Sucess always
   */
  @Override
  public String cancel() {

    // get the path auto save
    Path path = this.getAutoSaveFilePath();
    // if file exist
    if (path.toFile().exists()) {
      // delete the file
      boolean fileDeleted = path.toFile().delete();
    }

    // Set the action No draft
    this.setDraft(false);

    // Put succes message to front
    Collection<String> messages = this.getActionMessages();
    if (!messages.isEmpty()) {
      String validationMessage = messages.iterator().next();
      this.setActionMessages(null);
      this.addActionMessage("draft:" + this.getText("cancel.autoSave"));
    } else {
      this.addActionMessage("draft:" + this.getText("cancel.autoSave"));
    }
    messages = this.getActionMessages();

    return SUCCESS;
  }


  public List<LiaisonUser> getAllOwners() {
    return allOwners;
  }


  /**
   * Return the absolute path where the bilateral contract is or should be located.
   * 
   * @return complete path where the image is stored
   */
  private String getAnnualReportAbsolutePath() {
    return config.getUploadsBaseFolder() + File.separator + this.getAnualReportRelativePath() + File.separator;
  }

  private String getAnualReportRelativePath() {
    return config.getProjectsBaseFolder(loggedCrp.getAcronym()) + File.separator + project.getId() + File.separator
      + config.getAnualReportFolder();
  }

  public String getAnualReportURL() {
    return config.getDownloadURL() + "/" + this.getAnualReportRelativePath().replace('\\', '/');
  }

  /**
   * The name of the autosave file is constructed and the path is searched
   * 
   * @return Auto save file path
   */
  private Path getAutoSaveFilePath() {
    // get the class simple name
    String composedClassName = (project != null) ? project.getClass().getSimpleName() : "Project";
    // get the action name and replace / for _
    String actionFile = this.getActionName().replace("/", "_");
    // Use projectID if project is null, otherwise use project.getId()
    Long id = (project != null && project.getId() != null) ? project.getId() : projectID;
    // concatane name and add the .json extension
    String autoSaveFile = id + "_" + composedClassName + "_" + this.getActualPhase().getName() + "_"
      + this.getActualPhase().getYear() + "_" + actionFile + ".json";

    return Paths.get(config.getAutoSaveFolder() + autoSaveFile);
  }

  /**
   * Return the absolute path where the bilateral contract is or should be located.
   * 
   * @return complete path where the image is stored
   */
  private String getBilateralContractAbsolutePath() {
    return config.getUploadsBaseFolder() + File.separator + this.getBilateralProposalRelativePath() + File.separator;
  }

  public String getBilateralContractURL() {
    return config.getDownloadURL() + "/" + this.getBilateralProposalRelativePath().replace('\\', '/');
  }

  private String getBilateralProposalRelativePath() {


    return config.getProjectsBaseFolder(loggedCrp.getAcronym()) + File.separator + project.getId() + File.separator
      + config.getBilateralProjectContractProposalFolder() + File.separator;
  }

  public List<CenterOutcome> getCenterOutcomes() {
    return centerOutcomes;
  }

  public List<CrpProgram> getCenterPrograms() {
    return centerPrograms;
  }

  public List<CrpClusterOfActivity> getClusterofActivites() {
    return clusterofActivites;
  }

  public List<ClusterType> getClusterTypes() {
    return clusterTypes;
  }

  public File getFile() {
    return file;
  }

  public String getFileContentType() {
    return fileContentType;
  }

  public String getFileFileName() {
    return fileFileName;
  }

  public File getFileReporting() {
    return fileReporting;
  }

  public String getFileReportingFileName() {
    return fileReportingFileName;
  }

  /**
   * This method returns an array of flagship ids depending on the project.flagships attribute.
   * 
   * @return an array of integers.
   */
  public long[] getFlagshipIds() {

    List<CrpProgram> projectFocuses = project.getFlagships();

    if (projectFocuses != null && !projectFocuses.isEmpty()) {
      long[] ids = new long[projectFocuses.size()];
      for (int c = 0; c < ids.length; c++) {
        ids[c] = projectFocuses.get(c).getId();
      }
      return ids;
    }
    return null;
  }

  /**
   * Returns the first number in a component label, used to sort the numbered components in numeric order, so that
   * "Component 10" comes after "Component 9".
   *
   * @param label the displayed component label.
   * @return the first number of the label, or Integer.MAX_VALUE when the label is null or has none.
   */
  private static int getComponentNumber(String label) {
    if (label == null) {
      return Integer.MAX_VALUE;
    }
    Matcher matcher = COMPONENT_NUMBER_PATTERN.matcher(label);
    if (matcher.find()) {
      try {
        return Integer.parseInt(matcher.group());
      } catch (NumberFormatException e) {
        return Integer.MAX_VALUE;
      }
    }
    return Integer.MAX_VALUE;
  }

  /**
   * Returns the sort group of a component: 0 for the PDO, 1 for the numbered components and 2 for the rest.
   *
   * @param acronym the component acronym.
   * @param label the displayed component label.
   * @return the sort group.
   */
  private static int getComponentSortGroup(String acronym, String label) {
    if (PDO_ACRONYM.equalsIgnoreCase(acronym == null ? null : acronym.trim())) {
      return 0;
    }
    return getComponentNumber(label) == Integer.MAX_VALUE ? 2 : 1;
  }

  /**
   * Returns the component number of a Management Liaison option, read from the label it displays. In AICCRA the
   * number is in the name ("KS - 1. Knowledge..."), in AICCRA 3 in the acronym ("Component 1 - ...").
   *
   * @param liaisonInstitution the liaison institution.
   * @return the component number, or 0 when the liaison is not a component so that its label decides.
   */
  private static int getLiaisonComponentNumber(LiaisonInstitution liaisonInstitution) {
    if (!isComponentLiaison(liaisonInstitution)) {
      return 0;
    }
    return getComponentNumber(liaisonInstitution.getComposedName());
  }

  /**
   * Returns the component sort group of a Management Liaison option, as {@link #getComponentSortGroup} does.
   *
   * @param liaisonInstitution the liaison institution.
   * @return the sort group, or 0 when the liaison is not a component so that its label decides.
   */
  private static int getLiaisonComponentSortGroup(LiaisonInstitution liaisonInstitution) {
    if (!isComponentLiaison(liaisonInstitution)) {
      return 0;
    }
    return getComponentSortGroup(liaisonInstitution.getAcronym(), liaisonInstitution.getComposedName());
  }

  /**
   * Builds the Management Liaison option label, prefixed with a tag that tells where the liaison comes from:
   * a flagship (component) program, a regional program, or a managing partner institution.
   *
   * @param liaisonInstitution the liaison institution to label.
   * @return the tagged label, or the plain composed name when the liaison has no recognizable source.
   */
  private String getLiaisonInstitutionLabel(LiaisonInstitution liaisonInstitution) {
    String composedName = liaisonInstitution.getComposedName() == null ? "" : liaisonInstitution.getComposedName();
    String tag = this.getLiaisonInstitutionTag(liaisonInstitution);
    return tag == null ? composedName : "[" + tag + "] " + composedName;
  }

  /**
   * Returns the key that groups the Management Liaison options by source: the bracketed tag, or the plain composed
   * name when the liaison has no recognizable source.
   *
   * @param liaisonInstitution the liaison institution.
   * @return the group key.
   */
  private String getLiaisonInstitutionGroup(LiaisonInstitution liaisonInstitution) {
    String tag = this.getLiaisonInstitutionTag(liaisonInstitution);
    if (tag == null) {
      return liaisonInstitution.getComposedName() == null ? "" : liaisonInstitution.getComposedName();
    }
    return "[" + tag + "]";
  }

  /**
   * Returns the source tag of a Management Liaison option: managing partner, component or regional manager.
   *
   * @param liaisonInstitution the liaison institution.
   * @return the translated tag, or null when the liaison has no recognizable source.
   */
  private String getLiaisonInstitutionTag(LiaisonInstitution liaisonInstitution) {
    if (liaisonInstitution.getInstitution() != null) {
      return this.getText("global.CrpPpaPartner");
    }
    if (isComponentLiaison(liaisonInstitution)) {
      return this.getText("global.flagship");
    }
    if (liaisonInstitution.getCrpProgram() != null
      && liaisonInstitution.getCrpProgram().getProgramType() == ProgramType.REGIONAL_PROGRAM_TYPE.getValue()) {
      return this.getText("project.liaisonInstitution.tag.regional");
    }
    return null;
  }

  public Map<String, String> getLiaisonInstitutionLabels() {
    return liaisonInstitutionLabels;
  }

  public List<LiaisonInstitution> getLiaisonInstitutions() {
    return liaisonInstitutions;
  }


  public GlobalUnit getLoggedCrp() {
    return loggedCrp;
  }

  public List<CrpProgram> getProgramFlagships() {
    return programFlagships;
  }


  public Project getProject() {
    return project;
  }


  public long getProjectID() {
    return projectID;
  }


  public Map<String, String> getProjectScales() {
    return projectScales;
  }

  public Map<String, String> getProjectStatuses() {
    return projectStatuses;
  }


  public Map<String, String> getProjectTypes() {
    return projectTypes;
  }

  public List<CrpProgram> getRegionFlagships() {
    return regionFlagships;
  }


  public List<CrpProgram> getRegionPrograms() {
    return regionPrograms;
  }


  public long[] getRegionsIds() {

    List<CrpProgram> projectFocuses = project.getRegions();

    if (projectFocuses != null && !projectFocuses.isEmpty()) {
      long[] ids = new long[projectFocuses.size()];
      for (int c = 0; c < ids.length; c++) {
        ids[c] = projectFocuses.get(c).getId();
      }
      return ids;
    }
    return null;
  }


  public String getTransaction() {
    return transaction;
  }


  private String getWorkplanRelativePath() {

    return config.getProjectsBaseFolder(loggedCrp.getAcronym()) + File.separator + project.getId() + File.separator
      + config.getProjectWorkplanFolder() + File.separator;
  }


  public String getWorkplanURL() {
    return config.getDownloadURL() + "/" + this.getWorkplanRelativePath().replace('\\', '/');
  }


  /**
   * Return the absolute path where the work plan is or should be located.
   * 
   * @param workplan name
   * @return complete path where the image is stored
   */
  private String getWorplansAbsolutePath() {
    return config.getUploadsBaseFolder() + File.separator + this.getWorkplanRelativePath() + File.separator;
  }

  /**
   * Tells whether a Management Liaison option is a component: a flagship program liaison with no partner
   * institution.
   *
   * @param liaisonInstitution the liaison institution.
   * @return true when the liaison is a component.
   */
  private static boolean isComponentLiaison(LiaisonInstitution liaisonInstitution) {
    return liaisonInstitution != null && liaisonInstitution.getInstitution() == null
      && liaisonInstitution.getCrpProgram() != null
      && liaisonInstitution.getCrpProgram().getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue();
  }

  /**
   * Finds the active liaison institution that represents the given institution.
   *
   * @param liaisonInstitutions the liaison institutions of the Global Unit.
   * @param institutionId the id of the institution.
   * @return the first match, or empty when the Global Unit has no active liaison for that institution.
   */
  static Optional<LiaisonInstitution> findLiaisonForInstitution(Collection<LiaisonInstitution> liaisonInstitutions,
    Long institutionId) {
    if (liaisonInstitutions == null || institutionId == null) {
      return Optional.empty();
    }
    return liaisonInstitutions.stream().filter(c -> c != null && c.isActive() && c.getInstitution() != null
      && institutionId.equals(c.getInstitution().getId())).findFirst();
  }


  @Override
  public void prepare() throws Exception {

    // Get current CRP
    loggedCrp = (GlobalUnit) this.getSession().get(APConstants.SESSION_CRP);
    loggedCrp = crpManager.getGlobalUnitById(loggedCrp.getId());
    try {
      projectID = Long.parseLong(StringUtils.trim(this.getRequest().getParameter(APConstants.PROJECT_REQUEST_ID)));
    } catch (Exception e) {
      LOG.error("unable to parse projectID", e);
      /**
       * Original code swallows the exception and didn't even log it. Now we at least log it,
       * but we need to revisit to see if we should continue processing or re-throw the exception.
       */
    }

    // We check that you have a TRANSACTION_ID to know if it is history version

    if (this.getRequest().getParameter(APConstants.TRANSACTION_ID) != null) {


      transaction = StringUtils.trim(this.getRequest().getParameter(APConstants.TRANSACTION_ID));
      // auditLogManager.getHistory Bring us the history with the transaction id
      Project history = (Project) auditLogManager.getHistory(transaction);


      // In case there are some relationships that are displayed on the front in a particular field, add to this list by
      // passing the name of the relationship and the name of the attribute with which it is displayed on the front
      Map<String, String> specialList = new HashMap<>();
      specialList.put(APConstants.PROJECT_FOCUSES_RELATION, "flagshipValue");

      // We load the differences of this version with the previous version

      this.setDifferences(new ArrayList<>());
      try {
        this.getDifferences().addAll(historyComparator.getDifferencesList(
          history.getProjecInfoPhase(this.getActualPhase()), transaction, specialList, "project.projectInfo", "", 1));
      } catch (Exception e) {

      }

      if (history != null) {
        project = history;

      } else {
        // not a valid transatacion
        this.transaction = null;

        this.setTransaction("-1");
      }

    } else {
      // get project info for DB
      project = projectManager.getProjectById(projectID);
    }

    // Ensure project is initialized before proceeding
    if (project == null) {
      LOG.error("Cannot initialize project: projectID is {} and project is null", projectID);
      // Try to load from projectID if available
      if (projectID > 0) {
        project = projectManager.getProjectById(projectID);
      }
      if (project == null) {
        LOG.error("Cannot load project from database with projectID: {}. prepare() will exit early.", projectID);
        return; // Exit early if we can't load the project
      }
    }

    if (project != null) {

      // We validate if there is a draft version
      // Get the path
      Path path = this.getAutoSaveFilePath();
      // validate if file exist and user has enabled auto-save funcionallity
      if (path.toFile().exists() && this.getCurrentUser().isAutoSave()) {

        BufferedReader reader = null;
        // instace de buffer from file
        reader = new BufferedReader(new FileReader(path.toFile()));

        Gson gson = new GsonBuilder().create();


        JsonObject jReader = gson.fromJson(reader, JsonObject.class);
        reader.close();

        // instance class AutoSaveReader (made by US)
        AutoSaveReader autoSaveReader = new AutoSaveReader();

        // We read the JSON serialized by the front-end and cast it to the object

        Project projectFromAutosave = (Project) autoSaveReader.readFromJson(jReader);
        // We load some BD objects, since the draft only keeps IDs and some data is shown with a different labe
        if (projectFromAutosave != null && projectFromAutosave.getId() != null) {
          project = projectFromAutosave;
        } else {
          LOG.warn("Cannot load project from autosave: project is null or has no ID. Using project from database.");
          // Keep the project loaded from database
        }
        
        // Ensure project is still valid before proceeding
        if (project == null || project.getId() == null) {
          LOG.error("Project is null or has no ID after autosave load. Attempting to reload from database.");
          project = projectManager.getProjectById(projectID);
          if (project == null || project.getId() == null) {
            LOG.error("Cannot load valid project from database with projectID: {}. prepare() will exit early.", projectID);
            return;
          }
        }
        
        Project projectDb = projectManager.getProjectById(project.getId());
        project.getProjectInfo()
          .setProjectEditLeader(projectDb.getProjecInfoPhase(this.getActualPhase()).isProjectEditLeader());
        project.getProjectInfo()
          .setAdministrative(projectDb.getProjecInfoPhase(this.getActualPhase()).getAdministrative());
        project.getProjectInfo().setPhase(projectDb.getProjecInfoPhase(this.getActualPhase()).getPhase());
        // load Cluster of activites info
        if (project.getClusterActivities() != null) {
          for (ProjectClusterActivity projectClusterActivity : project.getClusterActivities()) {
            projectClusterActivity.setCrpClusterOfActivity(crpClusterOfActivityManager
              .getCrpClusterOfActivityById(projectClusterActivity.getCrpClusterOfActivity().getId()));
            projectClusterActivity.getCrpClusterOfActivity().setLeaders(projectClusterActivity.getCrpClusterOfActivity()
              .getCrpClusterActivityLeaders().stream().filter(c -> c.isActive()).collect(Collectors.toList()));

          }
        }
        // load scope infoen
        if (project.getScopes() != null) {
          for (ProjectScope projectScope : project.getScopes()) {
            projectScope
              .setLocElementType(locationTypeManager.getLocElementTypeById(projectScope.getLocElementType().getId()));
          }
        }

        // load LiaisonUser info
        if (project.getProjectInfo().getLiaisonInstitution() != null) {
          project.getProjectInfo().setLiaisonInstitution(liaisonInstitutionManager
            .getLiaisonInstitutionById(project.getProjectInfo().getLiaisonInstitution().getId()));
        } else {
          project.getProjecInfoPhase(this.getActualPhase()).setLiaisonInstitution(null);
        }

        // load fps value
        List<CrpProgram> programs = new ArrayList<>();
        if (project.getFlagshipValue() != null) {
          for (String programID : project.getFlagshipValue().trim().replace("[", "").replace("]", "").split(",")) {
            try {
              CrpProgram program = programManager.getCrpProgramById(Long.parseLong(programID.trim()));
              programs.add(program);
            } catch (Exception e) {
              LOG.error("unable to add program to programs list", e);
              /**
               * Original code swallows the exception and didn't even log it. Now we at least log it,
               * but we need to revisit to see if we should continue processing or re-throw the exception.
               */
            }
          }
        }

        // load regions value
        List<CrpProgram> regions = new ArrayList<>();
        if (project.getRegionsValue() != null) {
          for (String programID : project.getRegionsValue().trim().replace("[", "").replace("]", "").split(",")) {
            try {
              CrpProgram program = programManager.getCrpProgramById(Long.parseLong(programID.trim()));
              regions.add(program);
            } catch (Exception e) {
              LOG.error("unable to add program to regions list", e);
              /**
               * Original code swallows the exception and didn't even log it. Now we at least log it,
               * but we need to revisit to see if we should continue processing or re-throw the exception.
               */
            }
          }
        }
        project.setFlagships(programs);
        project.setRegions(regions);


        // We change this variable so that the user knows that he is working on a draft version

        // Center Outcomes
        if (this.isProjectCenter(projectID)) {
          if (project.getCenterOutcomes() != null) {
            for (ProjectCenterOutcome projectCenterOutcome : project.getCenterOutcomes()) {
              projectCenterOutcome.setCenterOutcome(
                centerOutcomeManager.getResearchOutcomeById(projectCenterOutcome.getCenterOutcome().getId()));
            }
          }
        }

        this.setDraft(true);
      } else {
        // DB version
        this.setDraft(false);

        GlobalUnitProject gp = globalUnitProjectManager.findByProjectId(project.getId());

        // Load the DB information and adjust it to the structures with which the front end
        project.setProjectInfo(project.getProjecInfoPhase(this.getActualPhase()));
        if (project.getProjectInfo() == null) {
          project.setProjectInfo(new ProjectInfo());
        }

        // load LiaisonUser info
        if (project.getProjectInfo().getLiaisonInstitution() != null) {
          project.getProjectInfo().setLiaisonInstitution(liaisonInstitutionManager
            .getLiaisonInstitutionById(project.getProjectInfo().getLiaisonInstitution().getId()));
        } else {
          project.getProjecInfoPhase(this.getActualPhase()).setLiaisonInstitution(null);
        }
        project.setFlagshipValue("");
        project.setRegionsValue("");
        List<CrpProgram> programs = new ArrayList<>();
        for (ProjectFocus projectFocuses : project.getProjectFocuses().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
            && c.getCrpProgram().getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue()
            && c.getCrpProgram().getCrp().getId().equals(gp.getGlobalUnit().getId()))
          .collect(Collectors.toList())) {
          programs.add(projectFocuses.getCrpProgram());
          if (project.getFlagshipValue().isEmpty()) {
            project.setFlagshipValue(projectFocuses.getCrpProgram().getId().toString());
          } else {
            project
              .setFlagshipValue(project.getFlagshipValue() + "," + projectFocuses.getCrpProgram().getId().toString());
          }
        }

        List<CrpProgram> regions = new ArrayList<>();

        for (ProjectFocus projectFocuses : project.getProjectFocuses().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
            && c.getCrpProgram().getProgramType() == ProgramType.REGIONAL_PROGRAM_TYPE.getValue()
            && c.getCrpProgram().getCrp().getId().equals(gp.getGlobalUnit().getId()))
          .collect(Collectors.toList())) {
          regions.add(projectFocuses.getCrpProgram());
          if (project.getRegionsValue() != null && project.getRegionsValue().isEmpty()) {
            project.setRegionsValue(projectFocuses.getCrpProgram().getId().toString());
          } else {
            project
              .setRegionsValue(project.getRegionsValue() + "," + projectFocuses.getCrpProgram().getId().toString());
          }
        }
        // load the info for Cluster of activities
        List<ProjectClusterActivity> projectClusterActivities = new ArrayList<>();
        for (ProjectClusterActivity projectClusterActivity : project.getProjectClusterActivities().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
          .collect(Collectors.toList())) {
          projectClusterActivity.setCrpClusterOfActivity(crpClusterOfActivityManager
            .getCrpClusterOfActivityById(projectClusterActivity.getCrpClusterOfActivity().getId()));
          projectClusterActivity.getCrpClusterOfActivity().setLeaders(projectClusterActivity.getCrpClusterOfActivity()
            .getCrpClusterActivityLeaders().stream().filter(c -> c.isActive()).collect(Collectors.toList()));
          projectClusterActivities.add(projectClusterActivity);
        }
        // load the scopes
        List<ProjectScope> projectLocations = new ArrayList<>();
        for (ProjectScope projectLocation : project.getProjectScopes().stream().filter(c -> c.isActive())
          .collect(Collectors.toList())) {

          projectLocations.add(projectLocation);
        }
        List<String> activities = new ArrayList<>();
        List<ProjectClusterActivity> projectActivities = new ArrayList<>();
        for (ProjectClusterActivity projectClusterActivity : projectClusterActivities) {
          if (!activities.contains(projectClusterActivity.getCrpClusterOfActivity().getIdentifier())) {
            projectActivities.add(projectClusterActivity);
            activities.add(projectClusterActivity.getCrpClusterOfActivity().getIdentifier());

          }
        }
        project.setClusterActivities(projectActivities);
        project.setFlagships(programs);
        project.setRegions(regions);
        project.setScopes(projectLocations);

        // Center Outcomes
        if (this.isProjectCenter(projectID)) {
          List<ProjectCenterOutcome> projectCenterOutcomes = new ArrayList<>();
          for (ProjectCenterOutcome projectCenterOutcome : project.getProjectCenterOutcomes().stream()
            .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
            .collect(Collectors.toList())) {
            projectCenterOutcome.setCenterOutcome(
              centerOutcomeManager.getResearchOutcomeById(projectCenterOutcome.getCenterOutcome().getId()));
            projectCenterOutcomes.add(projectCenterOutcome);
          }
          project.setCenterOutcomes(projectCenterOutcomes);
        }

      }
    }

    allOwners = new ArrayList<LiaisonUser>();
    // load the liason users for the crp
    allOwners.addAll(loggedCrp.getLiasonUsers());
    liaisonInstitutions = new ArrayList<LiaisonInstitution>();
    if (this.isCenterGlobalUnit()) {
      liaisonInstitutions.addAll(loggedCrp.getLiaisonInstitutions().stream()
        .filter(c -> c.isActive() && c.getCrpProgram() != null
          && c.getCrpProgram().getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue())
        .collect(Collectors.toList()));
    } else {
      if (this.hasSpecificities(APConstants.CRP_PPA_ENABLE_PROJECT_DESCRIPTION)) {
        liaisonInstitutions
          .addAll(loggedCrp.getLiaisonInstitutions().stream().filter(c -> c.isActive()).collect(Collectors.toList()));
        liaisonInstitutions.addAll(
          liaisonInstitutionManager.findAll().stream().filter(c -> c.getCrp() == null).collect(Collectors.toList()));
      } else {
        liaisonInstitutions.addAll(loggedCrp.getLiaisonInstitutions().stream()
          .filter(c -> c.isActive() && c.getInstitution() == null).collect(Collectors.toList()));
        if (project.getProjectInfo() != null && project.getProjectInfo().getLiaisonInstitution() != null
          && project.getProjectInfo().getLiaisonInstitution().getInstitution() != null
          && loggedCrp.getLiaisonInstitutions() != null) {
          // The Global Unit may have no active liaison for that institution: the option is then left out, instead
          // of failing the page
          findLiaisonForInstitution(loggedCrp.getLiaisonInstitutions(),
            project.getProjectInfo().getLiaisonInstitution().getInstitution().getId())
              .ifPresent(liaisonInstitutions::add);
        }

      }
      // liaisonInstitutions.addAll(
      // liaisonInstitutionManager.findAll().stream().filter(c -> c.getCrp() == null).collect(Collectors.toList()));
    }
    // The sources are unordered HashSets: group the options by source, list the components PDO first and then by
    // their number, and the rest by the label the select displays
    liaisonInstitutions.sort(Comparator.comparing(this::getLiaisonInstitutionGroup, String.CASE_INSENSITIVE_ORDER)
      .thenComparing(LIAISON_COMPONENT_ORDER)
      .thenComparing(this::getLiaisonInstitutionLabel, String.CASE_INSENSITIVE_ORDER));
    liaisonInstitutionLabels = new LinkedHashMap<>();
    for (LiaisonInstitution liaisonInstitution : liaisonInstitutions) {
      liaisonInstitutionLabels.put(String.valueOf(liaisonInstitution.getId()),
        this.getLiaisonInstitutionLabel(liaisonInstitution));
    }
    // load the liasons intitutions for the crp


    // load the flaghsips an regions
    programFlagships = new ArrayList<>();
    regionFlagships = new ArrayList<>();
    programFlagships.addAll(loggedCrp.getCrpPrograms().stream()
      .filter(c -> c.isActive() && c.getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue())
      .collect(Collectors.toList()));

    // PDO first, then the numbered components in numeric order, then the rest by their displayed label
    programFlagships.sort(COMPONENT_ORDER);
    clusterofActivites = new ArrayList<>();

    for (CrpProgram crpProgram : project.getFlagships()) {
      crpProgram = programManager.getCrpProgramById(crpProgram.getId());
      clusterofActivites.addAll(crpClusterOfActivityManager.findClusterProgramPhase(crpProgram, this.getActualPhase()));
    }

    // add regions programs
    regionFlagships.addAll(loggedCrp.getCrpPrograms().stream()
      .filter(c -> c.isActive() && c.getProgramType() == ProgramType.REGIONAL_PROGRAM_TYPE.getValue())
      .collect(Collectors.toList()));
    regionFlagships.sort((p1, p2) -> p1.getAcronym().compareTo(p2.getAcronym()));


    // Center Outcomes
    if (this.isProjectCenter(projectID)) {
      centerOutcomes = new ArrayList<>();

      for (CrpProgram crpProgram : project.getFlagships()) {
        crpProgram = programManager.getCrpProgramById(crpProgram.getId());
        List<CenterTopic> centerTopics = new ArrayList<>(
          crpProgram.getResearchTopics().stream().filter(rt -> rt.isActive()).collect(Collectors.toList()));
        for (CenterTopic centerTopic : centerTopics) {
          List<CenterOutcome> centerOutcomesList = new ArrayList<>(
            centerTopic.getResearchOutcomes().stream().filter(ro -> ro.isActive()).collect(Collectors.toList()));
          for (CenterOutcome centerOutcome : centerOutcomesList) {
            centerOutcomes.add(centerOutcome);
          }
        }
      }
    }

    // Project Statuses
    projectStatuses = new HashMap<>();
    List<ProjectStatusEnum> list = Arrays.asList(ProjectStatusEnum.values());
    for (ProjectStatusEnum projectStatusEnum : list) {

      projectStatuses.put(projectStatusEnum.getStatusId(), projectStatusEnum.getStatus());
    }

    clusterTypes = clusterTypeManager.findAll();
    if (clusterTypes != null && !clusterTypes.isEmpty()) {
      // Resolved once: the lambda used to call this per element, and each call ran its own findAll().
      ClusterType managementClusterType = this.getManagementClusterType();
      clusterTypes =
        clusterTypes.stream().filter(c -> c != managementClusterType).collect(Collectors.toList());
    }


    // add project scales

    projectScales = new HashMap<>();
    projectScales.put(APConstants.PROJECT_SCAPE_NATIONAL, this.getText("project.projectScape.national"));
    projectScales.put(APConstants.PROJECT_SCAPE_REGIONAL, this.getText("project.projectScape.regional"));
    projectScales.put(APConstants.PROJECT_SCAPE_GLOBAL, this.getText("project.projectType.global"));


    projectDB = projectManager.getProjectById(projectID);

    // The base permission is established for the current section

    String params[] = {loggedCrp.getAcronym(), project.getId() + ""};
    this.setBasePermission(this.getText(Permission.PROJECT_DESCRIPTION_BASE_PERMISSION, params));

    /*
     * If it is post, the lists are cleaned, this is done because there is a bug of struts, if this is not done it does
     * not delete the items deleted by the user
     */
    if (this.isHttpPost()) {
      if (project.getClusterActivities() != null) {
        project.getClusterActivities().clear();
      }
      project.setFlagshipValue(null);
      project.setRegionsValue(null);
      if (project.getCenterOutcomes() != null) {
        project.getCenterOutcomes().clear();
      }

      LiaisonInstitution liaisonFromForm = project.getProjecInfoPhase(this.getActualPhase()).getLiaisonInstitution();

      if (liaisonFromForm != null && liaisonFromForm.getId() != null) {
        Long newId = liaisonFromForm.getId();
        LiaisonInstitution safeLiaison = new LiaisonInstitution();
        safeLiaison.setId(newId);
        project.getProjecInfoPhase(this.getActualPhase()).setLiaisonInstitution(safeLiaison);
      } else {
        project.getProjecInfoPhase(this.getActualPhase()).setLiaisonInstitution(null);
      }
      project.getProjectInfo().setNoRegional(null);
      // The cross-cutting checkboxes are no longer rendered (A2-2583), so they are not reset here: the form never
      // posts them, and resetting them would overwrite the stored values on save.
      project.getProjectInfo().setClusterType(null);
    }

  }

  @Override
  public String save() {

    if (this.hasPermission("canEdit")) {


      projectDB.setProjectInfo(projectDB.getProjecInfoPhase(this.getActualPhase()));
      // Load basic info project to be saved

      project.setCreateDate(projectDB.getCreateDate());
      project.getProjectInfo().setPresetDate(projectDB.getProjectInfo().getPresetDate());

      // Validations to fill the checkbox fields

      if (project.getProjectInfo().getNoRegional() == null) {
        project.getProjectInfo().setNoRegional(false);
      }
      // Lessons Learned (A2-2582) and the cross-cutting dimensions with their gender justification (A2-2583) are no
      // longer shown in this section, so the form never posts them. Keep the stored values: a draft read from the
      // autosave file would otherwise save them empty.
      ProjectInfo projectInfoDB = projectDB.getProjecInfoPhase(this.getActualPhase());
      if (projectInfoDB != null) {
        project.getProjectInfo().setLessonsLearned(projectInfoDB.getLessonsLearned());
        project.getProjectInfo().setDimension(projectInfoDB.getDimension());
        project.getProjectInfo().setCrossCuttingCapacity(projectInfoDB.getCrossCuttingCapacity());
        project.getProjectInfo().setCrossCuttingGender(projectInfoDB.getCrossCuttingGender());
        project.getProjectInfo().setCrossCuttingYouth(projectInfoDB.getCrossCuttingYouth());
        project.getProjectInfo().setCrossCuttingClimate(projectInfoDB.getCrossCuttingClimate());
        project.getProjectInfo().setCrossCuttingNa(projectInfoDB.getCrossCuttingNa());
      }


      // no liaison institution selected
      if (project.getProjectInfo().getLiaisonInstitution() != null
        && project.getProjectInfo().getLiaisonInstitution().getId() == -1) {
        project.getProjectInfo().setLiaisonInstitution(null);
      }
      // no cluster type selected
      if (project.getProjectInfo().getClusterType() != null
        && project.getProjectInfo().getClusterType().getId() == -1) {
        project.getProjectInfo().setClusterType(null);
      }

      // Block the save when the status justification is missing or too long
      if (this.getInvalidFields().containsKey("input-project.projectInfo.statusJustification")) {
        this.setActionMessages(null);
        List<String> invalidKeys = new ArrayList<String>(this.getInvalidFields().keySet());
        for (String key : invalidKeys) {
          this.addActionMessage(key + ": " + this.getInvalidFields().get(key));
        }
        Path draftPath = this.getAutoSaveFilePath();
        if (draftPath.toFile().exists()) {
          draftPath.toFile().delete();
        }
        return SUCCESS;
      }

      // Saving the flaghsips
      if (project.getFlagshipValue() != null && project.getFlagshipValue().length() > 0) {

        List<ProjectFocus> fpsPreview = projectDB.getProjectFocuses().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
            && c.getCrpProgram().getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue()
            && c.getCrpProgram().getCrp().getId().equals(loggedCrp.getId()))
          .collect(Collectors.toList());
        for (ProjectFocus projectFocus : fpsPreview) {
          if (project.getFlagshipValue() == null || project.getFlagshipValue().isEmpty()
            || !project.getFlagshipValue().contains(projectFocus.getCrpProgram().getId().toString())) {
            projectFocusManager.deleteProjectFocus(projectFocus.getId());
          }
        }

        for (String programID : project.getFlagshipValue().trim().split(",")) {
          if (programID.length() > 0) {
            CrpProgram program =
              programManager.getCrpProgramById(Long.parseLong(programID.trim().replaceAll("[^0-9]", "")));
            ProjectFocus projectFocus = new ProjectFocus();
            projectFocus.setCrpProgram(program);
            projectFocus.setProject(project);
            projectFocus.setPhase(this.getActualPhase());
            if (projectDB.getProjectFocuses().stream()
              .filter(c -> c.isActive() && c.getCrpProgram().getId().longValue() == program.getId().longValue()
                && this.getActualPhase() != null && c.getPhase() != null
                && c.getPhase().getId().equals(this.getActualPhase().getId()))
              .collect(Collectors.toList()).isEmpty()) {
              projectFocus.setPhase(this.getActualPhase());
              projectFocusManager.saveProjectFocus(projectFocus);
              // This add projectFocus to generate correct auditlog.
              project.getProjectFocuses().add(projectFocus);
            }
          }

        }
      } else {
        // Delete All flagships
        for (ProjectFocus projectFocus : projectDB.getProjectFocuses().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
            && c.getCrpProgram().getProgramType() == ProgramType.FLAGSHIP_PROGRAM_TYPE.getValue()
            && c.getCrpProgram().getCrp().getId().equals(loggedCrp.getId()))
          .collect(Collectors.toList())) {
          projectFocusManager.deleteProjectFocus(projectFocus.getId());
        }
      }

      // Saving the regions
      if (project.getRegionsValue() != null && project.getRegionsValue().length() > 0) {

        List<ProjectFocus> regionsPreview = projectDB.getProjectFocuses().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
            && c.getCrpProgram().getProgramType() == ProgramType.REGIONAL_PROGRAM_TYPE.getValue()
            && c.getCrpProgram().getCrp().getId().equals(loggedCrp.getId()))
          .collect(Collectors.toList());
        for (ProjectFocus projectFocus : regionsPreview) {
          if (project.getRegionsValue() == null || project.getRegionsValue().isEmpty()
            || !project.getRegionsValue().contains(projectFocus.getCrpProgram().getId().toString())) {
            projectFocusManager.deleteProjectFocus(projectFocus.getId());
          }
        }

        for (String programID : project.getRegionsValue().trim().split(",")) {
          if (programID.length() > 0) {
            CrpProgram program = programManager.getCrpProgramById(Long.parseLong(programID.trim()));
            ProjectFocus projectFocus = new ProjectFocus();
            projectFocus.setCrpProgram(program);
            projectFocus.setProject(project);
            projectFocus.setPhase(this.getActualPhase());
            if (projectDB.getProjectFocuses().stream()
              .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
                && c.getCrpProgram().getId().longValue() == program.getId().longValue())
              .collect(Collectors.toList()).isEmpty()) {
              projectFocus.setPhase(this.getActualPhase());
              projectFocusManager.saveProjectFocus(projectFocus);
              // This add projectFocus to generate correct auditlog.
              project.getProjectFocuses().add(projectFocus);
            }
          }

        }

      } else {
        // Delete All Regions
        for (ProjectFocus projectFocus : projectDB.getProjectFocuses().stream()
          .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase())
            && c.getCrpProgram().getProgramType() == ProgramType.REGIONAL_PROGRAM_TYPE.getValue()
            && c.getCrpProgram().getCrp().getId().equals(loggedCrp.getId()))
          .collect(Collectors.toList())) {
          projectFocusManager.deleteProjectFocus(projectFocus.getId());
        }
      }


      // Removing Project Cluster Activities
      for (ProjectClusterActivity projectClusterActivity : projectDB.getProjectClusterActivities().stream()
        .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
        .collect(Collectors.toList())) {

        if (project.getClusterActivities() == null) {
          project.setClusterActivities(new ArrayList<>());
        }
        if (!project.getClusterActivities().contains(projectClusterActivity)) {
          projectClusterActivityManager.deleteProjectClusterActivity(projectClusterActivity.getId());

        }
      }
      // Add Project Cluster Activities

      if (project.getClusterActivities() != null) {
        for (ProjectClusterActivity projectClusterActivity : project.getClusterActivities()) {
          if (projectClusterActivity.getId() == null) {
            projectClusterActivity.setProject(project);
            projectClusterActivity.setPhase(this.getActualPhase());
            projectClusterActivity = projectClusterActivityManager.saveProjectClusterActivity(projectClusterActivity);
            // This add clusterActivity to generate correct auditlog.
            project.getProjectClusterActivities().add(projectClusterActivity);
          }

        }
      }


      // Removing Project Scopes

      for (ProjectScope projectLocation : projectDB.getProjectScopes().stream().filter(c -> c.isActive())
        .collect(Collectors.toList())) {

        if (project.getScopes() == null) {
          project.setScopes(new ArrayList<>());
        }
        if (!project.getScopes().contains(projectLocation)) {
          projectScopeManager.deleteProjectScope(projectLocation.getId());

        }
      }
      // Add Project Scopes

      if (project.getScopes() != null) {
        for (ProjectScope projectLocation : project.getScopes()) {
          if (projectLocation.getId() == null) {
            projectLocation.setProject(project);
            projectScopeManager.saveProjectScope(projectLocation);
            project.getProjectScopes().add(projectLocation);
          }

        }
      }


      // Removing Project Center Outcomes
      if (this.isProjectCenter(projectID)) {

        // Saving Project Center Outcomes
        if (project.getCenterOutcomes() != null && !project.getCenterOutcomes().isEmpty()) {
          // Removing Project Center Outcomes
          for (ProjectCenterOutcome projectCenterOutcome : projectDB.getProjectCenterOutcomes().stream()
            .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
            .collect(Collectors.toList())) {
            if (!project.getCenterOutcomes().contains(projectCenterOutcome)) {
              projectCenterOutcomeManager.deleteProjectCenterOutcome(projectCenterOutcome.getId());
            }
          }
          // Add Project Center Outcomes
          for (ProjectCenterOutcome projectCenterOutcome : project.getCenterOutcomes()) {
            if (projectCenterOutcome.getId() == null) {
              projectCenterOutcome.setProject(project);
              projectCenterOutcome.setPhase(this.getActualPhase());
              projectCenterOutcome = projectCenterOutcomeManager.saveProjectCenterOutcome(projectCenterOutcome);
              // This add centerOutcome to generate correct auditlog.
              project.getProjectCenterOutcomes().add(projectCenterOutcome);
            }
          }

        } else {
          // Removing All Project Center Outcomes
          for (ProjectCenterOutcome projectCenterOutcome : projectDB.getProjectCenterOutcomes().stream()
            .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
            .collect(Collectors.toList())) {
            projectCenterOutcomeManager.deleteProjectCenterOutcome(projectCenterOutcome.getId());
          }
        }
      }

      // load basic info to project
      project.getProjectInfo().setCofinancing(projectDB.getProjectInfo().isCofinancing());
      // project.setGlobal(projectDB.isGlobal());


      // Saving project and add relations we want to save on the history

      List<String> relationsName = new ArrayList<>();
      relationsName.add(APConstants.PROJECT_FOCUSES_RELATION);
      relationsName.add(APConstants.PROJECT_CLUSTER_ACTIVITIES_RELATION);
      relationsName.add(APConstants.PROJECT_SCOPES_RELATION);
      relationsName.add(APConstants.PROJECT_INFO_RELATION);

      // The management cluster never renders the cluster type select, so prepare() nulls it on POST and no form
      // parameter puts it back. administrative is read from projectDB: the form does not carry it, and project only
      // receives it from the database further down this method.
      if (Boolean.TRUE.equals(projectDB.getProjectInfo().getAdministrative())
        && this.getManagementClusterType().getId() != null) {
        ClusterType managementClusterType =
          clusterTypeManager.getClusterTypeById(this.getManagementClusterType().getId());
        if (managementClusterType != null) {
          project.getProjectInfo().setClusterType(managementClusterType);
        }
      }
      if (projectDB.getProjectInfo().getAcronym() != null) {
        project.getProjectInfo().setAcronym(projectDB.getProjectInfo().getAcronym());
      }
      if (projectDB.getAcronym() != null) {
        project.setAcronym(projectDB.getAcronym());
      }
      project.getProjectInfo().setPhase(this.getActualPhase());
      project.getProjectInfo().setProject(project);
      project.getProjectInfo().setReporting(projectDB.getProjectInfo().getReporting());
      project.getProjectInfo().setAdministrative(projectDB.getProjectInfo().getAdministrative());
      project.getProjectInfo().setLocationRegional(projectDB.getProjectInfo().getLocationRegional());
      project.getProjectInfo().setLocationGlobal(projectDB.getProjectInfo().getLocationGlobal());

      project.getProjectInfo().setModificationJustification(this.getJustification());

      project.getProjectInfo().setModifiedBy(this.getCurrentUser());

      projectInfoManagerManager.saveProjectInfo(project.getProjectInfo());

      Path path = this.getAutoSaveFilePath();
      // if is auto-save, load relations to generate auditlog correctly
      if (path.toFile().exists() && this.getCurrentUser().isAutoSave()) {
        project.getProjectInfos().add(project.getProjectInfo());
        project.getProjectFocuses()
          .addAll(projectDB.getProjectFocuses().stream()
            .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
            .collect(Collectors.toList()));
        project.getProjectClusterActivities()
          .addAll(projectDB.getProjectClusterActivities().stream()
            .filter(c -> c.isActive() && c.getPhase() != null && c.getPhase().equals(this.getActualPhase()))
            .collect(Collectors.toList()));
      }

      /**
       * The following is required because we need to update something on the @Project if we want a row created in the
       * auditlog table.
       */
      this.setModificationJustification(project);
      projectDB = projectManager.saveProject(project, this.getActionName(), relationsName, this.getActualPhase());

      // delete the section stust for budgets by coA when there is one Coa selectd to the project
      /*
       * List<ProjectClusterActivity> currentClusters =
       * projectDB.getProjectClusterActivities().stream().filter(c -> c.isActive()).collect(Collectors.toList());
       * if (currentClusters.isEmpty() || currentClusters.size() == 1) {
       * SectionStatus sectionStatus =
       * sectionStatusManager.getSectionStatusByProject(projectID, this.getCurrentCycle(), this.getCurrentCycleYear(),
       * this.getActualPhase().getUpkeep(), ProjectSectionStatusEnum.BUDGETBYCOA.getStatus());
       * if (sectionStatus != null) {
       * sectionStatusManager.deleteSectionStatus(sectionStatus.getId());
       * }
       * }
       */

      // delete the draft file if exists
      if (path.toFile().exists()) {
        path.toFile().delete();
      }

      // check if there is a url to redirect
      if (this.getUrl() == null || this.getUrl().isEmpty()) {
        // check if there are missing field
        Collection<String> messages = this.getActionMessages();
        if (!this.getInvalidFields().isEmpty()) {
          this.setActionMessages(null);
          // this.addActionMessage(Map.toString(this.getInvalidFields().toArray()));
          List<String> keys = new ArrayList<String>(this.getInvalidFields().keySet());
          for (String key : keys) {
            this.addActionMessage(key + ": " + this.getInvalidFields().get(key));
          }
        } else {
          this.addActionMessage("message:" + this.getText("saving.saved"));
        }
        return SUCCESS;
      } else {
        // No messages to next page

        this.addActionMessage("");
        this.setActionMessages(null);
        // redirect the url select by user
        return REDIRECT;
      }

    } else {
      // no permissions to edit
      return NOT_AUTHORIZED;
    }

  }


  public void setAllOwners(List<LiaisonUser> allOwners) {
    this.allOwners = allOwners;
  }

  public void setCenterOutcomes(List<CenterOutcome> centerOutcomes) {
    this.centerOutcomes = centerOutcomes;
  }


  public void setCenterPrograms(List<CrpProgram> centerPrograms) {
    this.centerPrograms = centerPrograms;
  }


  public void setClusterofActivites(List<CrpClusterOfActivity> clusterofActivites) {
    this.clusterofActivites = clusterofActivites;
  }

  public void setClusterTypes(List<ClusterType> clusterTypes) {
    this.clusterTypes = clusterTypes;
  }


  public void setFile(File file) {
    this.file = file;
  }

  public void setFileContentType(String fileContentType) {
    this.fileContentType = fileContentType;
  }


  public void setFileFileName(String fileFileName) {
    this.fileFileName = fileFileName;
  }


  public void setFileReporting(File fileReporting) {
    this.fileReporting = fileReporting;
  }


  public void setFileReportingFileName(String fileReportingFileName) {
    this.fileReportingFileName = fileReportingFileName;
  }


  public void setLiaisonInstitutions(List<LiaisonInstitution> liaisonInstitutions) {
    this.liaisonInstitutions = liaisonInstitutions;
  }


  public void setLoggedCrp(GlobalUnit loggedCrp) {
    this.loggedCrp = loggedCrp;
  }


  public void setProgramFlagships(List<CrpProgram> programFlagships) {
    this.programFlagships = programFlagships;
  }

  public void setProject(Project project) {
    this.project = project;
  }


  public void setProjectID(long projectID) {
    this.projectID = projectID;
  }


  public void setProjectScales(Map<String, String> projectScales) {
    this.projectScales = projectScales;
  }


  public void setProjectStatuses(Map<String, String> projectStatuses) {
    this.projectStatuses = projectStatuses;
  }


  public void setProjectTypes(Map<String, String> projectTypes) {
    this.projectTypes = projectTypes;
  }


  public void setRegionFlagships(List<CrpProgram> regionFlagships) {
    this.regionFlagships = regionFlagships;
  }

  public void setRegionPrograms(List<CrpProgram> regionPrograms) {
    this.regionPrograms = regionPrograms;
  }


  public void setTransaction(String transaction) {
    this.transaction = transaction;
  }

  @Override
  public void validate() {
    this.setInvalidFields(new HashMap<>());
    // if is saving call the validator to check for the missing fields
    if (save) {
      validator.validate(this, project, true);
    }
  }

}