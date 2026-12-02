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

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import freemarker.core.HTMLOutputFormat;
import freemarker.core.ParseException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * CHG-PARTUNIT-001 /akili-test G1 (UI-002, RM-001, requirements section 7 D8, parse half): the review templates are
 * parsed by FreeMarker's own parser, configured as Struts 6.8 configures it for every MARLO view
 * ({@code FreemarkerManager.createConfiguration}: incompatible improvements 2.3.28, HTML output format, auto-escaping
 * enabled if the format defaults to it; design P-35). The tag syntax is pinned to square brackets, the syntax every
 * MARLO view declares with {@code [#ftl]}. Nothing is rendered: an unknown user directive such as {@code [@s.text]} is
 * only resolved at render time, so a red test here means the template cannot be loaded at all and the screen fails
 * for every user, which is the T07 defect class (a {@code />} closing a square-bracket tag).
 */
public class PartnerRequestReviewTemplatesParseTest {

  private static final Path WEB_INF = Paths.get("src/main/webapp/WEB-INF");

  /** The configuration of the views as far as parsing goes; the template loader is not needed to parse. */
  private static Configuration strutsLikeConfiguration() {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    return configuration;
  }

  private static Template parse(String name, Reader source) throws IOException {
    return new Template(name, source, strutsLikeConfiguration());
  }

  private static void assertParses(String relativePath) throws IOException {
    Path file = WEB_INF.resolve(relativePath);
    assertTrue("the template must exist: " + file, Files.isRegularFile(file));
    String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    try {
      Template template = parse("/WEB-INF/" + relativePath, new StringReader(source));
      assertEquals("the parsed template is HTML output", HTMLOutputFormat.INSTANCE, template.getOutputFormat());
    } catch (ParseException e) {
      fail(relativePath + " does not parse, so the screen cannot load: " + e.getMessage());
    }
  }

  // ---- The harness is the one that rejects what the application rejects ---------------------------------------

  @Test
  public void theHarnessRejectsALegacyHtmlEscapeAsTheApplicationDoes() throws IOException {
    try {
      parse("inline-html-escape", new StringReader("[#ftl]\n<p>${message?html}</p>\n"));
      fail("?html must be a parse error under the HTML output format with auto-escaping (design P-35)");
    } catch (ParseException e) {
      assertTrue(e.getMessage(), e.getMessage().contains("?html"));
    }
  }

  @Test
  public void theHarnessRejectsASquareBracketTagClosedWithAnAngleBracket() throws IOException {
    try {
      parse("inline-angle-close", new StringReader("[#ftl]\n[#if x??]<span>[@s.text name=\"k\" /></span>[/#if]\n"));
      fail("a square-bracket user directive closed with '/>' must not parse (the T07 defect)");
    } catch (ParseException e) {
      assertTrue(e.getMessage(), e.getMessage().length() > 0);
    }
  }

  @Test
  public void theHarnessAcceptsAnUnknownUserDirectiveBecauseItIsResolvedOnlyWhenRendering() throws IOException {
    Template template = parse("inline-user-directive", new StringReader("[#ftl]\n<p>[@s.text name=\"k\" /]</p>\n"));
    assertEquals(HTMLOutputFormat.INSTANCE, template.getOutputFormat());
  }

  // ---- The templates of the review screen parse ----------------------------------------------------------------

  @Test
  public void theCardMacrosParse() throws IOException {
    assertParses("global/macros/institutionRequestMacro.ftl");
  }

  @Test
  public void theSharedReviewBodyParses() throws IOException {
    assertParses("global/views/partnerRequests/reviewBody.ftl");
  }

  @Test
  public void theAdminShellParses() throws IOException {
    assertParses("crp/views/admin/marloInstitutions.ftl");
  }

  @Test
  public void theSuperadminMenuParses() throws IOException {
    assertParses("global/views/superadmin/menu-superadmin.ftl");
  }

  @Test
  public void theAdminMenuParses() throws IOException {
    assertParses("crp/views/admin/menu-admin.ftl");
  }

  @Test
  public void theGlobalMessagesTemplateParses() throws IOException {
    assertParses("global/pages/generalMessages.ftl");
  }

  @Test
  public void theRequestPageParses() throws IOException {
    assertParses("global/pages/partnersSave.ftl");
  }
}
