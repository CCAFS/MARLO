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

package org.cgiar.ccafs.marlo.utils.specificity;

import org.cgiar.ccafs.marlo.utils.specificity.SpecificityPreviewImages.PreviewPair;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECSIMP-001-T01 (FN-004, FN-005): the preview naming contract, and the image guard on the real folder.
 */
public class SpecificityPreviewImagesTest {

  private static final Path REAL_IMAGES = Paths.get("src/main/webapp/global/images/specificities");

  @Test
  public void guardOnRealFolderReportsNothing() throws IOException {
    Map<String, Long> sizes = new LinkedHashMap<String, Long>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(REAL_IMAGES)) {
      for (Path file : stream) {
        sizes.put(file.getFileName().toString(), Files.size(file));
      }
    }
    assertFalse("the real folder must not be empty", sizes.isEmpty());
    assertEquals(SpecificityPreviewImages.guard(sizes).toString(), 0, SpecificityPreviewImages.guard(sizes).size());
  }

  @Test
  public void guardReportsLoneFileByName() {
    Map<String, Long> sizes = new LinkedHashMap<String, Long>();
    sizes.put("x-off.png", 10L);
    List<String> messages = SpecificityPreviewImages.guard(sizes);
    assertEquals(messages.toString(), 1, messages.size());
    assertTrue(messages.get(0).startsWith("x-off.png"));
  }

  @Test
  public void guardReportsOversize() {
    Map<String, Long> sizes = new LinkedHashMap<String, Long>();
    sizes.put("x-off.png", SpecificityPreviewImages.MAX_SIZE_BYTES + 1);
    sizes.put("x-on.png", SpecificityPreviewImages.MAX_SIZE_BYTES);
    List<String> messages = SpecificityPreviewImages.guard(sizes);
    assertEquals(messages.toString(), 1, messages.size());
    assertTrue(messages.get(0).startsWith("x-off.png"));
  }

  @Test
  public void guardReportsBadNamesAndAmbiguity() {
    Map<String, Long> sizes = new LinkedHashMap<String, Long>();
    sizes.put("a-off.PNG", 1L);
    sizes.put("b-off.gif", 1L);
    sizes.put("c-of.png", 1L);
    sizes.put("d.png", 1L);
    sizes.put("e-off.png", 1L);
    sizes.put("e-off.jpg", 1L);
    sizes.put("e-on.png", 1L);
    List<String> messages = SpecificityPreviewImages.guard(sizes);
    assertEquals(messages.toString(), 5, messages.size());
    assertTrue(messages.get(4).contains("e-off.png") && messages.get(4).contains("e-off.jpg"));
  }

  @Test
  public void keyContainingStateTextIsParsedByTheAnchoredRule() {
    Map<String, PreviewPair> pairs =
      SpecificityPreviewImages.pair(Arrays.asList("my_on_off_key-off.png", "my_on_off_key-on.png"));
    assertEquals(1, pairs.size());
    assertEquals("my_on_off_key-off.png", pairs.get("my_on_off_key").getOff());
  }

  @Test
  public void loneStateGivesNoPair() {
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a-off.png", "b-on.png")).isEmpty());
  }

  @Test
  public void mixedExtensionsPair() {
    Map<String, PreviewPair> pairs = SpecificityPreviewImages.pair(Arrays.asList("a-off.webp", "a-on.jpg"));
    assertEquals("a-off.webp", pairs.get("a").getOff());
    assertEquals("a-on.jpg", pairs.get("a").getOn());
    assertTrue(SpecificityPreviewImages.find(pairs, "a").isPresent());
    assertFalse(SpecificityPreviewImages.find(pairs, "zz").isPresent());
  }

  @Test
  public void rejectedNamesGiveNoPair() {
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a-off.PNG", "a-on.PNG")).isEmpty());
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a-off.gif", "a-on.gif")).isEmpty());
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a-of.png", "a-on.png")).isEmpty());
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a.png", "a-on.png")).isEmpty());
  }

  @Test
  public void twoFilesForOneKeyAndStateAreAmbiguous() {
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a-off.png", "a-off.jpg", "a-on.png")).isEmpty());
    assertTrue(SpecificityPreviewImages.pair(Arrays.asList("a-off.png", "a-on.png", "a-on.webp")).isEmpty());
  }
}
