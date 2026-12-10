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
import org.cgiar.ccafs.marlo.data.manager.ExpectedStudyProjectManager;
import org.cgiar.ccafs.marlo.data.manager.FeedbackQACommentManager;
import org.cgiar.ccafs.marlo.data.manager.FeedbackQACommentableFieldsManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectExpectedStudyInfoManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectExpectedStudyManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectExpectedStudyTagManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectManager;
import org.cgiar.ccafs.marlo.data.manager.SectionStatusManager;
import org.cgiar.ccafs.marlo.data.manager.StudyTypeManager;
import org.cgiar.ccafs.marlo.data.model.ExpectedStudyProject;
import org.cgiar.ccafs.marlo.data.model.FeedbackQAComment;
import org.cgiar.ccafs.marlo.data.model.FeedbackStatusEnum;
import org.cgiar.ccafs.marlo.data.model.GeneralStatus;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectExpectedStudy;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.ProjectExpectedStudyInfo;
import org.cgiar.ccafs.marlo.data.model.ProjectExpectedStudyTag;
import org.cgiar.ccafs.marlo.data.model.ProjectInfo;
import org.cgiar.ccafs.marlo.data.model.SectionStatus;
import org.cgiar.ccafs.marlo.data.model.StudyType;
import org.cgiar.ccafs.marlo.security.Permission;
import org.cgiar.ccafs.marlo.utils.APConfig;
import org.cgiar.ccafs.marlo.utils.ExpectedStudyDrafts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author Hermes Jiménez - CIAT/CCAFS
 */
public class ProjectExpectedStudiesListAction extends BaseAction {

  private static final long serialVersionUID = 5533305942651533875L;
  // The year and tag an OICR had before "Continue", kept for the list's Undo ("expectedID:year:tagID")
  private static final String CONTINUE_UNDO_KEY = "studyContinueUndo";
  // A2-2747: the title sent by the list's "Add an OICR" dialog, and its limit (as ProjectExpectedStudiesValidator)
  private static final String NEW_TITLE_PARAM = "title";
  private static final int NEW_TITLE_MAX_WORDS = 30;
  private final Logger logger = LoggerFactory.getLogger(ProjectExpectedStudiesListAction.class);

  // Managers
  private SectionStatusManager sectionStatusManager;
  private ProjectManager projectManager;
  private ProjectExpectedStudyManager projectExpectedStudyManager;
  private ProjectExpectedStudyInfoManager projectExpectedStudyInfoManager;
  private StudyTypeManager studyTypeManager;
  private ExpectedStudyProjectManager expectedStudyProjectManager;
  private FeedbackQACommentableFieldsManager feedbackQACommentableFieldsManager;
  private FeedbackQACommentManager commentManager;
  private ProjectExpectedStudyTagManager projectExpectedStudyTagManager;


  // Parameters or Variables
  private List<ProjectExpectedStudy> nonProjectStudies;
  private List<ProjectExpectedStudy> myNonProjectStudies;
  private List<ProjectExpectedStudy> projectStudies;
  private List<ProjectExpectedStudy> projectOldStudies;
  private Project project;
  private List<Integer> allYears;
  private long projectID;
  private long expectedID;
  private GlobalUnit loggedCrp;
  private String justification;


  @Inject
  public ProjectExpectedStudiesListAction(APConfig config, SectionStatusManager sectionStatusManager,
    ProjectManager projectManager, ProjectExpectedStudyManager projectExpectedStudyManager,
    ProjectExpectedStudyInfoManager projectExpectedStudyInfoManager, StudyTypeManager studyTypeManager,
    ExpectedStudyProjectManager expectedStudyProjectManager,
    ProjectExpectedStudyTagManager projectExpectedStudyTagManager,
    FeedbackQACommentableFieldsManager feedbackQACommentableFieldsManager, FeedbackQACommentManager commentManager) {
    super(config);
    this.sectionStatusManager = sectionStatusManager;
    this.projectManager = projectManager;
    this.projectExpectedStudyManager = projectExpectedStudyManager;
    this.projectExpectedStudyInfoManager = projectExpectedStudyInfoManager;
    this.studyTypeManager = studyTypeManager;
    this.expectedStudyProjectManager = expectedStudyProjectManager;
    this.feedbackQACommentableFieldsManager = feedbackQACommentableFieldsManager;
    this.commentManager = commentManager;
    this.projectExpectedStudyTagManager = projectExpectedStudyTagManager;
  }

