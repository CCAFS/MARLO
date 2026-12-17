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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.Test;
import org.pentaho.reporting.engine.classic.core.util.TypedTableModel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * The deliverable columns that are never highlighted are plain text cells. They must read as the HTML cells they
 * replaced did, where the renderer dropped surrounding whitespace and collapsed inner runs of it, and a blank one must
 * get a plain non-breaking space: the HTML blank would print its tags in a plain cell.
 */
public class SearchTermsSummaryActionPlainCellTest {

  private static final String REPORT = "/pentaho/crp/SearchTerms.prpt";
  private static final String DELIVERABLES_LAYOUT = "subreport2/layout.xml";
  // A message element bound to a column; the tempered dot never runs past the element's own end tag
  private static final Pattern MESSAGE = Pattern
    .compile("<message([^>]*)>(?:(?!</message>).)*?<core:value>\\$\\((\\w+)\\)</core:value>", Pattern.DOTALL);
  // Text columns the deliverables sheet highlights; they stay HTML
  private static final Set<String> HTML_DELIVERABLE_COLUMNS =
    new HashSet<>(Arrays.asList("dev_title", "gender", "youth", "capacityDevelopment"));

  private static final String HTML_VALUE = "<font size=2 face='Segoe UI' color='#000000'>Report</font>";

  private static String deliverablesLayout() throws IOException {
    try (InputStream report = SearchTermsSummaryActionPlainCellTest.class.getResourceAsStream(REPORT)) {
      assertNotNull(REPORT + " is not on the classpath", report);
      try (ZipInputStream zip = new ZipInputStream(report)) {
        for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
          if (DELIVERABLES_LAYOUT.equals(entry.getName())) {
            ByteArrayOutputStream content = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int read = zip.read(buffer); read != -1; read = zip.read(buffer)) {
              content.write(buffer, 0, read);
            }
            return new String(content.toByteArray(), StandardCharsets.UTF_8);
          }
        }
      }
    }
    throw new AssertionError(DELIVERABLES_LAYOUT + " is missing from " + REPORT);
  }

  private static TypedTableModel model() {
    return new TypedTableModel(new String[] {"plain", "html", "phaseID"},
      new Class[] {String.class, String.class, Long.class}, 0);
  }

  @Test
  public void surroundingWhitespaceIsRemoved() {
    assertEquals("Reports and other publications",
      SearchTermsSummaryAction.plainCell("Reports and other publications "));
  }

  @Test
  public void innerRunsOfWhitespaceBecomeOneSpace() {
    assertEquals("AGNES - African Group of Negotiators Expert Support",
      SearchTermsSummaryAction.plainCell("AGNES  - African Group of\nNegotiators\tExpert Support"));
  }

  @Test
  public void textThatLooksLikeMarkupIsKept() {
    assertEquals("Doe, Jane <j.doe@example.org>", SearchTermsSummaryAction.plainCell("Doe, Jane <j.doe@example.org>"));
  }

  @Test
  public void noValueIsAnEmptyCell() {
    assertEquals("", SearchTermsSummaryAction.plainCell(null));
    assertEquals("", SearchTermsSummaryAction.plainCell("   "));
  }

  @Test
  public void aBlankPlainCellGetsAPlainNonBreakingSpace() {
    TypedTableModel model = model();
    SearchTermsSummaryAction.addRowWithVisibleCells(model, new Object[] {"", "x", null},
      Collections.singleton("plain"));
    SearchTermsSummaryAction.addRowWithVisibleCells(model, new Object[] {null, "x", null},
      Collections.singleton("plain"));

    assertEquals(SearchTermsSummaryAction.PLAIN_BLANK_CELL, model.getValueAt(0, 0));
    assertEquals(SearchTermsSummaryAction.PLAIN_BLANK_CELL, model.getValueAt(1, 0));
    // A non-breaking space (U+00A0): trim() and \s keep it, so the cell is never empty
    assertEquals(1, SearchTermsSummaryAction.PLAIN_BLANK_CELL.length());
    assertEquals(0xA0, SearchTermsSummaryAction.PLAIN_BLANK_CELL.charAt(0));
  }

  @Test
  public void aBlankHtmlCellKeepsTheHtmlBlank() {
    TypedTableModel model = model();
    SearchTermsSummaryAction.addRowWithVisibleCells(model, new Object[] {"x", null, null},
      Collections.singleton("plain"));
    SearchTermsSummaryAction.addRowWithVisibleCells(model,
      new Object[] {"x", "<font size=2 face='Segoe UI' color='#000000'></font>", null}, Collections.singleton("plain"));

    assertEquals(SearchTermsSummaryAction.BLANK_CELL, model.getValueAt(0, 1));
    assertEquals(SearchTermsSummaryAction.BLANK_CELL, model.getValueAt(1, 1));
  }

  @Test
  public void valuesAndNonTextColumnsAreLeftAlone() {
    TypedTableModel model = model();
    SearchTermsSummaryAction.addRowWithVisibleCells(model, new Object[] {"P123", HTML_VALUE, null},
      Collections.singleton("plain"));
    SearchTermsSummaryAction.addRowWithVisibleCells(model, new Object[] {"P124", HTML_VALUE, 429L},
      Collections.singleton("plain"));

    assertEquals("P123", model.getValueAt(0, 0));
    assertEquals(HTML_VALUE, model.getValueAt(0, 1));
    assertNull(model.getValueAt(0, 2));
    assertEquals(429L, model.getValueAt(1, 2));
  }

  @Test
  public void theReportRendersExactlyThePlainColumnsAsPlainText() throws IOException {
    Set<String> plain = new HashSet<>();
    Set<String> html = new HashSet<>();
    Matcher message = MESSAGE.matcher(deliverablesLayout());
    while (message.find()) {
      String column = message.group(2);
      // The headers are i18n parameters, not model columns
      if (column.startsWith("i8n")) {
        continue;
      }
      if (message.group(1).contains("core:rich-text-type=\"text/html\"")) {
        html.add(column);
      } else {
        plain.add(column);
      }
    }

    assertEquals(SearchTermsSummaryAction.PLAIN_DELIVERABLE_COLUMNS, plain);
    assertEquals(HTML_DELIVERABLE_COLUMNS, html);
  }
}
