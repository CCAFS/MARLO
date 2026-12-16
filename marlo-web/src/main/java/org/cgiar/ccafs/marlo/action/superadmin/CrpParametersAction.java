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


package org.cgiar.ccafs.marlo.action.superadmin;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.data.manager.CustomParameterManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterSectionManager;
import org.cgiar.ccafs.marlo.data.model.CustomParameter;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.ParameterCategoryEnum;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.User;
import org.cgiar.ccafs.marlo.utils.APConfig;
import org.cgiar.ccafs.marlo.utils.specificity.SpecificityMetadata;
import org.cgiar.ccafs.marlo.utils.specificity.SpecificityMetadataLoader;
import org.cgiar.ccafs.marlo.utils.specificity.SpecificityPreviewImages;
import org.cgiar.ccafs.marlo.utils.specificity.SpecificityPreviewImages.PreviewPair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.servlet.ServletContext;

import org.apache.struts2.ServletActionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Backing action for the System Admin > Parameters screen.
 * <p>
 * IMPORTANT (developers): the view (marloParameters.ftl) relabels 'crp' as 'System' for display purposes
 * only. Parameter keys are persisted and read with their original `crp_` prefix, so any database lookup,
 * {@code hasSpecificities()} / {@code specificityValue()} call or APConstants constant MUST use the stored
 * key (for example {@code crp_has_contact_point}), never the label shown in the UI.
 */
public class CrpParametersAction extends BaseAction {


  /**
   * 
   */
  private static final long serialVersionUID = 2672633110828731495L;

  private final Logger LOG = LoggerFactory.getLogger(CrpParametersAction.class);

  // GlobalUnit Manager
  private GlobalUnitManager globalUnitManager;


  private CustomParameterManager crpParameterManager;

  private ParameterManager parameterManager;
  private ParameterSectionManager parameterSectionManager;
  private List<ParameterCategoryEnum> parametersTypes;
  private List<GlobalUnit> crps;
  private SpecificityMetadata specificityMetadata;
  private Map<String, PreviewPair> previewPairs;

  private static final String PREVIEW_FOLDER = "/global/images/specificities/";

  /** Code of the group that holds the specificities without an active section (FN-003). */
  public static final String OTHER_GROUP_CODE = "other";

  /** The whole catalog, active or not, in display order; read once per request in prepare() (design 7.1). */
  private List<ParameterSection> sectionCatalog = new ArrayList<ParameterSection>();
  private Map<Long, ParameterSection> sectionsById = new HashMap<Long, ParameterSection>();
  private List<SectionGroup> sectionGroups = new ArrayList<SectionGroup>();

  /** Posted reassignments, stored key to section id (empty means none). Only keys the page marked changed (DD-5). */
  private Map<String, String> sectionAssignments = new LinkedHashMap<String, String>();

  /**
   * One group of the Specificities tab: an active section, or the closing "Other" group (FN-003). The name of an
   * active section is shown as stored (DD-2); the view labels the "Other" group from its own i18n key.
   */
  public static final class SectionGroup implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String code;
    private final String name;
    private final boolean other;

    SectionGroup(Long id, String code, String name, boolean other) {
      this.id = id;
      this.code = code;
      this.name = name;
      this.other = other;
    }

    public String getCode() {
      return code;
    }

    public Long getId() {
      return id;
    }

    public String getName() {
      return name;
    }