  @Override
  public String add() {
    // A2-2747: a cluster OICR is created only from the "Add an OICR" dialog, with its title. A click alone must not
    // leave an empty OICR behind, so a missing or too long title creates nothing and the list is shown again.
    String title = StringUtils.trimToNull(this.getRequest().getParameter(NEW_TITLE_PARAM));
    if (project != null && (title == null || title.split("\\s+").length > NEW_TITLE_MAX_WORDS)) {
      return INPUT;
    }

    ProjectExpectedStudy projectExpectedStudy = new ProjectExpectedStudy();

    if (project != null) {
      projectExpectedStudy.setProject(project);
    }

    projectExpectedStudy.setModificationJustification("");
    projectExpectedStudy.setYear(this.getActualPhase().getYear());

    projectExpectedStudy = projectExpectedStudyManager.saveProjectExpectedStudy(projectExpectedStudy);

    /*
     * ProjectExpectedStudyInfo projectExpectedStudyInfo = new ProjectExpectedStudyInfo(this.getActualPhase(),
     * projectExpectedStudy, "", "", "", "", "", "", "", "", "", "", "", "", "", this.getActualPhase().getYear());
     */

    ProjectExpectedStudyInfo projectExpectedStudyInfo = new ProjectExpectedStudyInfo();
    projectExpectedStudyInfo.setPhase(this.getActualPhase());
    projectExpectedStudyInfo.setProjectExpectedStudy(projectExpectedStudy);
    projectExpectedStudyInfo.setYear(this.getActualPhase().getYear());
    projectExpectedStudyInfo.setIsContribution(true);
    if (title != null) {
      projectExpectedStudyInfo.setTitle(title);
    }

    try {
      projectExpectedStudyInfo.setTag(this.projectExpectedStudyTagManager.getProjectExpectedStudyTagById(1));
    } catch (Exception e) {
      logger.error("Error getting tag", e);
    }
    // when a project expected study is created, it is assigned by default status 2 = On going
    GeneralStatus status = new GeneralStatus();
    status.setId(new Long(2));
    projectExpectedStudyInfo.setStatus(status);

    long studyTypeID = -1;
    try {
      studyTypeID =
        Integer.parseInt(StringUtils.trim(this.getRequest().getParameter(APConstants.STUDY_TYPE_REQUEST_ID)));
      StudyType studyType = studyTypeManager.getStudyTypeById(studyTypeID);
      projectExpectedStudyInfo.setStudyType(studyType);
    } catch (Exception e) {
      studyTypeID = -1;
    }

    projectExpectedStudyInfoManager.saveProjectExpectedStudyInfo(projectExpectedStudyInfo);

    expectedID = projectExpectedStudy.getId();

    if (expectedID > 0) {
      return SUCCESS;
    }

    return INPUT;
  }

  /*
   * @Override
   * public String delete() {
   * ProjectExpectedStudy projectExpectedStudyBD = projectExpectedStudyManager.getProjectExpectedStudyById(expectedID);
   * if (projectExpectedStudyBD.getSectionStatuses() != null) {
   * for (SectionStatus sectionStatus : projectExpectedStudyBD.getSectionStatuses()) {
   * sectionStatusManager.deleteSectionStatus(sectionStatus.getId());
   * }
   * }
   * projectExpectedStudyBD.setModificationJustification(justification);
   * projectExpectedStudyManager.deleteProjectExpectedStudy(projectExpectedStudyBD.getId());
   * return SUCCESS;
   * }
   */

