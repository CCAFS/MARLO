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

import org.cgiar.ccafs.marlo.data.manager.CustomParameterManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterSectionManager;
import org.cgiar.ccafs.marlo.utils.APConfig;

import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.opensymphony.xwork2.ActionContext;
import com.opensymphony.xwork2.ObjectFactory;
import com.opensymphony.xwork2.config.Configuration;
import com.opensymphony.xwork2.config.ConfigurationProvider;
import com.opensymphony.xwork2.inject.Container;
import com.opensymphony.xwork2.inject.ContainerBuilder;
import com.opensymphony.xwork2.inject.Scope;
import com.opensymphony.xwork2.interceptor.ParametersInterceptor;
import com.opensymphony.xwork2.util.ValueStack;
import com.opensymphony.xwork2.util.ValueStackFactory;
import com.opensymphony.xwork2.util.location.LocatableProperties;
import org.apache.struts2.config.StrutsXmlConfigurationProvider;
import org.apache.struts2.dispatcher.HttpParameters;
import org.apache.struts2.junit.XWorkJUnit4TestCase;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECSECT-001-T07, premise P-23 (design DD-5): Struts 6.8.0 binds a posted
 * {@code sectionAssignments['<key>']} into the {@code Map<String,String>} of the action. The container is the one the
 * application configures (Struts' own {@code struts-default.xml} and the real {@code struts.xml} with every
 * constant), and the binding is done by the real {@code params} interceptor class on a real value stack, so a
 * parameter-name pattern, an exclusion or an {@code @StrutsParameter} requirement that would drop the entry makes
 * this test fail. Only the {@link ObjectFactory} is replaced, because the production one is Spring's.
 */
public class SectionAssignmentsBindingTest extends XWorkJUnit4TestCase {

  /** The params interceptor, with its protected steps made callable. */
  private static final class ExposedParametersInterceptor extends ParametersInterceptor {

    private static final long serialVersionUID = 1L;

    boolean accepts(String name, Object action) {
      return this.isAcceptableParameter(name, action);
    }

    void bind(Object action, ValueStack stack, Map<String, String[]> raw) {
      this.applyParameters(action, stack, HttpParameters.create(raw).build());
    }
  }

  /** The production factory is Spring's, which needs no public no-arg constructor: the MARLO actions have none. */
  public static class TestObjectFactory extends ObjectFactory {

    private static final long serialVersionUID = 1L;

    @Override
    public boolean isNoArgConstructorRequired() {
      return false;
    }
  }

  /** Registers the test object factory in place of the Spring one named in struts.xml. */
  private static final class FactoryProvider implements ConfigurationProvider {

    @Override
    public void destroy() {
      // nothing to release
    }

    @Override
    public void init(Configuration configuration) {
      // nothing to initialise
    }

    @Override
    public void loadPackages() {
      // the packages come from the XML providers
    }

    @Override
    public boolean needsReload() {
      return false;
    }

    @Override
    public void register(ContainerBuilder builder, LocatableProperties props) {
      builder.factory(ObjectFactory.class, Container.DEFAULT_NAME, TestObjectFactory.class, Scope.SINGLETON);
      props.setProperty("struts.i18n.encoding", "UTF-8");
    }
  }

  /**
   * The struts2-json plugin's own {@code struts-plugin.xml}: the real struts.xml extends {@code json-default}. The
   * convention and spring plugins ship a file of the same name that needs the servlet container, so they are left out.
   */
  private static final class JsonPluginProvider extends StrutsXmlConfigurationProvider {

    JsonPluginProvider() {
      super("struts-plugin.xml");
    }

    @Override
    protected Iterator<URL> getConfigurationUrls(String fileName) throws IOException {
      List<URL> json = new ArrayList<URL>();
      Iterator<URL> all = super.getConfigurationUrls(fileName);
      while (all.hasNext()) {
        URL url = all.next();
        if (url.toString().contains("struts2-json-plugin")) {
          json.add(url);
        }
      }
      return json.iterator();
    }
  }

  private static Object unusable(Class<?> type) {
    return Proxy.newProxyInstance(SectionAssignmentsBindingTest.class.getClassLoader(), new Class<?>[] {type},
      new InvocationHandler() {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
          throw new AssertionError("binding must not reach " + type.getSimpleName() + "." + method.getName());
        }
      });
  }

  private CrpParametersAction action;

  @Before
  public void loadRealConfiguration() {
    this.loadConfigurationProviders(new StrutsXmlConfigurationProvider("struts-default.xml"),
      new JsonPluginProvider(), new StrutsXmlConfigurationProvider("struts.xml"), new FactoryProvider());
    action = new CrpParametersAction(new APConfig() {
    }, (GlobalUnitManager) unusable(GlobalUnitManager.class),
      (CustomParameterManager) unusable(CustomParameterManager.class),
      (ParameterManager) unusable(ParameterManager.class),
      (ParameterSectionManager) unusable(ParameterSectionManager.class));
  }

  @After
  public void clear() {
    ActionContext.clear();
  }

  private ExposedParametersInterceptor interceptor() {
    ExposedParametersInterceptor interceptor = new ExposedParametersInterceptor();
    this.container.inject(interceptor);
    return interceptor;
  }

  @Test
  public void theConfiguredNamePatternAcceptsAMapEntryForEveryShapeOfKey() {
    ExposedParametersInterceptor interceptor = this.interceptor();
    for (String key : new String[] {"crp_lp6_active", "a", "crp_has_contact_point", "key_with_digits_123",
      "x_2345678901234567890123456789012345678901234567890123456789012"}) {
      String name = "sectionAssignments['" + key + "']";
      assertTrue("the params interceptor must accept " + name, interceptor.accepts(name, action));
    }
  }

  @Test
  public void theHarnessRejectsAMapEntryTheConfiguredPatternDoesNotAllow() {
    ExposedParametersInterceptor interceptor = this.interceptor();
    assertFalse(interceptor.accepts("sectionAssignments[crp lp6]", action));
    assertFalse(interceptor.accepts("sectionAssignments['a.b']", action));
  }

  @Test
  public void aPostedEntryIsBoundIntoTheMapOfTheAction() {
    ValueStack stack = this.container.getInstance(ValueStackFactory.class).createValueStack();
    ActionContext.of(stack.getContext()).withValueStack(stack).bind();
    stack.push(action);

    Map<String, String[]> raw = new HashMap<String, String[]>();
    raw.put("sectionAssignments['crp_lp6_active']", new String[] {"3"});
    raw.put("sectionAssignments['crp_has_contact_point']", new String[] {""});
    this.interceptor().bind(action, stack, raw);

    assertEquals("both entries are bound", 2, action.getSectionAssignments().size());
    assertEquals("3", action.getSectionAssignments().get("crp_lp6_active"));
    assertEquals("a blank value is bound as an empty string", "", action.getSectionAssignments().get(
      "crp_has_contact_point"));
    assertFalse(action.getSectionAssignments().containsKey("sectionAssignments"));
  }
}
