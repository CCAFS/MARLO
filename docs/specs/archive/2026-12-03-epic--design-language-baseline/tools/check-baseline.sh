#!/bin/sh
# EPIC-DESIGN-LANGUAGE-BASELINE -- T01 verification script (design.md DD-9: AC -> check).
#
# Usage: sh check-baseline.sh [--only AC-001,AC-004] [--root DIR] [--design FILE] [--css FILE] [--runbook FILE]
#                             [--map FILE] [--prd FILE] [--inventory FILE]
#   Each input also has an environment variable: DESIGN_MD, REDESIGN_CSS, RUNBOOK_MD, COMPOSITION_MAP, PRD_MD,
#   INVENTORY_TSV, DLB_ROOT (repository root, default: git rev-parse --show-toplevel of this script's folder).
#   Tunable premises (NF-001: re-verify when staging moves): EXPECT_HEADINGS, EXPECT_TOKENS, EXPECT_SCREENS.
#
# Output: one verdict line per acceptance criterion, "PASS|FAIL <AC> <detail>", followed by indented sub-check lines
# ("  ok" / "  BAD"). Exit status 1 when any verdict is FAIL. A check never passes on absent content: a missing
# section, table, file or ID is a FAIL. Owner-review halves of each AC are listed as OWNER lines (not verdicts).
# Portable: /bin/sh, BSD grep/sed/awk (macOS), no network, no writes outside a mktemp directory.
#
# FORMAT CONTRACT the later tasks write to (the script reads exactly this):
#  - Sections are found by heading text: "## N. ..." and "### N.M ..." (fence-aware).
#  - AC-001 reads ### 7.2 (token names as plain `--marlo-x` text, full names, no "--marlo-x-*" shorthand), all of ## 7
#    (":root" range as "S-E"; "N categories"; Figtree weights on the line(s) that say "Figtree"; a layout variable is
#    flagged on its line with the words "layout variable").
#  - AC-003 reads ## 13: one line per namespace holding `--ns-name`, its hex value and its `file.css:LINE` cite; the
#    other side of the divergence on the SAME line with its own `file.css:LINE` cite.
#  - AC-004 reads ### 8.5 / ### 8.6 table rows: stylesheet as `x.css`, selectors as backticked tokens starting with
#    . # or [ (a descendant selector such as `.a .b` is one token, every part is checked). EVERY row of both
#    tables needs at least one selector (§8.6: the namespace root class) and one stylesheet. §8.6 has a column whose
#    header contains "Breakpoint": its numbers must each be an @media value in the row's stylesheet; line cites
#    (`file.css:12,40`, `:594,752`, `:12-40`), A2-N keys and ISO dates in that cell are ignored.
#  - AC-007 reads ### 9.3: every 3-4 digit number is a breakpoint or page cap that must appear in marlo-redesign.css
#    (@media value, or max-width for a line saying "cap"), and every @media px value of the file must be listed.
#    Line cites after a colon (`marlo-redesign.css:594,752`, `:433,1473,1522`, `:12-40`), A2-N keys and ISO dates
#    (2026-12-02) are stripped first, so they are free to use; write a width as `768px`, never `:768`.
#    ### 9.4 holds the WxH viewports (>= 4, desktop and mobile named).
#  - AC-008 reads tables under ## 4 whose header has Screen, Page mode, Primary CTA: Screen cell holds the view path
#    in backticks (relative to WEB-INF or to a views folder), Page mode is Operate|Read, CTA is a backticked selector
#    or the em dash. "### 4.14" must exist. The CTA presence lookup follows [#include] and [#import] (literal paths,
#    recursive, shell excluded); save-control detection (DD-2 rule 1) follows [#include] only. tools/inventory.tsv (T02): path, area, mode, CTA, evidence, note.
#  - AC-009 reads "### 12.1 ... Design Waivers" and "### 12.2 ... Retired clause IDs".
#  - AC-010 clause IDs: [1-9][0-9]?-[0-9][0-9], plain text, first token after a list marker or first table cell.
#  - AC-011 the runbook cites clause IDs in backticks (`7-05`) or as §7-05.

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
ONLY=
while [ $# -gt 0 ]; do
  case "$1" in
    --only) ONLY=$2; shift 2;;
    --root) DLB_ROOT=$2; shift 2;;
    --design) DESIGN_MD=$2; shift 2;;
    --css) REDESIGN_CSS=$2; shift 2;;
    --runbook) RUNBOOK_MD=$2; shift 2;;
    --map) COMPOSITION_MAP=$2; shift 2;;
    --prd) PRD_MD=$2; shift 2;;
    --inventory) INVENTORY_TSV=$2; shift 2;;
    *) echo "unknown argument: $1" >&2; exit 2;;
  esac
done
ROOT=${DLB_ROOT:-$(cd "$SCRIPT_DIR" && git rev-parse --show-toplevel)}
WEBAPP=$ROOT/marlo-web/src/main/webapp
WEBINF=$WEBAPP/WEB-INF
RES=$ROOT/marlo-web/src/main/resources
DESIGN=${DESIGN_MD:-$ROOT/docs/ux-ui/design.md}
CSS=${REDESIGN_CSS:-$WEBAPP/global/css/marlo-redesign.css}
RUNBOOK=${RUNBOOK_MD:-$ROOT/reports/ai-context/redesign-screen-pattern.md}
MAP=${COMPOSITION_MAP:-$ROOT/reports/ai-context/frontend-composition-map.md}
PRD=${PRD_MD:-$ROOT/docs/prd.md}
INVENTORY=${INVENTORY_TSV:-$SCRIPT_DIR/inventory.tsv}
HEADER_FTL=$WEBINF/global/pages/header.ftl
EXPECT_HEADINGS=${EXPECT_HEADINGS:-"14 18 26 33 40 47 56 62 68 74 80 85 94 98 106"}   # P-1
EXPECT_TOKENS=${EXPECT_TOKENS:-65}                                                      # P-1
EXPECT_SCREENS=${EXPECT_SCREENS:-136}                                                   # P-19
SPEC=epic/design-language-baseline
TAB=$(printf '\t')
US=$(printf '\037')

T=$(mktemp -d "${TMPDIR:-/tmp}/dlb-check.XXXXXX") || exit 2
trap 'rm -rf "$T"' EXIT INT TERM
[ -f "$DESIGN" ] || { echo "FAIL ALL design.md not found: $DESIGN"; exit 2; }
[ -f "$CSS" ] || { echo "FAIL ALL stylesheet not found: $CSS"; exit 2; }
: > "$T/verdicts"

# ---------- helpers ----------
begin() { CUR=$1; SUB=$T/sub.$1; : > "$SUB"; }
ok() { printf '  ok   %s\n' "$*" >> "$SUB"; }
bad() { printf '  BAD  %s\n' "$*" >> "$SUB"; }
bad_stdin() { # prefix ; reads lines, reports the first 8
  awk -v p="$1" '{ n++; if (n <= 8) printf "  BAD  %s%s\n", p, $0 } END { if (n > 8) printf "  BAD  %s... and %d more\n", p, n - 8 }' >> "$SUB"
}
finish() { # $1 = text for PASS
  nb=$(grep -c '^  BAD' "$SUB")
  if [ "$nb" -eq 0 ]; then printf 'PASS %s %s\n' "$CUR" "$1"; else printf 'FAIL %s %s sub-check(s) failed\n' "$CUR" "$nb"; echo "$CUR" >> "$T/verdicts.fail"; fi
  cat "$SUB"
}
want() { [ -z "$ONLY" ] && return 0; case ",$ONLY," in *",$1,"*) return 0;; esac; return 1; }