  @Override
  public String delete() {
    // if (project.getExpectedStudies() != null) {
    if (project != null) {
      if (projectStudies != null) {
        // for (ProjectExpectedStudy projectStudy : project.getExpectedStudies()) {
        for (ProjectExpectedStudy projectStudy : projectStudies) {
          // A2-2743: only the owner cluster, with edit rights on the OICR, removes it. A cluster it is shared with
          // sees it in this list too, but removing it there would remove it for the owner and every other cluster.
          boolean ownedByThisCluster =
            projectStudy.getProject() != null && project.getId().equals(projectStudy.getProject().getId());
          if (projectStudy.getId().longValue() == expectedID && ownedByThisCluster && this.isCanEdit()) {
            ProjectExpectedStudy projectExpectedBD =
              projectExpectedStudyManager.getProjectExpectedStudyById(expectedID);
            for (SectionStatus sectionStatus : projectExpectedBD.getSectionStatuses()) {
              sectionStatusManager.deleteSectionStatus(sectionStatus.getId());
            }

            projectStudy.setModificationJustification(justification);
            projectExpectedStudyManager.deleteProjectExpectedStudy(projectStudy.getId());
          }
        }
      }
    } else {
      for (ProjectExpectedStudy projectStudy : myNonProjectStudies) {
        if (projectStudy.getId().longValue() == expectedID) {
          ProjectExpectedStudy projectExpectedBD = projectExpectedStudyManager.getProjectExpectedStudyById(expectedID);
          for (SectionStatus sectionStatus : projectExpectedBD.getSectionStatuses()) {
            sectionStatusManager.deleteSectionStatus(sectionStatus.getId());
          }

          projectStudy.setModificationJustification(justification);
          projectExpectedStudyManager.deleteProjectExpectedStudy(projectStudy.getId());
        }
      }
    }

    return SUCCESS;
  }

  /**
   * A2-2743: "Continue in {year}" on the cluster list. An OICR this cluster owns, from an earlier report year and
   * still On-going (2) or Extended (4), moves to the current report year, the change the form makes when the year is
   * set by hand. The tag follows validateOICRTag (ProjectExpectedStudiesAction): the maturity does not change here,
   * so a "New OICR" (1) becomes "Updated OICR (same level of maturity)" (2); 2, 3 and no tag stay as they are.
   * The previous year and tag stay in the session for undoContinueStudy(). The info manager saves the phase and
   * replicates it forward, as the form's save does.
   */
  public String continueStudy() {
    final ProjectExpectedStudy study = this.findOwnedStudy(projectOldStudies);
    final Phase phase = this.getActualPhase();
    final ProjectExpectedStudyInfo info = (study == null) ? null : study.getProjectExpectedStudyInfo(phase);
    final int cycleYear = this.getCurrentCycleYear();
    final Long statusId = ((info == null) || (info.getStatus() == null)) ? null : info.getStatus().getId();
    if ((info == null) || (info.getYear() == null) || (info.getYear().intValue() >= cycleYear) || (statusId == null)
      || ((statusId.longValue() != 2L) && (statusId.longValue() != 4L))) {
      return SUCCESS;
    }

    final Long previousTagId = (info.getTag() == null) ? null : info.getTag().getId();
    this.getSession().put(CONTINUE_UNDO_KEY,
      expectedID + ":" + info.getYear() + ":" + ((previousTagId == null) ? "" : previousTagId.toString()));

    final boolean manualTag =
      this.canAccessSuperAdmin() && this.hasSpecificities(APConstants.OICR_TAG_FIELD_MANUAL_MANAGE_ACTIVE);
    ProjectExpectedStudyTag tag = info.getTag();
    if (!manualTag && (previousTagId != null) && (previousTagId.longValue() == 1L)) {
      tag = this.projectExpectedStudyTagManager.getProjectExpectedStudyTagById(2L);
    }
    this.projectExpectedStudyInfoManager.saveYearAndTag(info, cycleYear, tag);
    return SUCCESS;
  }

  /**
   * The OICR among the given ones whose id is expectedID, if this cluster owns it and the user can edit it in an
   * open phase. canEdit alone is not enough: EditExpectedStudyInterceptor grants it to an admin in a closed phase.
   */
  private ProjectExpectedStudy findOwnedStudy(List<ProjectExpectedStudy> studies) {
    final Phase phase = this.getActualPhase();
    if ((project == null) || (studies == null) || !this.isCanEdit() || (phase == null)
      || !Boolean.TRUE.equals(phase.getEditable())) {
      return null;
    }
    for (final ProjectExpectedStudy study : studies) {
      if ((study != null) && (study.getId() != null) && (study.getId().longValue() == expectedID)
        && (study.getProject() != null) && project.getId().equals(study.getProject().getId())) {
        return study;
      }
    }
    return null;
  }

