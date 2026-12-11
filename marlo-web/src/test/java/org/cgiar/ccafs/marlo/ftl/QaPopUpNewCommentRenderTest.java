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

package org.cgiar.ccafs.marlo.ftl;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.cache.FileTemplateLoader;
import freemarker.core.Environment;
import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateDirectiveBody;
import freemarker.template.TemplateDirectiveModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import freemarker.template.TemplateModel;
import freemarker.template.TemplateScalarModel;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Guards the <em>New comment</em> box of the QA pop-up ({@code qaPopUpMultiple} in {@code forms.ftl}). On a read-only
 * form a reviewer who can leave comments must still get a writable textarea, and any other reader must get none. In
 * edit mode the box, and the <em>Reply</em> box of {@code qaCommentReplyBlock}, must stay as they were. The test
 * renders the real macro file with the Struts view configuration, so a change to the line that decides the box fails
 * here and not on the page.
 */
public class QaPopUpNewCommentRenderTest {

  private static final String FORMS = "/WEB-INF/global/macros/forms.ftl";

  private static final String NEW_COMMENT = "New comment";

  private static final String REPLY = "Reply";

  private static final Pattern HTML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

  private static final Pattern TEXTAREA = Pattern.compile("<textarea\\b([^>]*)>");

  private static final Pattern INPUT = Pattern.compile("<input\\b([^>]*)>");

  private static final Pattern ATTRIBUTE = Pattern.compile("([a-zA-Z-]+)=\"([^\"]*)\"");

  /** The {@code action} the macros read: the specificity is on and no field is marked as changed. */
  public static class FakeAction {

    public boolean hasSpecificities(String key) {
      return "feedback_new_comment_field_active".equals(key);
    }

    public Object changedField(String name) {
      return null;
    }
  }

  /** A {@code [@s.xxx]} tag that writes the value of its {@code name} parameter, or nothing. */
  private static TemplateDirectiveModel tag(final boolean writesName) {
    return new TemplateDirectiveModel() {

      @Override
      public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
        throws TemplateException, IOException {
        Object name = params.get("name");
        if (writesName && name instanceof TemplateScalarModel) {
          env.getOut().write(((TemplateScalarModel) name).getAsString());
        }
      }
    };
  }

  /** The view configuration as Struts 6.8 builds it, with the template errors rethrown. */
  private static Configuration configuration() throws IOException {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
    File webapp = new File("src/main/webapp");
    assertTrue("the webapp folder must exist: " + webapp.getAbsolutePath(), webapp.isDirectory());
    configuration.setTemplateLoader(new FileTemplateLoader(webapp));
    configuration.addAutoImport("customForm", FORMS);
    return configuration;
  }

  /** Renders the pop-up, with HTML comments removed because the browser never builds controls from them. */
  private static String render(boolean editable, boolean canLeaveComments) throws IOException, TemplateException {
    Map<String, TemplateDirectiveModel> s = new HashMap<>();
    s.put("text", tag(true));
    s.put("param", tag(false));
    s.put("property", tag(false));
    s.put("fielderror", tag(false));
    Map<String, Object> model = new HashMap<>();
    model.put("editable", editable);
    model.put("baseUrlCdn", "/cdn");
    model.put("s", s);
    model.put("action", new FakeAction());
    model.put("canLeave", canLeaveComments);
    Template template = new Template("popup",
      new StringReader("[@customForm.qaPopUpMultiple name=\"field\" index=0 canLeaveComments=canLeave /]"),
      configuration());
    Writer out = new StringWriter();
    template.process(model, out);
    return HTML_COMMENT.matcher(out.toString()).replaceAll("");
  }

  private static Map<String, String> attributes(String tagBody) {
    Map<String, String> attributes = new LinkedHashMap<>();
    Matcher matcher = ATTRIBUTE.matcher(tagBody);
    while (matcher.find()) {
      attributes.put(matcher.group(1), matcher.group(2).trim().replaceAll("\\s+", " "));
    }
    return attributes;
  }

  private static List<Map<String, String>> controls(String html, Pattern tag, String id) {
    List<Map<String, String>> found = new ArrayList<>();
    Matcher matcher = tag.matcher(html);
    while (matcher.find()) {
      Map<String, String> attributes = attributes(matcher.group(1));
      if (id.equals(attributes.get("id"))) {
        found.add(attributes);
      }
    }
    return found;
  }

  private static Map<String, String> expectedNewComment() {
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("rows", "4");
    expected.put("name", NEW_COMMENT);
    expected.put("id", NEW_COMMENT);
    expected.put("class", "limitWords-100 form-control input-sm optional");
    expected.put("placeholder", "Leave new comment");
    return expected;
  }

  private static Map<String, String> expectedReply() {
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("rows", "4");
    expected.put("name", REPLY);
    expected.put("id", REPLY);
    expected.put("class", "limitWords-100 form-control input-sm optional");
    expected.put("placeholder", "A comment is needed to change the status");
    return expected;
  }

  @Test
  public void readOnlyCommenterGetsWritableTextarea() throws Exception {
    String html = render(false, true);
    List<Map<String, String>> textareas = controls(html, TEXTAREA, NEW_COMMENT);
    assertEquals("a read-only form must give a commenter one New comment textarea", 1, textareas.size());
    assertEquals(NEW_COMMENT, textareas.get(0).get("name"));
    assertEquals(NEW_COMMENT, textareas.get(0).get("id"));
    assertTrue("the New comment box must not be a hidden input: " + controls(html, INPUT, NEW_COMMENT),
      controls(html, INPUT, NEW_COMMENT).isEmpty());
  }

  @Test
  public void readOnlyNonCommenterGetsNoWritableControl() throws Exception {
    String html = render(false, false);
    assertTrue("no New comment textarea is allowed", controls(html, TEXTAREA, NEW_COMMENT).isEmpty());
    for (Map<String, String> input : controls(html, INPUT, NEW_COMMENT)) {
      assertEquals("only a hidden input may carry the id New comment", "hidden", input.get("type"));
    }
  }

  @Test
  public void editModeRendersTheSameNewCommentBox() throws Exception {
    for (boolean canLeaveComments : new boolean[] {true, false}) {
      String html = render(true, canLeaveComments);
      List<Map<String, String>> textareas = controls(html, TEXTAREA, NEW_COMMENT);
      assertEquals("edit mode, canLeaveComments=" + canLeaveComments, 1, textareas.size());
      assertEquals("edit mode, canLeaveComments=" + canLeaveComments, expectedNewComment(), textareas.get(0));
      assertTrue(controls(html, INPUT, NEW_COMMENT).isEmpty());
    }
  }

  @Test
  public void replyBoxIsTheSameInEveryCombination() throws Exception {
    for (boolean editable : new boolean[] {true, false}) {
      for (boolean canLeaveComments : new boolean[] {true, false}) {
        String html = render(editable, canLeaveComments);
        String label = "editable=" + editable + ", canLeaveComments=" + canLeaveComments;
        List<Map<String, String>> textareas = controls(html, TEXTAREA, REPLY);
        assertEquals(label, 1, textareas.size());
        assertEquals(label, expectedReply(), textareas.get(0));
        assertTrue(label, controls(html, INPUT, REPLY).isEmpty());
      }
    }
  }

  @Test
  public void formsTemplateParses() throws Exception {
    Template template = configuration().getTemplate(FORMS);
    assertNotNull(template);
  }
}