# section FILE HEADING_ERE -> the heading line and its body up to the next heading of the same or higher level
section() {
  PAT=$2 awk '
    function lvl(s,  n) { n = 0; while (substr(s, n + 1, 1) == "#") n++; return n }
    { line = $0; isf = (line ~ /^[ \t]*```/)
      if (!fence && line ~ /^#+ /) {
        if (on && lvl(line) <= L) { on = 0 }
        if (!on && !done && line ~ ENVIRON["PAT"]) { on = 1; L = lvl(line); done = 1 }
      }
      if (on) print line
      if (isf) fence = !fence }' "$1"
}
# tables < section -> "<table#>\t<H|S|D>\t<cell>US<cell>..." (cells trimmed)
tables() {
  awk -v US="$US" '
    /^[ \t]*\|/ {
      if (!intab) { tn++; intab = 1; row = 0 }
      row++; s = $0; gsub(/\\\|/, "\001", s); sub(/^[ \t]*\|/, "", s); sub(/\|[ \t]*$/, "", s)
      n = split(s, c, "|"); out = ""
      for (i = 1; i <= n; i++) { v = c[i]; gsub(/\001/, "|", v); gsub(/^[ \t]+|[ \t]+$/, "", v); out = out (i > 1 ? US : "") v }
      kind = (row == 1) ? "H" : ((row == 2 && $0 ~ /^[ \t]*\|[ \t:|-]+$/) ? "S" : "D")
      printf "%s\t%s\t%s\n", tn, kind, out; next }
    { intab = 0 }'
}
tick() { grep -oE '`[^`]+`' | tr -d '`'; }   # backticked tokens, one per line
esc() { sed 's/[][\.*^$(){}?+|/]/\\&/g'; }  # escape for ERE
lc() { tr 'A-Z' 'a-z'; }

css_index() { [ -f "$T/css.index" ] || find "$WEBAPP" -name '*.css' -type f 2>/dev/null > "$T/css.index"; }
resolve_css() { # token -> candidate stylesheet files, one per line
  css_index
  case "$1" in marlo-redesign.css|*/marlo-redesign.css) printf '%s\n' "$CSS"; return;; esac
  for r in "$ROOT/$1" "$WEBAPP/$1"; do [ -f "$r" ] && { printf '%s\n' "$r"; return; }; done
  bn=${1##*/}
  awk -F/ -v b="$bn" '$NF == b' "$T/css.index" > "$T/cand"
  if grep -qv '/center/' "$T/cand"; then grep -v '/center/' "$T/cand"; else cat "$T/cand"; fi
}
sel_missing() { # SELECTOR FILE... -> prints the first simple part not found in any file
  sel=$1; shift
  printf '%s' "$sel" | tr ' >+~,' '\n\n\n\n\n' | grep -v '^$' | while IFS= read -r part; do
    e=$(printf '%s' "$part" | esc)
    found=0
    for f in "$@"; do grep -Eq -- "$e([^A-Za-z0-9_-]|\$)" "$f" && { found=1; break; }; done
    [ "$found" -eq 0 ] && { printf '%s\n' "$part"; break; }
  done
}
has_media() { # N FILE... : N is an @media value in any file
  n=$1; shift; cat "$@" | grep '@media' | grep -Eq "(^|[^0-9.])$n([^0-9]|\$)"
}
strip_cites() { # drop non-breakpoint numbers: A2-N keys, ISO dates, and cite runs ":594,752" ":433,1473,1522" ":12-40" (not ":768px")
  sed -E 's/A2-[0-9]+//g; s/[0-9]{4}-[0-9]{2}-[0-9]{2}//g; s/:[0-9]+(,[0-9]+)*(-[0-9]+)?([^0-9,p-]|$)/\3/g'
}
neg() { printf '%s' "$1" | lc | grep -Eq "(^|[^a-z])(no|not|never|without|neither|nor)([^a-z]|\$)|n't|no longer"; }

# ---------- AC-001 ----------
ac001() {
  begin AC-001
  section "$DESIGN" '^## 7\.' > "$T/s7"; section "$DESIGN" '^### 7\.2' > "$T/s72"
  rr=$(awk '/^:root[ \t]*\{/ && !s { s = NR } s && /^\}/ && !e { e = NR } END { if (s && e) print s " " e }' "$CSS")
  if [ -z "$rr" ]; then bad ":root block not found in $CSS"; finish ""; return; fi
  S=${rr% *}; E=${rr#* }
  sed -n "${S},${E}p" "$CSS" > "$T/root"
  sed -n 's/^[[:space:]]*\(--marlo-[a-z0-9-]*\)[[:space:]]*:.*/\1/p' "$T/root" | sort -u > "$T/declared"
  nd=$(wc -l < "$T/declared" | tr -d ' ')
  if [ "$nd" -eq "$EXPECT_TOKENS" ]; then ok ":root declares $nd --marlo-* tokens (P-1)"; else bad ":root declares $nd --marlo-* tokens, P-1 says $EXPECT_TOKENS (re-verify NF-001)"; fi
  # names §7.2 lists, minus names flagged as layout variables anywhere in §7
  tokens_of() { awk '{ s = $0; while (match(s, /--marlo-[a-z0-9-]+/)) { t = substr(s, RSTART, RLENGTH); nx = substr(s, RSTART + RLENGTH, 1); s = substr(s, RSTART + RLENGTH); if (nx == "*" || nx == "{") continue; sub(/-+$/, "", t); print t } }'; }
  tokens_of < "$T/s72" | sort -u > "$T/listed"
  grep -i 'layout variable' "$T/s7" | tokens_of | sort -u > "$T/exempt"
  comm -23 "$T/listed" "$T/exempt" > "$T/tokens"
  if [ ! -s "$T/s72" ]; then bad "§7.2 heading not found"
  elif [ ! -s "$T/tokens" ]; then bad "§7.2 lists no --marlo-* token name"
  else
    comm -23 "$T/tokens" "$T/declared" | sed 's/^/token not declared in :root: /' > "$T/missing"
    if [ -s "$T/missing" ]; then bad_stdin '' < "$T/missing"; else ok "all $(wc -l < "$T/tokens" | tr -d ' ') names §7.2 lists exist in :root"; fi
  fi
  awk -v off="$S" '/^[ \t]*\/\*/ { if (NR > 1 && (prev ~ /^[ \t]*$/ || prev ~ /^:root[ \t]*\{/)) printf "%d ", off + NR - 1 } { prev = $0 }' "$T/root" | sed 's/ $//' > "$T/heads"
  got=$(cat "$T/heads"); nh=$(printf '%s\n' "$got" | wc -w | tr -d ' ')
  if [ "$got" = "$EXPECT_HEADINGS" ]; then ok "category headings are the $nh lines of P-1 ($got)"; else bad "category headings in :root are [$got] ($nh), P-1 says [$EXPECT_HEADINGS]"; fi
  stated=$(grep -Eio '(^|[^0-9.])([0-9]+|fifteen) (token )?categories' "$T/s7" | head -1 | sed 's/^[^0-9A-Za-z]//')
  case "$stated" in
    '') bad "§7 does not state the number of token categories";;
    *) sn=$(printf '%s' "$stated" | grep -Eo '^[0-9]+'); [ "$stated" = "${stated#[Ff]ifteen}" ] || sn=15
       if [ "$sn" = "$nh" ]; then ok "§7 states $nh categories"; else bad "§7 states '$stated', :root has $nh"; fi;;
  esac
  if grep -Eq "(^|[^0-9])$S(-|–)$E([^0-9]|\$)" "$T/s7"; then ok "§7 cites :root lines $S-$E"; else bad "§7 does not cite the :root range $S-$E"; fi
  hw=$(grep -oE 'Figtree:wght@[0-9;]+' "$HEADER_FTL" | head -1 | sed 's/.*@//' | tr ';' ' ')
  grep -i 'figtree' "$T/s7" > "$T/fig"
  if [ -z "$hw" ]; then bad "no Figtree weights found in header.ftl"
  elif [ ! -s "$T/fig" ]; then bad "§7 never names Figtree (header.ftl loads weights: $hw)"
  else
    miss=; for w in $hw; do grep -Eq "(^|[^0-9])$w([^0-9]|\$)" "$T/fig" || miss="$miss $w"; done
    extra=$(grep -Eo '(^|[^0-9])[1-9]00([^0-9]|$)' "$T/fig" | grep -Eo '[0-9]+' | sort -u | while read -r w; do echo " $hw " | grep -q " $w " || printf '%s ' "$w"; done)
    if [ -z "$miss" ] && [ -z "$extra" ]; then ok "Figtree weights stated = header.ftl ($hw)"; else bad "Figtree weights: missing [$miss ] extra [$extra] vs header.ftl ($hw)"; fi
  fi
  finish "tokens, headings, :root $S-$E and Figtree weights match"
}

# ---------- AC-003 ----------
quote_line() { # LINE-OF-§13 -> BAD lines for cites that do not hold the quoted names/values
  l=$1
  printf '%s\n' "$l" | grep -oE '[A-Za-z0-9_./-]+\.css:[0-9]+(-[0-9]+)?' | sort -u > "$T/cites"
  printf '%s\n' "$l" | grep -oE -- '--[a-z]+-[a-z0-9-]+' | sed 's/-*$//' | sort -u > "$T/qnames"
  printf '%s\n' "$l" | grep -oE '#[0-9A-Fa-f]{6}|#[0-9A-Fa-f]{3}' | lc | sort -u > "$T/qhex"
  : > "$T/cov"
  while IFS= read -r c; do
    f=${c%%:*}; r=${c#*:}; a=${r%-*}; b=${r#*-}
    cand=$(resolve_css "$f" | head -1)
    if [ -z "$cand" ]; then bad "cite $c: stylesheet not found"; continue; fi
    nl=$(wc -l < "$cand" | tr -d ' ')
    if [ "$a" -gt "$nl" ] || [ "$b" -gt "$nl" ]; then bad "cite $c: line beyond end of file ($nl lines)"; continue; fi
    sed -n "${a},${b}p" "$cand" | lc > "$T/cl"
    hit=0
    while IFS= read -r n; do [ -n "$n" ] && grep -qF -- "$n" "$T/cl" && { echo "$n" >> "$T/cov"; hit=1; }; done < "$T/qnames"
    while IFS= read -r h; do [ -n "$h" ] && grep -qF -- "$h" "$T/cl" && echo "$h" >> "$T/cov"; done < "$T/qhex"
    [ "$hit" -eq 0 ] && bad "cite $c holds none of the quoted names ($(tr '\n' ' ' < "$T/qnames"))"
  done < "$T/cites"
  cat "$T/qnames" "$T/qhex" | while IFS= read -r q; do [ -n "$q" ] && { grep -qxF -- "$q" "$T/cov" || printf '  BAD  quoted %s is on none of the cited lines\n' "$q"; }; done >> "$SUB"
}
ac003() {
  begin AC-003
  section "$DESIGN" '^## 13\.' > "$T/s13"
  [ -s "$T/s13" ] || { bad "§13 not found"; finish ""; return; }
  for ns in ptn dlf dlv opi; do
    ln=$(grep -F -- "--$ns-" "$T/s13" | awk '{ n = gsub(/[A-Za-z0-9_.\/-]+\.css:[0-9]+/, "&"); if (n >= 2) { print; exit } }')
    if [ -z "$ln" ]; then bad "§13 has no line quoting a --$ns-* divergence with two file.css:LINE cites"; continue; fi
    nhex=$(printf '%s\n' "$ln" | grep -oE '#[0-9A-Fa-f]{6}|#[0-9A-Fa-f]{3}' | lc | sort -u | wc -l | tr -d ' ')
    [ "$nhex" -ge 2 ] || { bad "$ns: the divergence line quotes $nhex distinct value(s), needs both"; continue; }
    before=$(grep -c '^  BAD' "$SUB"); quote_line "$ln"; after=$(grep -c '^  BAD' "$SUB")
    [ "$after" -eq "$before" ] && ok "$ns: divergence quoted with both values and both cites, each holds its value"
  done
  if grep -qF -- '--cpi-soft' "$T/s13"; then ok "§13 names --cpi-soft"; else bad "§13 does not name --cpi-soft (cpi's one value without a shared token)"; fi
  cl=$(grep -F -- '--cpi-soft' "$T/s13" | grep -E '\.css:[0-9]+' | head -1)
  if [ -n "$cl" ]; then before=$(grep -c '^  BAD' "$SUB"); quote_line "$cl"; after=$(grep -c '^  BAD' "$SUB"); [ "$after" -eq "$before" ] && ok "cpi: --cpi-soft cite holds the quoted value"; fi
  for ns in ptn dlf dlv cpi opi; do grep -Eq -- "--$ns-|\`$ns\`" "$T/s13" || bad "§13 does not name namespace $ns"; done
  grep -qi 'frozen' "$T/s13" && ok "§13 states the copies are frozen" || bad "§13 does not state the copies are frozen"
  finish "five namespaces named, divergences quoted and resolved, copies frozen"
}

# ---------- AC-004 ----------
ac004() {
  begin AC-004
  : > "$T/rows"
  for pair in "8.5:s85" "8.6:s86"; do
    n=${pair%%:*}; f=$T/${pair##*:}
    section "$DESIGN" "^### $(printf '%s' "$n" | sed 's/\./\\./')" > "$f"
    if [ ! -s "$f" ]; then bad "§$n heading not found"; continue; fi
    tables < "$f" | awk -F'\t' -v sec="$n" -v US="$US" '
      $2 == "H" { m = split($3, h, US); bp[$1] = 0; for (i = 1; i <= m; i++) if (tolower(h[i]) ~ /breakpoint/) bp[$1] = i }
      $2 == "D" { m = split($3, c, US); b = bp[$1] ? c[bp[$1]] : "@@none"; printf "%s\t%s\t%s\n", sec, $3, b }' | tr "$US" ' ' >> "$T/rows"
  done
  nr=$(wc -l < "$T/rows" | tr -d ' ')
  [ "$nr" -gt 0 ] || { bad "no table rows under §8.5 / §8.6"; finish ""; return; }
  while IFS="$TAB" read -r sec row bpc; do
    sheets=$(printf '%s\n' "$row" | tick | grep -E '\.css$')
    sels=$(printf '%s\n' "$row" | tick | grep -Ev '\.(css|js|ftl|md|xml|properties)|/' | grep -E '^[a-z]*[.#[]')
    label=$(printf '%s' "$row" | cut -c1-40)
    if [ -z "$sheets" ]; then bad "§$sec row '$label' names no stylesheet"; continue; fi
    files=; allok=1
    for s in $sheets; do
      c=$(resolve_css "$s")
      if [ -z "$c" ]; then bad "§$sec row '$label': stylesheet $s does not exist"; allok=0; else files="$files $(echo $c)"; fi
    done
    [ "$allok" -eq 1 ] || continue
    [ -z "$sels" ] && bad "§$sec row '$label' names no selector"
    printf '%s\n' "$sels" | grep -v '^$' > "$T/sels"
    while IFS= read -r sel; do
      m=$(sel_missing "$sel" $files)
      if [ -n "$m" ]; then bad "§$sec row '$label': selector $sel ($m) not found in $(echo $sheets)"; else ok "§$sec '$label': $sel found"; fi
    done < "$T/sels"
    if [ "$sec" = 8.6 ]; then
      case "$bpc" in @@none) bad "§8.6 has no Breakpoint column";; *)
        for n in $(printf '%s' "$bpc" | strip_cites | grep -oE '[0-9]+'); do
          if has_media "$n" $files; then ok "§8.6 '$label': @media $n found"; else bad "§8.6 row '$label': breakpoint $n is not an @media value in $(echo $sheets)"; fi
        done;;
      esac
    fi
  done < "$T/rows"
  finish "every stylesheet, selector and §8.6 breakpoint resolves"
}

# ---------- AC-005 ----------
ac005() {
  begin AC-005
  grep -nE 'All (form )?(inputs|controls|fields)[^.|]{0,60}(forms\.ftl|macro)|MUST first try (a|an|to extend an existing) macro|single source of form macros|inputs? MUST go through' "$DESIGN" | cut -c1-110 > "$T/uncond"
  if [ -s "$T/uncond" ]; then sed 's/^/unconditional macro wording, design.md:/' "$T/uncond" | bad_stdin ''; else ok "no unconditional macro wording in design.md"; fi
  awk '/autoSave\.js/ { s = $0; o = 0
         while ((i = index(substr(s, o + 1), "autoSave.js")) > 0) {
           p = o + i; w = substr(s, (p > 90 ? p - 90 : 1), 200); lw = tolower(w)
           if ((lw ~ /(read|reads|reader|readers|consum|pars|depend)[^.;]*(macro|forms\.ftl|markup)/ || lw ~ /(macro|forms\.ftl|markup)[^.;]*(read by|reader|depends? on)/) && lw !~ /(^|[^a-z])(not|never|neither|nor)([^a-z]|$)|n.t |no longer/) { printf "design.md:%d: %s\n", NR, substr(w, 1, 90); break }
           o = p + 10 } }' "$DESIGN" > "$T/asreader"
  if [ -s "$T/asreader" ]; then sed 's/^/autoSave.js presented as a macro reader, /' "$T/asreader" | bad_stdin ''; else ok "autoSave.js is not presented as a macro reader"; fi
  { section "$DESIGN" '^### 5\.2'; section "$DESIGN" '^## 8\.'; } > "$T/s58"
  [ -s "$T/s58" ] || bad "§5.2 / §8 not found"
  grep -qF 'label[for="<name>"]' "$T/s58" && ok 'label[for="<name>"] hook stated in §5.2/§8' || bad 'the label[for="<name>"] hook is not stated in §5.2 or §8'
  grep -qF 'div[listname]' "$T/s58" && ok 'div[listname] hook stated' || bad 'the div[listname] hook is not stated in §5.2 or §8'
  grep -q 'qaComment' "$T/s58" && ok "QA feedback hook (qaComment) named" || bad "the QA feedback hook (qaComment) is not named in §5.2 or §8"
  grep -Eqi 'fielderror|field error' "$T/s58" && ok "server-side field error named" || bad "the server-side field error is not named in §5.2 or §8"
  finish "rule by purpose, hooks named, no unconditional wording"
}

# ---------- AC-006 ----------
ac006() {
  begin AC-006
  section "$DESIGN" '^### 5\.1' > "$T/s51"
  [ -s "$T/s51" ] || { bad "§5.1 not found"; finish ""; return; }
  PG=$WEBINF/global/pages
  grep -ril 'changeLanguage\|i18nSelect\|language-select\|languageSelect' "$PG" > "$T/langtpl" 2>/dev/null
  while IFS= read -r l; do
    printf '%s' "$l" | lc | grep -Eq 'language (selector|switch)|selector.*language|locale' || continue
    if [ -s "$T/langtpl" ]; then continue; fi
    neg "$l" || printf 'names a language selector, none is rendered by the shell templates: %s\n' "$(printf '%s' "$l" | cut -c1-80)"
  done < "$T/s51" > "$T/lang"
  if [ -s "$T/lang" ]; then bad_stdin '§5.1 ' < "$T/lang"; else ok "§5.1 names no language selector (templates render none)"; fi
  tick < "$T/s51" | grep -E '\.ftl(:[0-9]+)?$' | sort -u | while IFS= read -r t; do
    f=${t%%:*}; ln=${t#*:}; [ "$ln" = "$t" ] && ln=
    case "$f" in *'<'*|*'*'*) continue;; esac
    path=$(find "$WEBINF" -name "$f" -type f 2>/dev/null | head -1)
    if [ -z "$path" ]; then echo "template $f does not exist under WEB-INF"; continue; fi
    if [ -n "$ln" ] && [ "$ln" -gt "$(wc -l < "$path" | tr -d ' ')" ]; then echo "cite $t is past the end of the file"; fi
  done > "$T/tplbad"
  if [ -s "$T/tplbad" ]; then bad_stdin '§5.1 ' < "$T/tplbad"; else ok "every template §5.1 names exists under WEB-INF"; fi
  : > "$T/named"
  while IFS='|' read -r term file ere req; do
    hit=$(grep -iF -- "$term" "$T/s51" | head -1)
    if [ -z "$hit" ]; then [ "$req" = req ] && bad "§5.1 does not name the shell element '$term'"; continue; fi
    neg "$hit" && continue
    ev=$(find "$PG" -name "$file" -type f | head -1)
    if [ -n "$ev" ] && grep -Eq -- "$ere" "$ev"; then ok "'$term' is rendered ($file)"; else bad "§5.1 names '$term', not found in $file"; fi
  done <<'ELEMS'
Global Unit switcher|superadmin-menu.ftl|globalUnitSwitcher|req
phase selector|main-menu.ftl|timeline-phases\.ftl|req
breadcrumb|main-menu.ftl|breadcrumb\.ftl|req
general messages|main-menu.ftl|generalMessages\.ftl|
main menu|main-menu.ftl|menu\.mainMenu|req
hamburger|main-menu.ftl|menu-hamburger|
user menu|main-menu.ftl|userFirstName|
brand header|header.ftl|<header|
top bar|header.ftl|superadmin-menu\.ftl|
footer link|footer.ftl|footer-info\.ftl|
footer|footer.ftl|<footer|req
help|guide-button.ftl|id="guide-button"|req
version|footer-info.ftl|[Vv]ersion|
licen|footer-info.ftl|[Ll]icen|
ELEMS
  finish "§5.1 names only elements the shell templates render, no language selector"
}

# ---------- AC-007 ----------
ac007() {
  begin AC-007
  section "$DESIGN" '^### 9\.3' > "$T/s93"; section "$DESIGN" '^### 9\.4' > "$T/s94"
  if [ ! -s "$T/s93" ]; then bad "§9.3 not found"
  else
    grep -E '[0-9]{3,4}' "$T/s93" | grep -v '^#' | strip_cites > "$T/b93"
    grep -Eo '(^|[^0-9.x:-])[0-9]{3,4}([^0-9x]|$)' "$T/b93" | grep -Eo '[0-9]+' | sort -un > "$T/n93"
    if [ ! -s "$T/n93" ]; then bad "§9.3 lists no breakpoint"; fi
    while IFS= read -r n; do
      [ -n "$n" ] || continue
      if has_media "$n" "$CSS"; then ok "§9.3 breakpoint $n is an @media value in marlo-redesign.css"
      elif grep -i 'cap' "$T/b93" | grep -q "$n" && grep -Eq "max-width:[ ]*${n}px" "$CSS"; then ok "§9.3 page cap $n is a max-width in marlo-redesign.css"
      else bad "§9.3 lists $n, not found in marlo-redesign.css"; fi
    done < "$T/n93"
    grep '@media' "$CSS" | grep -Eo '[0-9]{3,4}px' | grep -Eo '[0-9]+' | sort -un > "$T/m93"
    comm -13 "$T/n93" "$T/m93" | sed 's/^/@media value in marlo-redesign.css not listed in §9.3: /' | bad_stdin ''
  fi
  if [ ! -s "$T/s94" ]; then bad "§9.4 not found"
  else
    grep -Eo '(^|[^0-9])[0-9]{3,4}x[0-9]{3,4}([^0-9]|$)' "$T/s94" | grep -Eo '[0-9]+x[0-9]+' | sort -u > "$T/vp"
    nv=$(wc -l < "$T/vp" | tr -d ' ')
    if [ "$nv" -ge 4 ]; then ok "§9.4 declares $nv WxH viewports ($(tr '\n' ' ' < "$T/vp"))"; else bad "§9.4 declares $nv well-formed WxH viewport(s), needs 4 (a width alone is malformed)"; fi
    grep -qi desktop "$T/s94" || bad "§9.4 does not name the desktop viewport"
    grep -qi mobile "$T/s94" || bad "§9.4 does not name the mobile viewport"
  fi
  finish "§9.3 breakpoints resolve in marlo-redesign.css and four viewports are declared"
}

# ---------- AC-008 ----------
universe() {
  [ -s "$T/universe" ] && return
  ( cd "$WEBINF" && grep -rl 'global/pages/header\.ftl' crp/views global/views global/pages 2>/dev/null | sort > "$T/incl" )
  grep -rhoE '/WEB-INF/(crp|global)/(views|pages)/[^<"]+\.ftl' "$RES" --include='struts*.xml' | sed 's#^/WEB-INF/##' | sort -u > "$T/routed"
  comm -12 "$T/incl" "$T/routed" | grep -Ev '^global/pages/error/(401|403|404|500|privatePage)\.ftl$' > "$T/universe"
}
build_clo() { # one pass: $T/clo.map = "<screen>\t<file>" for every screen and the non-shell FTL it includes (depth-unbounded);
              # $T/cta.map = the same closure also following literal [#import "..."] paths (CTA presence lookup only)
  [ -f "$T/clo.map" ] && return
  ( cd "$WEBINF" && grep -rEoH --include='*.ftl' '(\[|<)#(include|import) +"[^"]+"' crp global 2>/dev/null ) | WI="$WEBINF" awk -F'"' '
    { from = $0; sub(/:.*/, "", from); inc = $2; kind = ($0 ~ /#import/) ? "import" : "include"
      if (inc ~ /\$/) next
      if (inc ~ /^\/WEB-INF\//) inc = substr(inc, 10); else if (inc ~ /^\//) next
      else { d = from; sub(/[^\/]*$/, "", d); inc = d inc }
      while (inc ~ /[^\/.]+\/\.\.\//) sub(/[^\/.]+\/\.\.\//, "", inc)
      print from "\t" inc "\t" kind }' > "$T/edges.map"
  awk -F'\t' '$3 == "include" { print $1 "\t" $2 }' "$T/edges.map" > "$T/inc.map"
  awk -F'\t' '{ print $1 "\t" $2 }' "$T/edges.map" > "$T/all.map"
  walk_clo "$T/inc.map" > "$T/clo.map"
  walk_clo "$T/all.map" > "$T/cta.map"
}
walk_clo() { # EDGES-FILE -> "<screen>\t<file>" for every universe screen and every non-shell file reachable through the edges
  UNI="$T/universe" awk -F'\t' '
    BEGIN { n = split("header footer footer-info main-menu superadmin-menu timeline-phases breadcrumb generalMessages guide-button", sh, " ")
            for (i = 1; i <= n; i++) shell["global/pages/" sh[i] ".ftl"] = 1
            while ((getline u < ENVIRON["UNI"]) > 0) U[++nu] = u }
    { inc[$1] = inc[$1] "\n" $2 }
    END { for (k = 1; k <= nu; k++) { delete seen; qn = 1; qi = 1; q[1] = U[k]
            while (qi <= qn) { c = q[qi++]; if (seen[c]++) continue; print U[k] "\t" c
              m = split(inc[c], arr, "\n"); for (j = 2; j <= m; j++) if (!(arr[j] in shell)) q[++qn] = arr[j] } } }' "$1"
}
closure() { # view path (relative to WEB-INF) -> concatenated source of the view and its non-shell includes in $T/clo
  build_clo; mkdir -p "$T/cc"; key=$T/cc/$(printf '%s' "$1" | tr '/' '_')
  if [ ! -f "$key" ]; then
    awk -F'\t' -v u="$1" -v w="$WEBINF" '$1 == u { print w "/" $2 }' "$T/clo.map" | while IFS= read -r f; do [ -f "$f" ] && cat "$f"; done > "$key"
  fi
  cp "$key" "$T/clo"
}
closure_cta() { # same as closure(), over the include + import closure, into $T/cloc (CTA presence lookup only, never save detection)
  build_clo; mkdir -p "$T/cc2"; key=$T/cc2/$(printf '%s' "$1" | tr '/' '_')
  if [ ! -f "$key" ]; then
    awk -F'\t' -v u="$1" -v w="$WEBINF" '$1 == u { print w "/" $2 }' "$T/cta.map" | while IFS= read -r f; do [ -f "$f" ] && cat "$f"; done > "$key"
  fi
  cp "$key" "$T/cloc"
}
cta_missing() { # SELECTOR -> prints each selector component not found in $T/cloc (include + import closure)
  sel=$1
  nob=$(printf '%s' "$sel" | sed 's/\[[^]]*\]//g')
  printf '%s' "$nob" | grep -oE '#[A-Za-z0-9_-]+' | sed 's/^#//' | while IFS= read -r v; do e=$(printf '%s' "$v" | esc); grep -Eq "id=[\"']?$e([^A-Za-z0-9_-]|\$)" "$T/cloc" || echo "#$v"; done
  printf '%s' "$nob" | grep -oE '\.[A-Za-z0-9_-]+' | sed 's/^\.//' | while IFS= read -r v; do e=$(printf '%s' "$v" | esc); grep -Eq "(^|[^A-Za-z0-9_-])$e([^A-Za-z0-9_-]|\$)" "$T/cloc" || echo ".$v"; done
  printf '%s' "$sel" | grep -oE '\[[^]]+\]' | while IFS= read -r a; do
    a=${a#[}; a=${a%]}; k=${a%%=*}; k=${k%[~^|\$*]}
    case "$a" in *=*) v=${a#*=}; v=$(printf '%s' "$v" | tr -d "\"'"); ek=$(printf '%s' "$k" | esc); ev=$(printf '%s' "$v" | esc)
                      grep -Eq "$ek=[\"']?$ev([^A-Za-z0-9_-]|\$)" "$T/cloc" || echo "[$a]";;
              *) ek=$(printf '%s' "$k" | esc); grep -Eq "(^|[^A-Za-z0-9_-])$ek([^A-Za-z0-9_-]|=|\$)" "$T/cloc" || echo "[$a]";; esac
  done
}
normalize() { # SRC-LABEL , input rows "path<TAB>mode<TAB>cta" -> "ROW<TAB>U<TAB>mode<TAB>cta" or "ERR<TAB>msg"
  awk -F'\t' -v src="$1" -v uni="$T/universe" '
    BEGIN { while ((getline u < uni) > 0) U[++nu] = u }
    { r = $1; gsub(/`/, "", r); sub(/^\//, "", r); sub(/^WEB-INF\//, "", r); n = 0; hit = ""
      for (i = 1; i <= nu; i++) if (U[i] == r || (length(U[i]) > length(r) && substr(U[i], length(U[i]) - length(r)) == "/" r)) { n++; hit = U[i] }
      if (n == 0) print "ERR\t" src ": path is not one of the routed screens: " $1
      else if (n > 1) print "ERR\t" src ": path is ambiguous (" n " screens end with it): " $1
      else if (seen[hit]++) print "ERR\t" src ": screen listed twice: " hit
      else { m = $2; gsub(/[`* ]/, "", m); c = $3; gsub(/^[ ]+|[ ]+$/, "", c); if (c ~ /^`[^`]+`$/) c = substr(c, 2, length(c) - 2); print "ROW\t" hit "\t" m "\t" c } }'
}
check_rows() { # reads "ROW U mode cta" lines; applies the DD-2 / AC-008 row rules
  while IFS="$TAB" read -r _ u mode cta; do
    case "$mode" in Operate|Read) ;; *) echo "$u: page mode '$mode' is not Operate or Read"; continue;; esac
    if [ "$mode" = Read ]; then [ "$cta" = "—" ] || echo "$u: Read row carries CTA '$cta', must be —"; continue; fi
    case "$cta" in ''|'—'|'-') echo "$u: Operate row has no CTA selector"; continue;; esac
    sel=$(printf '%s' "$cta" | sed 's/^`\(.*\)`$/\1/')
    case "$sel" in *\`*|*.ftl:*|*' '*[0-9]) echo "$u: CTA cell must hold one selector only (file:line goes in Notes): $cta"; continue;; esac
    closure "$u"; closure_cta "$u"
    if grep -q 'name="save"' "$T/clo"; then
      [ "$sel" = 'button[name="save"]' ] || echo "$u: screen has a save control, CTA must be button[name=\"save\"], found $sel"
    fi
    m=$(cta_missing "$sel" | head -1)
    [ -n "$m" ] && echo "$u: CTA $sel not found in the view or its includes ($m)"
  done
}
ac008() {
  begin AC-008
  universe
  nu=$(wc -l < "$T/universe" | tr -d ' ')
  if [ "$nu" -eq "$EXPECT_SCREENS" ]; then ok "derived universe = $nu screens (P-19)"; else bad "derived universe has $nu screens, P-19 says $EXPECT_SCREENS (re-verify NF-001)"; fi
  section "$DESIGN" '^## 4\.' > "$T/s4"
  grep -qE '^### 4\.14' "$T/s4" && ok "§4.14 exists" || bad "§4.14 Shared pages not found"
  grep -qF 'superadmin/marloInstitutions.ftl' "$T/s4" && bad "§4 still names superadmin/marloInstitutions.ftl, a file that does not exist"
  tables < "$T/s4" | awk -F'\t' -v US="$US" '
    $2 == "H" { m = split($3, h, US); cs[$1] = cm[$1] = cc[$1] = 0
      for (i = 1; i <= m; i++) { t = tolower(h[i]); if (t ~ /^screen/) cs[$1] = i; else if (t ~ /page mode/) cm[$1] = i; else if (t ~ /primary cta/) cc[$1] = i } }
    $2 == "D" && cs[$1] && cm[$1] && cc[$1] { split($3, c, US); p = c[cs[$1]]
      if (match(p, /`[^`]+`/)) p = substr(p, RSTART + 1, RLENGTH - 2); printf "%s\t%s\t%s\n", p, c[cm[$1]], c[cc[$1]] }' > "$T/s4rows"
  nr=$(wc -l < "$T/s4rows" | tr -d ' ')
  if [ "$nr" -eq 0 ]; then bad "§4 holds no table with Screen / Page mode / Primary CTA columns (0 rows, need $nu)"; else ok "§4 has $nr screen rows"; fi
  normalize "§4" < "$T/s4rows" > "$T/s4norm"
  grep '^ERR' "$T/s4norm" | cut -f2 | bad_stdin ''
  grep '^ROW' "$T/s4norm" | cut -f2 | sort -u > "$T/s4paths"
  comm -23 "$T/universe" "$T/s4paths" | sed 's/^/screen missing from §4: /' | bad_stdin ''
  grep '^ROW' "$T/s4norm" | check_rows | bad_stdin '§4 '
  if [ -f "$INVENTORY" ]; then
    awk -F'\t' 'NR > 1 || $1 !~ /^path$/ { print $1 "\t" $3 "\t" $4 }' "$INVENTORY" > "$T/wsrows"
    normalize "worksheet" < "$T/wsrows" > "$T/wsnorm"
    grep '^ERR' "$T/wsnorm" | cut -f2 | bad_stdin ''
    grep '^ROW' "$T/wsnorm" | cut -f2 | sort -u > "$T/wspaths"
    comm -23 "$T/universe" "$T/wspaths" | sed 's/^/screen missing from the worksheet: /' | bad_stdin ''
    grep '^ROW' "$T/wsnorm" | check_rows | bad_stdin 'worksheet '
    awk -F'\t' 'FNR == NR { w[$2] = $3 "\t" $4; next } ($2 in w) && w[$2] != $3 "\t" $4 { print $2 ": §4 row (" $3 ", " $4 ") differs from the worksheet (" w[$2] ")" }' "$T/wsnorm" "$T/s4norm" | grep -v '^ERR' | bad_stdin ''
    ok "worksheet $(wc -l < "$T/wspaths" | tr -d ' ') screens compared"
  else
    printf '  INFO worksheet %s absent (T02 creates it); §4 checked against the derived universe only\n' "${INVENTORY#$ROOT/}" >> "$SUB"
  fi
  finish "§4 rows = the $nu-screen universe, modes and CTAs valid and found in the views"
}

