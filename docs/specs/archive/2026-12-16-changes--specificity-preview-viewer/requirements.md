# Specificity Preview Viewer — Requirements

**Spec ID:** CHG-SPECVIEW-001
**Status:** Approved (2026-12-16)
**Owner:** IBD Team
**Last Updated:** 2026-12-16
**Related specs:** archived `changes/specificity-previews` (CHG-SPECPREV-001, the preview panel) and
`changes/specificity-tab-simplify` (CHG-SPECSIMP-001, FN-008 posted field set)
**Companion docs:** docs/specs/domain/parameters/agent-context.md

> **Answer first.** A super admin can open the OFF / ON preview of a specificity at full size, side by side, without
> leaving the Parameters page. Nothing about saving changes.

## Document Control

| Field | Value |
|---|---|
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Lite |
| Approval Mode | gated |
| Origin | Escalated from `/akili-quick specificity-preview-viewer` by its triviality gate (behaviour + ~80–100 LOC), user decision 2026-12-16 |
| Branch | `feature/specificity-previews` (same QA cycle as SPECPREV, SPECSECT, SUPREDES, SPECSIMP) |

## Executive Summary

The preview panel shows each screenshot at most 480 px wide (`superadmin.css:799`, `.spec-preview-img
{ max-width: 480px }`), while the files are 834–1121 px wide (`file global/images/specificities/*`). The thumbnails are
too small to read, and nothing lets the user enlarge them (`marloParameters.ftl:329,333`: a bare `<img>`, no link).

## Glossary

| Term | Meaning |
|---|---|
| Thumbnail | The OFF or ON image inside the row's preview panel |
| Viewer | The enlarged view of one specificity's OFF and ON images, shown over the page |

## System Context & Scope

- **In scope:** the preview panel of the Specificities tab (`superadmin/marloParameters.ftl`) and its JS / CSS.
- **Out of scope:** the images themselves, which keys have a preview, the Settings and Roles tabs, any save path.

## Stakeholders / Personas

Super admin (PRD §3): decides whether to turn a specificity on and needs to read what changes on screen.

## Functional Requirements

### FN-001 — Open the viewer from a thumbnail

The system SHALL open the viewer when the user activates either thumbnail (click, Enter).

#### Scenario: Open from the ON thumbnail

- GIVEN a row whose preview panel is open
- WHEN the user activates the ON thumbnail
- THEN the viewer shows that specificity's OFF and ON images, each labelled, each at its natural size up to the
  viewport (about 95 % of its width and height), side by side on wide screens and stacked on narrow ones
- AND the page behind does not scroll and cannot be reached by Tab while the viewer is open
- BUT it must NOT navigate away from the Parameters page, and must NOT change any form value or the dirty state
- AND IT MUST show the images of the row that was activated, never another row's

### FN-002 — Close the viewer

The system SHALL close the viewer with a Close button, the Esc key, and a click outside the images.

#### Scenario: Close with Esc

- GIVEN the viewer is open
- WHEN the user presses Esc
- THEN the viewer closes and keyboard focus returns to the thumbnail that opened it
- BUT Esc must NOT reach the page's own key handlers (the section editor's Esc, the group and block toggles); it
  only closes the viewer
- AND IT MUST NOT change the dirty state by opening or closing

A section editor that is open when the user activates a thumbnail is confirmed by its existing "leave the editor"
rule before the viewer opens (amended 2026-12-16 at design, P-2): the viewer does not change that rule.

### FN-003 — Works without the script

The system SHALL keep each thumbnail a link to its original image file, so that without JavaScript (or with a modified
click such as Ctrl/Cmd-click or middle click) the image opens at full size in a new tab.

### FN-004 — Posted field set unchanged

The system SHALL post exactly the same fields as before: hash `f39d3699b5c9db3b`, 1,707 controls, measured with the
CHG-SPECSIMP-001 serializer on a fresh load with the same data.

- BUT the viewer must NOT add a named, enabled control to the form, and must NOT re-index `crps[i].parameters[j]`.

## Non-Functional Requirements

| ID | Requirement |
|---|---|
| NF-001 | New CSS selectors are scoped (`.crpParameters` or a viewer-specific root class); 0 colour literals; tokens only |
| NF-002 | Every new user-facing string (enlarge hint, Close label, viewer title) is i18n-keyed in `global.properties` |
| NF-003 | Thumbnails show they can be enlarged (zoom cursor and a visible hint); the Close button and thumbnails have the brand focus ring; the viewer has an accessible name |
| NF-004 | Cache-busting bumped on every changed CSS and JS reference in `marloParameters.ftl` |
| NF-005 | Compile, the full suite (`-am`), Checkstyle delta 0 and the FreeMarker parse test stay green |
| NF-006 | `docs/specs/domain/parameters/agent-context.md` mentions the viewer in the preview rule |

## Defect Classes and Gates

| Defect class | Gate |
|---|---|
| Template does not parse | `MarloParametersTemplateParseTest` (plus one assertion that the thumbnail link exists) |
| Wrong row's images, focus not returned, Esc leaks to the editor | Live check in Chrome at the HITL pause (no JS unit harness in this repo for this screen) |
| Save corrupted (R11 positional binding) | Live FN-008 hash on a fresh load |
| Image overflows the viewport | Rendered measurement at 1280×800 and 1024×768: image box inside the viewport |
| Safari / Firefox `<dialog>` differences | Not checked live (Chrome only); accepted risk, as in CHG-SPECSIMP-001 |

## Acceptance Criteria

| AC | Covers | Check |
|---|---|---|
| AC-001 | FN-001 | Live: open from OFF and from ON on two different rows; the images match the row; URL unchanged; dirty state unchanged |
| AC-002 | FN-002 | Live: close by button, Esc and outside click; `document.activeElement` is the opening thumbnail each time; the save state reads clean after open and close on a fresh load; with a section editor open and its value unchanged, activating a thumbnail closes the editor with no dirty mark (existing rule) and Esc in the viewer runs no editor handler |
| AC-003 | FN-003 | Template: each thumbnail sits in an `<a href>` to the image file with `target="_blank"`; live: Cmd-click opens a new tab |
| AC-004 | FN-004 | Live: hash `f39d3699b5c9db3b`, 1,707 controls, after opening and closing the viewer |
| AC-005 | NF-001…NF-006 | Diff greps, i18n review, focus-ring reading, overflow at two viewports, cache-bust script, build gates, doc review |

## Requirement ID Index

| ID | Title | AC |
|---|---|---|
| FN-001 | Open the viewer | AC-001 |
| FN-002 | Close the viewer | AC-002 |
| FN-003 | Works without the script | AC-003 |
| FN-004 | Posted field set unchanged | AC-004 |
| NF-001…NF-006 | Non-functional | AC-005 |
