# CHG-SPECVIEW-001 T02 — Live Verification

**Run:** 2026-12-16 on `127.0.0.1:8080`, local cargo/Tomcat 9, WAR packaged at `1f77c5933c` (T01). The database is
the throwaway copy `zz_specprev`. Google Chrome 158 on macOS (`navigator.userAgentData`), signed in as a super admin.
Row A is `deliverable_melia_module_active`, row B is `homepage_hide_section_map`, both in the first Global Unit block.
Nothing was saved.

**Result:** every AC holds. P-8 is settled in Chrome 158. Safari and Firefox were not checked.

| AC | Verdict | Evidence (below) |
|---|---|---|
| AC-001 | PASS | Real clicks on A ON and B OFF; images, captions and title follow the row; URL and save state unchanged; page behind does not scroll, lock released on all three close paths |
| AC-002 | PASS | Esc, Close and backdrop by real input; focus back on the opening link each time; editor case clean |
| AC-003 | PASS | Cmd-click opened the image in a new tab (1121×600); the viewer stayed closed |
| AC-004 | PASS | Walkthrough H1, H2: 1707 / `f39d3699b5c9db3b` on a fresh load and after two open/close cycles |
| AC-005 | PASS | Overflow G1–G3, focus-ring rule, cursor, accessible name; build gates in T01 |

## P-8 — showModal in Chrome 158 (settled)

With the viewer open from row A, three real Tab presses moved focus only between the Close button and the browser
chrome (`document.activeElement` = body), never to page content; a counting listener on `.crps-list` saw 0 keydowns.
A real Esc closed the viewer: the `.crps-list` listener counted 0, a document listener 1 (the event reaches the
document, not the list's delegated handlers). The section editor's Esc handler therefore never ran.

## AC-001 / AC-002 / AC-003 (real input)

| Step | Reading |
|---|---|
| Click A ON thumbnail | Dialog `:modal`; title "Preview: deliverable_melia_module_active"; srcs `…-off` / `…-on` of A; captions OFF / ON; natural width 834 shown at 834; boxes `[90,222,926,749]` and `[938,222,1774,854]` in a 1864×1003 viewport; backdrop `color(srgb 0.12 0.16 0.22 / 0.6)`; focus on Close |
| Esc | Closed; focus on the A ON link; panel still open; save state clean |
| Enter on the focused link | Opened the viewer |
| Close button | Closed; focus on the opening link; save state clean |
| Click B OFF thumbnail | Srcs switched to B's files (row falsifier passes); natural 1121 shown at 865: `[61,306,926,770]`, `[938,306,1803,770]` |
| Backdrop click | Closed; focus on the B OFF link; save state clean |
| Editor case | Pencil opened the editor (value 8 = saved 8); clicking B ON closed it (`is-editing` false, name still "Home"), save clean, viewer open with B's images; Esc closed the viewer, `.crps-list` keydowns 0, editor still closed, focus on the B ON link |
| Cmd-click B ON | New tab with the image (1121×600); no viewer; page URL unchanged |

**Scroll lock (re-run after a restart, fresh reload, save state "No unsaved changes" before the first open,
row B):** open → body class `spec-preview-viewer-open`, `overflow: hidden`, `scrollY` 8014. A real wheel of 5 ticks
over the backdrop → `scrollY` still 8014 and 0 `scroll` events. (A real Space then activated the focused Close button
and closed the viewer; it is a Close-path reading, not a scroll reading.) After each close path the class is gone, `overflow: visible`, and a real wheel of 2
ticks scrolls the page: Close 8014 → 8214, Esc 8214 → 8014, backdrop 8014 → 8214. URL unchanged; save state still
"No unsaved changes"; focus back on the opening link after the backdrop close.

## AC-004 / falsifier 3 / AC-005 (`t02-viewer-walkthrough.js`, output verbatim)

```
PASS  H1  1707 / f39d3699b5c9db3b
PASS  H2  1707 / f39d3699b5c9db3b after two open/close cycles
PASS  F3  named outside: 1707 / f39d3699b5c9db3b; inside: 1708 / dd5b35da5de9986b
PASS  G1  1280x800 stacked=false 46,278,634,594 | 646,278,1234,594
PASS  G2  1024x768 stacked=false 40,295,506,545 | 518,295,984,545
PASS  G3  700x900 stacked=true 31,127,669,470 | 31,503,669,846
```

- **Falsifier 3, observed:** naming the Close button leaves the hash at 1707, because the dialog sits outside the
  form (DD-2); only moving the dialog into the form gives 1,708. The T01 text predicted 1,708 for the name alone;
  `tasks.md` is amended to the observed values.
- **The working tab's own document** reads 1707 controls with an equal sorted-set hash (`5118476b042fc90c` live and
  fresh) but a different document-order hash, `29b7b7061cbcc969`. A fresh iframe reproduces it without the viewer:
  opening the Global Unit block gives `5371d3d9b335ffae`, then opening its Specificities tab gives
  `29b7b7061cbcc969`. The existing block and tab scripts reorder rows; names carry their indices, so the posted
  values are the same. This is not the viewer's doing, and the AC-004 reading is the fresh-load one.
- **NF-003:** thumbnail and image cursor `zoom-in`; rule `.spec-preview-zoom:focus-visible,
  .spec-preview-viewer__close:focus-visible { outline: 2px solid var(--marlo-brand-dark); outline-offset: 2px }`;
  dialog `aria-labelledby="spec-preview-viewer-title"` reads "Preview: <key>"; Close is `type="button"`, text "Close";
  hint "Click an image to enlarge it".

## Limits

- G1–G3 open the viewer with a scripted `click()` inside sized iframes (the maximised window ignores resizing); they
  are geometry readings only. Esc, Tab and focus evidence comes from real input in the working tab.
- Safari and Firefox were not checked. Screenshots stay in `/tmp`, outside the repo.