# ---------- AC-009 ----------
ac009() {
  begin AC-009
  section "$DESIGN" '^### 12\.1 .*Design Waivers' > "$T/s121"
  [ -s "$T/s121" ] || { bad "§12.1 Design Waivers heading not found"; finish ""; return; }
  tables < "$T/s121" | awk -F'\t' -v US="$US" '$1 == 1 && $2 == "H" { print "H\t" $3 } $1 == 1 && $2 == "D" { d++ } END { print "D\t" d + 0 }' > "$T/w"
  h=$(grep '^H' "$T/w" | cut -f2)
  if [ -z "$h" ]; then bad "§12.1 holds no table"
  else
    want5=$(printf 'Rule%sScope%sReason%sApprover%sDate' "$US" "$US" "$US" "$US")
    if [ "$h" = "$want5" ]; then ok "§12.1 columns are exactly Rule, Scope, Reason, Approver, Date"; else bad "§12.1 columns are [$(printf '%s' "$h" | tr "$US" ',')], need Rule,Scope,Reason,Approver,Date"; fi
    d=$(grep '^D' "$T/w" | cut -f2)
    if [ "$d" -eq 0 ]; then ok "§12.1 has no data rows"; else bad "§12.1 has $d data row(s), DD-8 starts it empty"; fi
  fi
  finish "Design Waivers table: five columns, no rows"
}