  /**
   * Undo of continueStudy(), from the list's toast: restores the year and tag it saved in the session, for that same
   * OICR only, while it is still in the current report year.
   */
  public String undoContinueStudy() {
    final Object saved = this.getSession().remove(CONTINUE_UNDO_KEY);
    final String[] parts = (saved == null) ? new String[0] : saved.toString().split(":", -1);
    if ((parts.length != 3) || !parts[0].equals(String.valueOf(expectedID))) {
      return SUCCESS;
    }
    final ProjectExpectedStudy study = this.findOwnedStudy(projectStudies);
    final Phase phase = this.getActualPhase();
    final ProjectExpectedStudyInfo info = (study == null) ? null : study.getProjectExpectedStudyInfo(phase);
    if ((info == null) || (info.getYear() == null) || (info.getYear().intValue() != this.getCurrentCycleYear())) {
      return SUCCESS;
    }
    try {
      final ProjectExpectedStudyTag tag = parts[2].isEmpty() ? null
        : this.projectExpectedStudyTagManager.getProjectExpectedStudyTagById(Long.parseLong(parts[2]));
      this.projectExpectedStudyInfoManager.saveYearAndTag(info, Integer.valueOf(parts[1]), tag);
    } catch (final NumberFormatException e) {
      logger.warn("Could not undo the continue of OICR {}: {}", expectedID, saved);
    }
    return SUCCESS;
  }

  @Override
  public List<Integer> getAllYears() {
    return allYears;
  }


  public void getCommentStatuses() {

    try {
      if (projectStudies != null && !projectStudies.isEmpty()) {

        // Set the comment status in each project outcome
        for (ProjectExpectedStudy study : projectStudies) {
          int answeredComments = 0, totalComments = 0;
          try {
            List<FeedbackQAComment> comments = new ArrayList<>();
            if (study != null && study.getId() != null) {

              comments =
                commentManager.getFeedbackQACommentsByPhaseAndParentId(this.getActualPhase().getId(), study.getId());

              if (comments != null && !comments.isEmpty()) {
                totalComments += comments.size();
                List<FeedbackQAComment> filteredComments = comments.stream().filter(f -> {
                  Long statusId = f.getFeedbackStatus() != null ? f.getFeedbackStatus().getId() : null;
                  boolean isDisagreedOrClarificationNeeded =
                    statusId != null && (statusId.equals(Long.valueOf(FeedbackStatusEnum.Disagreed.getStatusId()))
                      || statusId.equals(Long.valueOf(FeedbackStatusEnum.ClarificatioNeeded.getStatusId())));
                  boolean isAgreed =
                    statusId != null && statusId.equals(Long.valueOf(FeedbackStatusEnum.Agreed.getStatusId()));

                  return (isDisagreedOrClarificationNeeded && f.getFeedbackReplies() != null
                    && !f.getFeedbackReplies().isEmpty()) || isAgreed;
                }).collect(Collectors.toList());

                answeredComments += filteredComments.size();
              }
            }


            study.setCommentStatus(answeredComments + "/" + totalComments);

            if (study.getCommentStatus() == null
              || (study.getCommentStatus() != null && study.getCommentStatus().isEmpty())) {
              study.setCommentStatus(0 + "/" + 0);
            }
          } catch (Exception e) {
            study.setCommentStatus(0 + "/" + 0);

          }
        }
      }
    } catch (Exception e) {
      logger.error("Could not get the feedback comments info of the study list", e);
    }
  }

  public long getExpectedID() {
    return expectedID;
  }


  @Override
  public String getJustification() {
    return justification;
  }

  public List<ProjectExpectedStudy> getMyNonProjectStudies() {
    return myNonProjectStudies;
  }


  public List<ProjectExpectedStudy> getNonProjectStudies() {
    return nonProjectStudies;
  }

  public Project getProject() {
    return project;
  }


  public long getProjectID() {
    return projectID;
  }

  public List<ProjectExpectedStudy> getProjectOldStudies() {
    return projectOldStudies;
  }

  public List<ProjectExpectedStudy> getProjectStudies() {
    return projectStudies;
  }


