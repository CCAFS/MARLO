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

package org.cgiar.ccafs.marlo.utils;

import org.cgiar.ccafs.marlo.data.model.Deliverable;

import java.io.File;
import java.util.List;

import com.google.gson.JsonObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * A draft written by autoSave.js is the form serialized as flat keys. The elementsListComponent macro (forms.ftl) adds
 * an empty "list[]" marker to every list it renders, and reading a draft that held one threw
 * {@code NumberFormatException: For input string: ""} from getListJsonParent, so the form that loads the draft failed
 * with a 500 (production OICR form, July 2022; deliverable form, 2026-12-11). These tests read drafts holding the
 * marker through the public entry point.
 */
public class AutoSaveReaderTest {

  /** The object a draft is read back into, as an action's entity would be. */
  public static class Draft {

    public Long id;
    public String title;
    public List<Item> items;
    public Info info;
  }

  /** A nested object holding its own list, read through the one-to-one path. */
  public static class Info {

    public List<Item> links;
  }

  /** A list element. */
  public static class Item {

    public Long id;
    public String name;
  }

  /** An entity holding a file, as ProjectCommunication does: every Deliverable and Project draft reaches one. */
  public static class WithFile {

    public Long id;
    public File file;
  }

  private static JsonObject draft(String... keysAndValues) {
    JsonObject json = new JsonObject();
    json.addProperty("className", Draft.class.getName());
    for (int i = 0; i < keysAndValues.length; i += 2) {
      json.addProperty(keysAndValues[i], keysAndValues[i + 1]);
    }
    return json;
  }

  private static Draft read(JsonObject json) {
    return (Draft) new AutoSaveReader().readFromJson(json);
  }

  @Test
  public void emptyListMarkerNextToRowsKeepsTheRows() {
    Draft draft = read(draft("id", "7", "title", "Draft title", "items[0].id", "11", "items[0].name", "first",
      "items[1].id", "12", "items[1].name", "second", "items[]", ""));

    assertNotNull(draft);
    assertEquals(Long.valueOf(7), draft.id);
    assertEquals("Draft title", draft.title);
    assertEquals(2, draft.items.size());
    assertEquals(Long.valueOf(11), draft.items.get(0).id);
    assertEquals("first", draft.items.get(0).name);
    assertEquals(Long.valueOf(12), draft.items.get(1).id);
    assertEquals("second", draft.items.get(1).name);
  }

  @Test
  public void emptyListMarkerAloneLeavesTheListOut() {
    Draft draft = read(draft("id", "7", "title", "Draft title", "items[]", ""));

    assertNotNull(draft);
    assertEquals("Draft title", draft.title);
    assertNull("a list with no rows is not read as one empty row", draft.items);
  }

  @Test
  public void emptyListMarkerInsideANestedObjectKeepsItsRows() {
    Draft draft = read(draft("id", "7", "info.links[0].id", "21", "info.links[0].name", "link", "info.links[]", ""));

    assertNotNull(draft);
    assertNotNull(draft.info);
    assertEquals(1, draft.info.links.size());
    assertEquals(Long.valueOf(21), draft.info.links.get(0).id);
    assertEquals("link", draft.info.links.get(0).name);
  }

  @Test
  public void draftWithoutTheMarkerReadsAsBefore() {
    Draft draft = read(draft("id", "7", "title", "Draft title", "items[0].id", "11", "items[0].name", "first"));

    assertNotNull(draft);
    assertEquals(1, draft.items.size());
    assertEquals("first", draft.items.get(0).name);
  }

  /*
   * On Java 17 without "--add-opens java.base/java.io" (the embedded cargo:run of the run scripts, and this test JVM),
   * Gson could not build an adapter for a java.io.File field, readFromJson returned null, and the form that loads the
   * draft failed with a 500 one step later (DeliverableAction.prepare dereferenced the null deliverable).
   */
  @Test
  public void entityWithAFileFieldIsRead() {
    JsonObject json = new JsonObject();
    json.addProperty("className", WithFile.class.getName());
    json.addProperty("id", "5");

    WithFile read = (WithFile) new AutoSaveReader().readFromJson(json);

    assertNotNull(read);
    assertEquals(Long.valueOf(5), read.id);
    assertNull("a draft never carries a file", read.file);
  }

  @Test
  public void deliverableDraftWithTheListMarkersIsRead() {
    JsonObject json = new JsonObject();
    json.addProperty("className", Deliverable.class.getName());
    json.addProperty("id", "25082");
    json.addProperty("deliverableInfo.title", "Draft title");
    json.addProperty("deliverableRegions[]", "");
    json.addProperty("sharedDeliverables[]", "");

    Deliverable deliverable = (Deliverable) new AutoSaveReader().readFromJson(json);

    assertNotNull(deliverable);
    assertEquals(Long.valueOf(25082), deliverable.getId());
    assertEquals("Draft title", deliverable.getDeliverableInfo().getTitle());
  }
}