    public boolean isOther() {
      return other;
    }
  }

  @Inject
  public CrpParametersAction(APConfig config, GlobalUnitManager globalUnitManager,
    CustomParameterManager crpParameterManager, ParameterManager parameterManager,
    ParameterSectionManager parameterSectionManager) {

    super(config);
    this.parameterManager = parameterManager;
    this.parameterSectionManager = parameterSectionManager;
    this.globalUnitManager = globalUnitManager;
    this.crpParameterManager = crpParameterManager;
  }

  public List<GlobalUnit> getCrps() {
    return crps;
  }

  public List<ParameterCategoryEnum> getParametersTypes() {
    return parametersTypes;
  }

  /**
   * The section of a row when it is not active, so the row select can show it as a disabled "(inactive)" option
   * (design 8.1). Null when the row has no section or its section is active. Reads only the identifier of the row's
   * section, never its other properties (design 7.1, DD-7).
   */
  public ParameterSection getInactiveSectionOf(Parameter parameter) {
    ParameterSection own = this.sectionsById.get(this.getSectionIdOf(parameter));
    return own != null && !own.isActive() ? own : null;
  }

  /**
   * The id of the section the row is stored in, active or not; null when the row has none. Reads the identifier
   * only: Hibernate answers it from the proxy without a query (P-16).
   */
  public Long getSectionIdOf(Parameter parameter) {
    ParameterSection stored = parameter == null ? null : parameter.getSection();
    return stored == null ? null : stored.getId();
  }

  /**
   * The code of the group a row is shown under: its section when that section is active, otherwise "other" (FN-003).
   */
  public String getSectionCodeOf(Parameter parameter) {
    ParameterSection own = this.sectionsById.get(this.getSectionIdOf(parameter));
    return own != null && own.isActive() ? own.getCode() : OTHER_GROUP_CODE;
  }

  /** The active sections in display order, then the "Other" group; never null. */
  public List<SectionGroup> getSectionGroups() {
    return sectionGroups;
  }

  /** The posted reassignments; never null, so the binding of {@code sectionAssignments['key']} always has a map. */
  public Map<String, String> getSectionAssignments() {
    return sectionAssignments;
  }


  /**
   * Specificity metadata, read lazily and kept for this action instance only (DD-2). Never null: a missing or
   * unreadable source degrades to empty metadata. On first load, logs one WARN naming the Specificities rows on
   * screen that have no metadata entry.
   */
  public SpecificityMetadata getSpecificityMetadata() {
    if (specificityMetadata == null) {
      specificityMetadata = SpecificityMetadataLoader.load();
      this.warnSpecificitiesWithoutMetadata(specificityMetadata);
    }
    return specificityMetadata;
  }

  /**
   * The OFF and ON preview files of a stored key, present only when the folder holds exactly one image of each state
   * (FN-004, DD-3). Empty when the key has no pair.
   */
  public Optional<PreviewPair> getSpecificityPreview(String storedKey) {
    return SpecificityPreviewImages.find(this.previewPairs(), storedKey);
  }

  /**
   * Logs one WARN listing the Specificities-tab rows (category 2) whose stored key has no entry in the metadata
   * file, so a specificity that missed the required "describe it" step (SpecificityMetadataGateTest enforces it only
   * for migrations after its baseline, and not in CI) is visible in the logs. Stays silent
   * when the metadata is empty (the loader already logged an ERROR) or when no rows are loaded (POST).
   */
  private void warnSpecificitiesWithoutMetadata(SpecificityMetadata metadata) {
    if (crps == null || metadata.getKeys().isEmpty()) {
      return;
    }
    Integer specificitiesCategory = ParameterCategoryEnum.Specificities.getId();
    List<String> storedKeys = new ArrayList<>();
    for (GlobalUnit crp : crps) {
      if (crp == null || crp.getParameters() == null) {
        continue;
      }
      for (CustomParameter customParameter : crp.getParameters()) {
        Parameter parameter = customParameter == null ? null : customParameter.getParameter();
        if (parameter != null && specificitiesCategory.equals(parameter.getCategory())) {
          storedKeys.add(parameter.getKey());
        }
      }
    }
    Set<String> missing = metadata.keysWithoutEntry(storedKeys);
    if (!missing.isEmpty()) {
      LOG.warn("Specificities without metadata, shown under Other; add them to specificity-metadata.json: {}",
        missing);
    }
  }

  @Override
  public void prepare() throws Exception {

    super.prepare();
    // One query for the whole catalog, issued before parameterManager.findAll() so every section is already in the
    // session when the rows are walked (design 7.1, NF-001, P-16).
    this.indexSections(parameterSectionManager.findAll());
    crps = globalUnitManager.findAll().stream().filter(c -> c.isMarlo() && c.isActive()).collect(Collectors.toList());
    for (GlobalUnit globalUnit : crps) {

      globalUnit.setParameters(
        globalUnit.getCustomParameters().stream().filter(c -> c.isActive()).collect(Collectors.toList()));

      List<Parameter> parameters =
        parameterManager.findAll().stream()
          .filter(c -> c.getGlobalUnitType() != null && c.getGlobalUnitType().getId() != null
            && c.getGlobalUnitType().getId() == globalUnit.getGlobalUnitType().getId()
            && c.getCustomParameters().stream()
              .filter(p -> p.isActive() && p.getCrp().getId().equals(globalUnit.getId())).collect(Collectors.toList())
              .isEmpty())
          .collect(Collectors.toList());

      for (Parameter parameter : parameters) {
        CustomParameter customParameter = new CustomParameter();
        customParameter.setParameter(parameter);
        customParameter.setValue(parameter.getDefaultValue());
        globalUnit.getParameters().add(customParameter);

      }
    }

    parametersTypes = Arrays.asList(ParameterCategoryEnum.values());
    parametersTypes.sort((p1, p2) -> p1.getId().compareTo(p2.getId()) * -1);

    // On a POST the lists built above are emptied so that only the rows the page posts bind into them (DD-5, P-6):
    // the managed CustomParameter and Parameter objects must not stay reachable by a request parameter.
    if (this.isHttpPost()) {
      for (GlobalUnit crp : crps) {
        if (crp.getParameters() != null) {
          crp.getParameters().clear();
        }
      }
    }
  }


  /**
   * Saves the Parameters screen. The whole save is POST-only and Super Admin-only (SEC-001, owner decision
   * 2026-12-15): any other request is refused before a manager is touched, so no link or image tag can write the
   * custom parameters or reassign a section. The method test is the one of {@link SpecificitySectionsAction}.
   */
  @Override
  public String save() {
    if (this.canAccessSuperAdmin() && SpecificitySectionsAction.isWriteAllowed(this.getRequest().getMethod())) {

      for (GlobalUnit globalUnit : crps) {

        if (globalUnit.getParameters() == null) {
          globalUnit.setParameters(new ArrayList<CustomParameter>());
        }
        GlobalUnit globalUnitDB = globalUnitManager.getGlobalUnitById(globalUnit.getId());
        // long globalUnitTypeId = globalUnit = globalUnitDB.getGlobalUnitType().getId();
        for (CustomParameter customParameter : globalUnitDB.getCustomParameters().stream().filter(c -> c.isActive())
          .collect(Collectors.toList())) {
          if (!globalUnit.getParameters().contains(customParameter)) {
            LOG.debug("CRP Parameter key: " + customParameter.getParameter().getKey());
            crpParameterManager.deleteCustomParameter(customParameter.getId());
          }
        }

        for (CustomParameter customParameterClient : globalUnit.getParameters()) {

          if (customParameterClient != null) {
            if (customParameterClient.getId() == null || customParameterClient.getId().intValue() == -1) {
              customParameterClient.setId(null);
              customParameterClient.setCrp(globalUnitDB);

              Parameter parameterDB = parameterManager.getParameterById(customParameterClient.getParameter().getId());

              customParameterClient.setParameter(parameterDB);
              customParameterClient = crpParameterManager.saveCustomParameter(customParameterClient);
            } else {
              CustomParameter customParameterDb =
                crpParameterManager.getCustomParameterById(customParameterClient.getId());
              // Parameter parameterDB =
              // // parameterManager.getParameterByKey(parameter.getParameter().getKey(), globalUnitTypeId);
              // parameterManager.getParameterById(customParameterClient.getParameter().getId());
              // customParameterDb.setParameter(parameterDB);
              customParameterDb.setValue(customParameterClient.getValue());
              customParameterDb = crpParameterManager.saveCustomParameter(customParameterDb);
            }

          }
        }


      }

      this.applySectionAssignments(this.getCurrentUser());

      this.addActionMessage("message:" + this.getText("saving.saved"));
      return SUCCESS;
    } else {
      LOG.warn("Parameters save refused: the user is not a Super Admin or the request is not a POST.");
      return NOT_AUTHORIZED;
    }
  }


  public void setCrps(List<GlobalUnit> crps) {
    this.crps = crps;
  }

  public void setSectionAssignments(Map<String, String> sectionAssignments) {
    this.sectionAssignments = sectionAssignments == null ? new LinkedHashMap<String, String>() : sectionAssignments;
  }


  public void setParametersTypes(List<ParameterCategoryEnum> parametersTypes) {
    this.parametersTypes = parametersTypes;
  }

  /**
   * Keeps the catalog and builds the groups: the active sections in the order they come, then "Other" (design 7.1).
   * An inactive section never becomes a group, so its rows fall to "Other".
   */
  void indexSections(List<ParameterSection> catalog) {
    sectionCatalog = catalog == null ? new ArrayList<ParameterSection>() : new ArrayList<ParameterSection>(catalog);
    sectionsById = new HashMap<Long, ParameterSection>();
    sectionGroups = new ArrayList<SectionGroup>();
    for (ParameterSection section : sectionCatalog) {
      if (section == null || section.getId() == null) {
        continue;
      }
      sectionsById.put(section.getId(), section);
      if (section.isActive()) {
        sectionGroups.add(new SectionGroup(section.getId(), section.getCode(), section.getName(), false));
      }
    }
    sectionGroups.add(new SectionGroup(null, OTHER_GROUP_CODE, null, true));
  }

  /**
   * Applies the posted section reassignments (FN-008...FN-010, SEC-001). Every entry is checked first and none is
   * written until all were checked: the value must be blank (no section) or a number, the key must belong to a
   * specificity, and the target must be no section or an active section of the catalog read in prepare(). An entry that
   * fails a check is skipped, logged at WARN by key only, and does not stop the others. A runtime failure of a write
   * is not caught: the Save is one unit and rolls back whole (design 7.1, W-1).
   *
   * @param user the Super Admin that saves; it signs the history rows.
   * @return how many keys were handed to the manager.
   */
  int applySectionAssignments(User user) {
    if (sectionAssignments == null || sectionAssignments.isEmpty()) {
      return 0;
    }
    if (user == null) {
      LOG.warn("Section reassignments ignored: there is no user in the session.");
      return 0;
    }

    Set<String> specificityKeys = this.specificityKeys();
    Set<Long> activeIds = new HashSet<Long>();
    for (ParameterSection section : sectionCatalog) {
      if (section != null && section.getId() != null && section.isActive()) {
        activeIds.add(section.getId());
      }
    }

    Map<String, Long> accepted = new LinkedHashMap<String, Long>();
    for (Map.Entry<String, String> entry : sectionAssignments.entrySet()) {
      String key = entry.getKey();
      String rawValue = entry.getValue();
      Long sectionId = null;
      if (rawValue != null && !rawValue.trim().isEmpty()) {
        try {
          sectionId = Long.valueOf(rawValue.trim());
        } catch (NumberFormatException e) {
          LOG.warn("Section reassignment skipped, the section id is not a number. Key: {}", key);
          continue;
        }
      }
      if (key == null || !specificityKeys.contains(key)) {
        LOG.warn("Section reassignment skipped, the key is not a specificity. Key: {}", key);
        continue;
      }
      if (sectionId != null && !activeIds.contains(sectionId)) {
        LOG.warn("Section reassignment skipped, the section is unknown or inactive. Key: {}", key);
        continue;
      }
      accepted.put(key, sectionId);
    }

    for (Map.Entry<String, Long> entry : accepted.entrySet()) {
      parameterManager.reassignSection(entry.getKey(), entry.getValue(), user);
    }
    return accepted.size();
  }

  /** The stored keys of the Specificities tab (category 2); never null. */
  private Set<String> specificityKeys() {
    Set<String> keys = new HashSet<String>();
    Integer specificitiesCategory = ParameterCategoryEnum.Specificities.getId();
    List<Parameter> all = parameterManager.findAll();
    if (all != null) {
      for (Parameter parameter : all) {
        if (parameter != null && parameter.getKey() != null && specificitiesCategory.equals(parameter.getCategory())) {
          keys.add(parameter.getKey());
        }
      }
    }
    return keys;
  }

  /**
   * Lists the preview folder once per action instance and pairs its files by key. A null context or listing means
   * no previews and no error.
   */
  private Map<String, PreviewPair> previewPairs() {
    if (previewPairs == null) {
      List<String> names = new ArrayList<String>();
      ServletContext context = ServletActionContext.getServletContext();
      Set<String> paths = context == null ? null : context.getResourcePaths(PREVIEW_FOLDER);
      if (paths != null) {
        for (String path : paths) {
          if (path != null && !path.endsWith("/")) {
            names.add(path.substring(path.lastIndexOf('/') + 1));
          }
        }
      }
      previewPairs = SpecificityPreviewImages.pair(names);
    }
    return previewPairs;
  }
}