  /**
   * A2-2747: drops the OICRs that "Add an OICR" created but nobody ever saved, so they neither show as "Not defined"
   * rows nor count. The current user's own drafts are also removed once they are old enough that no open form can
   * still be using them.
   *
   * @param studies the studies loaded for the list
   * @return the studies without unsaved drafts
   */
  private List<ProjectExpectedStudy> withoutUnsavedDrafts(List<ProjectExpectedStudy> studies) {
    if (studies == null || studies.isEmpty()) {
      return studies;
    }
    Date now = new Date();
    List<ProjectExpectedStudy> kept = new ArrayList<>();
    for (ProjectExpectedStudy study : studies) {
      if (!ExpectedStudyDrafts.isUnsavedDraft(study, this.getActualPhase())) {
        kept.add(study);
      } else if (ExpectedStudyDrafts.isRemovableDraft(study, this.getActualPhase(), this.getCurrentUser(), now)) {
        try {
          projectExpectedStudyManager.deleteProjectExpectedStudy(study.getId());
        } catch (Exception e) {
          logger.error("Could not remove the unsaved OICR draft {}", study.getId(), e);
        }
      }
    }
    return kept;
  }

  @Override
  public void prepare() throws Exception {
    loggedCrp = (GlobalUnit) this.getSession().get(APConstants.SESSION_CRP);
    this.setPhaseID(this.getActualPhase().getId());

    try {
      projectID = Integer.parseInt(StringUtils.trim(this.getRequest().getParameter(APConstants.PROJECT_REQUEST_ID)));
      project = projectManager.getProjectById(projectID);
      allYears = project.getProjecInfoPhase(this.getActualPhase()).getAllYears();
    } catch (Exception e) {
      project = null;
    }


    if (project != null) {

      List<ProjectExpectedStudy> allProjectStudies = new ArrayList<ProjectExpectedStudy>();

      // Load Studies
      List<ProjectExpectedStudy> studies = project.getProjectExpectedStudies().stream()
        .filter(c -> c.isActive() && c.getProjectExpectedStudyInfo(this.getActualPhase()) != null)
        .collect(Collectors.toList());
      studies = this.withoutUnsavedDrafts(studies);
      if (studies != null && !studies.isEmpty()) {
        allProjectStudies.addAll(studies);
      }

      // Load Shared studies
      List<ExpectedStudyProject> expectedStudyProject =
        this.expectedStudyProjectManager.getByProjectAndPhase(project.getId(), this.getPhaseID()) != null
          ? this.expectedStudyProjectManager.getByProjectAndPhase(project.getId(), this.getPhaseID()).stream()
            .filter(px -> px.isActive() && px.getProjectExpectedStudy().isActive()
              && px.getProjectExpectedStudy().getProjectExpectedStudyInfo(this.getActualPhase()) != null)
            .collect(Collectors.toList())
          : Collections.emptyList();
      if (expectedStudyProject != null && !expectedStudyProject.isEmpty()) {
        for (ExpectedStudyProject expectedStudy : expectedStudyProject) {
          if (!allProjectStudies.contains(expectedStudy.getProjectExpectedStudy())) {
            allProjectStudies.add(expectedStudy.getProjectExpectedStudy());
          }
        }
      }

      if (allProjectStudies != null && !allProjectStudies.isEmpty()) {
        // Editable project studies: Current cycle year-1 will be editable except Complete and Cancelled.
        // Every study of the current cycle year will be editable
        projectStudies = new ArrayList<ProjectExpectedStudy>();
        projectStudies = allProjectStudies.stream()
          .filter(ps -> ps.getProjectExpectedStudyInfo().getYear() != null
            && ps.getProjectExpectedStudyInfo().getStatus() != null
            && ps.getProjectExpectedStudyInfo().getYear() >= this.getCurrentCycleYear())
          .collect(Collectors.toList());


        // Non Editable project studies
        projectOldStudies = new ArrayList<ProjectExpectedStudy>();
        if (projectStudies == null || projectStudies.isEmpty()) {
          projectOldStudies.addAll(allProjectStudies);
        } else {
          for (ProjectExpectedStudy projectExpectedStudy : allProjectStudies) {
            List<ProjectExpectedStudy> studiesFiltered = projectStudies.stream()
              .filter(ps -> ps.getId().equals(projectExpectedStudy.getId())).collect(Collectors.toList());
            if (studiesFiltered == null || studiesFiltered.isEmpty()) {
              projectOldStudies.add(projectExpectedStudy);
            }
          }
        }
      }
    } else {
      nonProjectStudies = new ArrayList<>();
      List<ProjectExpectedStudy> expectedStudies = new ArrayList<>(projectExpectedStudyManager.findAll().stream()
        .filter(s -> s.isActive() && s.getProject() == null).collect(Collectors.toList()));
      expectedStudies = new ArrayList<>(this.withoutUnsavedDrafts(expectedStudies));
      for (ProjectExpectedStudy projectExpectedStudy : expectedStudies) {
        if (projectExpectedStudy.getProjectExpectedStudyInfo(this.getActualPhase()) != null) {
          nonProjectStudies.add(projectExpectedStudy);
        }
      }
      myNonProjectStudies = new ArrayList<>();

      if (!nonProjectStudies.isEmpty()) {
        if (this.canAccessSuperAdmin() || this
          .hasPermission(this.generatePermission(Permission.STUDIES_FULL_EDIT_PERMISSION, loggedCrp.getAcronym()))) {

          for (ProjectExpectedStudy projectExpectedStudy : expectedStudies) {
            if (projectExpectedStudy.getProjectExpectedStudyInfo(this.getActualPhase()) != null) {
              nonProjectStudies.remove(projectExpectedStudy);
              myNonProjectStudies.add(projectExpectedStudy);
            }
          }

        } else {

          for (ProjectExpectedStudy projectExpectedStudy : expectedStudies) {
            if (projectExpectedStudy.getProjectExpectedStudyInfo(this.getActualPhase()) != null) {
              if (projectExpectedStudy.getCreatedBy().getId().equals(this.getCurrentUser().getId())) {
                nonProjectStudies.remove(projectExpectedStudy);
                myNonProjectStudies.add(projectExpectedStudy);
              }
            }
          }

          expectedStudies = new ArrayList<>(
            projectExpectedStudyManager.getUserStudies(this.getCurrentUser().getId(), loggedCrp.getAcronym()).stream()
              .filter(e -> e.isActive()).collect(Collectors.toList()));
          for (ProjectExpectedStudy projectExpectedStudy : expectedStudies) {
            if (nonProjectStudies.contains(projectExpectedStudy)) {
              nonProjectStudies.remove(projectExpectedStudy);
              myNonProjectStudies.add(projectExpectedStudy);
            }
          }
        }
      }
    }

    ProjectInfo projectInfo = new ProjectInfo();
    if (projectStudies != null) {
      for (ProjectExpectedStudy study : projectStudies) {
        if (study.getProject() != null && study.getProject().getProjecInfoPhase(this.getActualPhase()) != null) {
          projectInfo = study.getProject().getProjecInfoPhase(this.getActualPhase());
        }
        if (projectInfo != null) {
          study.getProject().setProjectInfo(projectInfo);
        }
      }
    }
    if (projectOldStudies != null) {
      for (ProjectExpectedStudy studyOld : projectOldStudies) {
        if (studyOld.getProject() != null && studyOld.getProject().getProjecInfoPhase(this.getActualPhase()) != null) {
          projectInfo = studyOld.getProject().getProjecInfoPhase(this.getActualPhase());
        }
        if (projectInfo != null) {
          studyOld.getProject().setProjectInfo(projectInfo);
        }
      }
    }
    if (this.hasSpecificities(this.feedbackModule())) {
      this.getCommentStatuses();
    }

  }


  public void setAllYears(List<Integer> allYears) {
    this.allYears = allYears;
  }

  public void setExpectedID(long expectedID) {
    this.expectedID = expectedID;
  }

  @Override
  public void setJustification(String justification) {
    this.justification = justification;
  }

  public void setMyNonProjectStudies(List<ProjectExpectedStudy> myNonProjectStudies) {
    this.myNonProjectStudies = myNonProjectStudies;
  }

  public void setNonProjectStudies(List<ProjectExpectedStudy> nonProjectStudies) {
    this.nonProjectStudies = nonProjectStudies;
  }

  public void setProject(Project project) {
    this.project = project;
  }

  public void setProjectID(long projectID) {
    this.projectID = projectID;
  }

  public void setProjectOldStudies(List<ProjectExpectedStudy> projectOldStudies) {
    this.projectOldStudies = projectOldStudies;
  }

  public void setProjectStudies(List<ProjectExpectedStudy> projectStudies) {
    this.projectStudies = projectStudies;
  }


}