# ---------- AC-010 ----------
clause_ids() { # writes $T/ids.active, $T/ids.retired, $T/ids.problems
  awk -v ret_pat='^### 12\\.2' '
    function lvl(s,  n) { n = 0; while (substr(s, n + 1, 1) == "#") n++; return n }
    { line = $0; isf = (line ~ /^[ \t]*```/) }
    !fence && /^#+ / { l = lvl(line)
      if (l == 2) { sec = 0; if (match(line, /^## [0-9]+\./)) sec = substr(line, 4, RLENGTH - 4) + 0; sub12 = ""; mode = "" }
      if (l <= 3) { mode = ""; if (line ~ /^### 12\.2/) mode = "ret"; else if (line ~ /^### 12\.1/) mode = "waiver" }
      if (l == 4 && mode == "") mode = "" }
    !fence && !/^#+ / {
      tok = ""
      if (match(line, /^[ \t]*([-*+]|[0-9]+[.)])[ \t]+[^ \t]+/)) { t = substr(line, RSTART, RLENGTH); sub(/^[ \t]*([-*+]|[0-9]+[.)])[ \t]+/, "", t); tok = t }
      else if (line ~ /^[ \t]*\|/) { t = line; sub(/^[ \t]*\|[ \t]*/, "", t); sub(/[ \t]*\|.*$/, "", t); tok = t }
      if (tok != "") { raw = tok; gsub(/[*`]/, "", tok); sub(/[:.)]$/, "", tok)
        if (tok ~ /^[0-9][0-9]?[-.][0-9][0-9]?[0-9]?$/ && mode != "waiver") {
          if (raw ~ /^\*\*|^`/) printf "PROB\t%d: ID %s must be plain text, not bold or code\n", NR, raw
          else if (tok !~ /^[1-9][0-9]?-[0-9][0-9]$/) printf "PROB\t%d: malformed ID %s, form is <section>-<nn>\n", NR, tok
          else if (mode == "ret") printf "RET\t%s\n", tok
          else { split(tok, a, "-"); if (a[1] + 0 != sec) printf "PROB\t%d: ID %s sits in section %d\n", NR, tok, sec; printf "ACT\t%s\t%d\n", tok, NR } } } }
    { if (isf) fence = !fence }' "$DESIGN" > "$T/idraw"
  grep '^ACT' "$T/idraw" | cut -f2 | sort > "$T/ids.all"; sort -u "$T/ids.all" > "$T/ids.active"
  grep '^RET' "$T/idraw" | cut -f2 | sort -u > "$T/ids.retired"
  grep '^PROB' "$T/idraw" | cut -f2 > "$T/ids.problems"
}
ac010() {
  begin AC-010
  clause_ids
  na=$(wc -l < "$T/ids.active" | tr -d ' ')
  if [ "$na" -eq 0 ]; then bad "design.md carries no clause ID (<section>-<nn>)"; else ok "$na distinct clause IDs found"; fi
  uniq -d "$T/ids.all" | while IFS= read -r d; do printf 'duplicate ID %s at lines %s\n' "$d" "$(grep -F "ACT$TAB$d$TAB" "$T/idraw" | cut -f3 | tr '\n' ' ')"; done | bad_stdin ''
  bad_stdin 'line ' < "$T/ids.problems"
  if grep -qE '^### 12\.2 .*Retired clause IDs' "$DESIGN"; then ok "§12.2 Retired clause IDs register exists"; else bad "§12.2 Retired clause IDs register not found"; fi
  comm -12 "$T/ids.active" "$T/ids.retired" | sed 's/^/active ID is also in the retired register: /' | bad_stdin ''
  finish "$na IDs unique, well formed, prefixed by their section, none retired"
}

# ---------- AC-011 ----------
ac011() {
  begin AC-011
  if [ ! -f "$RUNBOOK" ]; then bad "runbook not found: ${RUNBOOK#$ROOT/}"
  else
    awk '{ s = $0; base = 0
           while (match(s, /#[0-9A-Fa-f]+/)) {
             tok = substr(s, RSTART, RLENGTH); n = RLENGTH - 1
             pre = (base + RSTART > 1) ? substr($0, base + RSTART - 1, 1) : ""; nx = substr(s, RSTART + RLENGTH, 1)
             same = (n == 3 && substr(tok, 2, 1) == substr(tok, 3, 1) && substr(tok, 3, 1) == substr(tok, 4, 1))
             if ((n == 3 || n == 6 || n == 8) && nx !~ /[A-Za-z0-9_-]/ && pre !~ /[A-Za-z0-9&]/ && (tok ~ /[A-Fa-f]/ || n != 3 || same)) { printf "%d:%s  (%s)\n", NR, substr($0, 1, 60), tok; break }
             base += RSTART + RLENGTH - 1; s = substr(s, RSTART + RLENGTH) } }' "$RUNBOOK" > "$T/hex"
    if [ -s "$T/hex" ]; then sed 's/^/runbook line /' "$T/hex" | bad_stdin 'hex value: '; else ok "no hex value in the runbook"; fi
    { grep -oE '`[0-9]{1,2}-[0-9]{2}`' "$RUNBOOK" | tr -d '`'; grep -oE '§[0-9]{1,2}-[0-9]{2}' "$RUNBOOK" | tr -d '§'; } | sort -u > "$T/cited"
    clause_ids
    if [ ! -s "$T/cited" ]; then bad "runbook cites no clause ID (backticked <section>-<nn>)"
    else
      comm -23 "$T/cited" "$T/ids.active" | sed 's/^/runbook cites clause ID missing from design.md: /' > "$T/cmiss"
      if [ -s "$T/cmiss" ]; then bad_stdin '' < "$T/cmiss"; else ok "all $(wc -l < "$T/cited" | tr -d ' ') clause IDs the runbook cites exist in design.md"; fi
    fi
  fi
  if [ ! -f "$MAP" ]; then bad "composition map not found: ${MAP#$ROOT/}"
  elif grep -qF 'redesign-screen-pattern.md' "$MAP"; then ok "frontend-composition-map.md links redesign-screen-pattern.md"
  else bad "frontend-composition-map.md does not link redesign-screen-pattern.md"; fi
  finish "runbook has no hex value and cites existing clause IDs; the map links it"
}

# ---------- AC-012 ----------
ac012() {
  begin AC-012
  awk '/^## [0-9]+\. / { n = substr($0, 4); sub(/\..*/, "", n); h = $0; sub(/^## [0-9]+\. /, "", h); print n "|" h }' "$DESIGN" > "$T/tops"
  want13="1|Product Experience Principles
2|Information Architecture
3|Primary User Flows
4|Screen Inventory
5|Navigation Model
6|Layout Patterns
7|Design Tokens
8|Component Inventory
9|Responsive Behavior
10|Accessibility Expectations
11|Dark Mode Behavior
12|Design Decisions
13|Open Gaps / Open Questions"
  printf '%s\n' "$want13" > "$T/want13"
  if diff "$T/want13" "$T/tops" > "$T/topdiff"; then ok "§1-§13 keep their numbers and titles (NF-002)"; else grep '^[<>]' "$T/topdiff" | sed 's/^</expected /;s/^>/found    /' | bad_stdin 'top-level sections changed: '; fi
  while IFS='|' read -r file pat secs; do
    f=$ROOT/$file
    [ -f "$f" ] || { bad "$file: citer file not found"; continue; }
    ln=$(grep -nF -- "$pat" "$f" | head -1 | cut -d: -f1)
    [ -n "$ln" ] || { bad "$file: no line contains '$pat' any more (citer moved or reworded)"; continue; }
    text=$(sed -n "${ln}p" "$f")
    for st in $(printf '%s' "$secs" | tr ';' ' '); do
      s=${st%%=*}; title=${st#*=}; title=$(printf '%s' "$title" | tr '_' ' '); es=$(printf '%s' "$s" | esc)
      printf '%s' "$text" | grep -Eq "§$es([^0-9]|\$)" || { bad "$file:$ln no longer cites §$s"; continue; }
      case "$s" in *.*) hre="^### $es ";; *) hre="^## $es\\. ";; esac
      if grep -Ei "$hre.*$title" "$DESIGN" > /dev/null; then ok "$file:$ln cites §$s '$title' and it exists"; else bad "$file:$ln cites §$s '$title', design.md has no such heading"; fi
    done
  done <<'CITERS'
docs/specs/domain/projects/requirements.md|Related UX/UI Design sections|3.1=Annual_planning;4.4=Projects;6.1=Standard_form;6.3=Expandable
docs/specs/domain/ai-services/requirements.md|Related UX/UI Design sections|2=Information_Architecture;4=Screen_Inventory;5=Navigation_Model
docs/specs/changes/retire-covid19-impact-section/requirements.md|Related UX/UI Design sections|4=Screen_Inventory
docs/specs/changes/retire-covid19-impact-section/design.md|ux-ui/design.md` §4|4=Screen_Inventory
docs/specs/changes/retire-covid19-impact-section/tasks.md|ux-ui/design.md` §4|4=Screen_Inventory
docs/specs/general-setup/requirements.md|design.md §3, §6.3|3=Primary_User_Flows;6.3=Expandable
docs/trd/trd.md|ux-ui/design.md` §8|8=Component_Inventory
docs/trd/trd.md|ADR-11|11=Dark_Mode
CITERS
  # prd.md §9 #8 must point at the section holding the per-program visual identity question (FN-018)
  if [ ! -f "$PRD" ]; then bad "prd.md not found"
  else
    pl=$(grep -F 'Per-program visual identity' "$PRD" | head -1)
    if printf '%s' "$pl" | grep -Eq 'design\.md`? §13[^0-9]*#3'; then ok "prd.md §9 #8 cites design.md §13 #3"
    else bad "prd.md §9 #8 does not cite design.md §13 #3 (reads: $(printf '%s' "$pl" | grep -oE 'design\.md`? §[0-9.]+( #[0-9]+)?' | head -1))"; fi
  fi
  section "$DESIGN" '^## 13\.' | grep -Eq '^3\. \*\*Per-program visual identity' && ok "design.md §13 item 3 is the per-program visual identity gap" || bad "design.md §13 item 3 is not the per-program visual identity gap"
  finish "every P-11 citer resolves to an existing section, prd.md points at §13 #3"
}

