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
 * CHG-TIPRM-001-T01: the menu templates edited by the TIP removal are parsed by FreeMarker's own parser, configured as
 * Struts configures it for every MARLO view (HTML output format, square-bracket tag syntax). Nothing is rendered: a red
 * test here means the template cannot be loaded at all (for example a trailing comma or a missing closing bracket in a
 * menu sequence) and the screen fails for every user.
 */
public class SuperadminMenuTemplatesParseTest {

  private static final Path WEB_INF = Paths.get("src/main/webapp/WEB-INF");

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
    String name = "/WEB-INF/" + relativePath;
    try {
      Template template = parse(name, new StringReader(source));
      assertEquals("the parsed template carries the name it was loaded under", name, template.getName());
      assertEquals("the parsed template is HTML output", HTMLOutputFormat.INSTANCE, template.getOutputFormat());
    } catch (ParseException e) {
      fail(relativePath + " does not parse, so the screen cannot load: " + e.getMessage());
    }
  }

  @Test
  public void theHarnessRejectsAnUnclosedMenuSequence() throws IOException {
    try {
      String source = "[#ftl]\n[#assign m = [\n  { 'slug': 'a' },\n  { 'slug': 'b' },\n/]\n";
      parse("inline-unclosed", new StringReader(source));
      fail("a menu sequence with a trailing comma and no closing bracket must not parse");
    } catch (ParseException e) {
      assertTrue(e.getMessage(), e.getMessage().length() > 0);
    }
  }

  @Test
  public void theMainMenuParses() throws IOException {
    assertParses("global/pages/main-menu.ftl");
  }

  @Test
  public void theSuperadminMenuParses() throws IOException {
    assertParses("global/views/superadmin/menu-superadmin.ftl");
  }

  @Test
  public void theReportsManagementViewParses() throws IOException {
    assertParses("global/views/superadmin/reportsManagement.ftl");
  }
}