# ---------- AC-013 ----------
ac013() {
  begin AC-013
  git -C "$ROOT" log --format=%H --grep "^\\[SPEC:$SPEC\\]" > "$T/commits" 2>/dev/null
  nc=$(wc -l < "$T/commits" | tr -d ' ')
  if [ "$nc" -eq 0 ]; then bad "no commit with subject prefix [SPEC:$SPEC] found (no evidence)"; finish ""; return; fi
  : > "$T/files"
  while IFS= read -r c; do git -C "$ROOT" diff-tree --root -m --no-commit-id --name-only -r "$c" | sed "s/^/$(printf '%s' "$c" | cut -c1-10) /" >> "$T/files"; done < "$T/commits"
  awk '{ f = $2; if (!(f ~ /^docs\// || f ~ /^reports\// || f == "CLAUDE.md")) print "commit " $1 " touches " f }' "$T/files" | bad_stdin ''
  awk '$2 == "DESIGN.md" || $2 == "PRODUCT.md" { print "commit " $1 " touches root " $2 }' "$T/files" | bad_stdin ''
  ok "$nc epic commits, $(wc -l < "$T/files" | tr -d ' ') file touches, checked against docs/ reports/ CLAUDE.md"
  finish "$nc epic commits touch only docs/, reports/ and CLAUDE.md"
}

for ac in 001 003 004 005 006 007 008 009 010 011 012 013; do want "AC-$ac" && "ac$ac"; done
if want AC-002 || [ -z "$ONLY" ]; then
  cat <<'OWN'
OWNER AC-002 §7.5 clause text (token use, one namespace, class-weight resets, no screen-local palette) - no script part (DD-9)
OWNER AC-003 wording of the cpi entry (DD-10)
OWNER AC-005 the forms.ftl rule text
OWNER AC-007 the phone-stance sentence keeps its meaning
OWNER AC-008 per-row CTA decisions at the T02 pause (a selector in the FTL proves presence, not that it is the main action)
OWNER AC-011 runbook covers steps 1-12
OWNER AC-012 each citer still holds what it claims
OWN
fi
if [ -s "$T/verdicts.fail" ]; then exit 1; fi
exit 0
