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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Naming contract of the specificity preview images (CHG-SPECSIMP-001, FN-004, FN-005): one pure rule shared by the
 * Specificities tab and the image guard test, so the page and the guard cannot disagree. No state, no I/O, and no
 * check that the key exists (design DD-11).
 * <p>
 * A file is named {@code <key>-<off|on>.<png|jpg|webp>}: the key is lowercase letters, digits and {@code _}, the
 * extension is lowercase, and the rule is anchored, so {@code -off} cannot match inside a key.
 */
public final class SpecificityPreviewImages {

  /**
   * The OFF and ON file names of one key; the two may have different extensions.
   */
  public static final class PreviewPair {

    private final String off;
    private final String on;

    PreviewPair(String off, String on) {
      this.off = off;
      this.on = on;
    }

    public String getOff() {
      return off;
    }

    public String getOn() {
      return on;
    }
  }

  /** Largest allowed image: 400 KB. */
  public static final long MAX_SIZE_BYTES = 409600L;

  private static final Pattern FILE_NAME = Pattern.compile("^([a-z0-9_]+)-(off|on)\\.(png|jpg|webp)$");

  private static final String STATE_OFF = "off";

  private static final String STATE_ON = "on";

  /**
   * Messages of the image guard, one per violation: a name or extension that does not follow the rule, a file with no
   * partner of the other state, two files for one key and state, and a file over {@link #MAX_SIZE_BYTES}. Each names
   * the file and the fix.
   *
   * @param sizesByName bare file name to size in bytes
   * @return the violation messages; empty when every image is valid
   */
  public static List<String> guard(Map<String, Long> sizesByName) {
    List<String> messages = new ArrayList<String>();
    if (sizesByName == null) {
      return messages;
    }
    Map<String, List<String>> offs = new LinkedHashMap<String, List<String>>();
    Map<String, List<String>> ons = new LinkedHashMap<String, List<String>>();
    for (Map.Entry<String, Long> entry : sizesByName.entrySet()) {
      String name = entry.getKey();
      Matcher matcher = name == null ? null : FILE_NAME.matcher(name);
      if (matcher == null || !matcher.matches()) {
        messages.add(name + ": rename it to <key>-off.<ext> or <key>-on.<ext> with <key> in lowercase letters, "
          + "digits and _, and <ext> one of png, jpg, webp in lowercase.");
        continue;
      }
      group(STATE_OFF.equals(matcher.group(2)) ? offs : ons, matcher.group(1)).add(name);
      Long size = entry.getValue();
      if (size != null && size.longValue() > MAX_SIZE_BYTES) {
        messages.add(name + ": " + size + " bytes is over the " + MAX_SIZE_BYTES + " byte limit, compress it.");
      }
    }
    for (Map.Entry<String, List<String>> entry : offs.entrySet()) {
      if (entry.getValue().size() > 1) {
        messages.add(entry.getValue() + ": two OFF images for the key " + entry.getKey() + ", delete all but one.");
      }
      if (!ons.containsKey(entry.getKey())) {
        messages.add(entry.getValue().get(0) + ": no ON image, add " + entry.getKey() + "-on.<ext>.");
      }
    }
    for (Map.Entry<String, List<String>> entry : ons.entrySet()) {
      if (entry.getValue().size() > 1) {
        messages.add(entry.getValue() + ": two ON images for the key " + entry.getKey() + ", delete all but one.");
      }
      if (!offs.containsKey(entry.getKey())) {
        messages.add(entry.getValue().get(0) + ": no OFF image, add " + entry.getKey() + "-off.<ext>.");
      }
    }
    return messages;
  }

  /**
   * Pairs bare file names by key. A key appears only when it has exactly one OFF and exactly one ON file: a lone
   * state gives no pair, and two files for one key and state are ambiguous and give no pair. Names that do not follow
   * the rule are ignored.
   *
   * @param fileNames bare file names, without folder
   * @return key to its pair, never null
   */
  public static Map<String, PreviewPair> pair(Collection<String> fileNames) {
    Map<String, List<String>> offs = new LinkedHashMap<String, List<String>>();
    Map<String, List<String>> ons = new LinkedHashMap<String, List<String>>();
    if (fileNames != null) {
      for (String name : fileNames) {
        Matcher matcher = name == null ? null : FILE_NAME.matcher(name);
        if (matcher != null && matcher.matches()) {
          group(STATE_OFF.equals(matcher.group(2)) ? offs : ons, matcher.group(1)).add(name);
        }
      }
    }
    Map<String, PreviewPair> pairs = new LinkedHashMap<String, PreviewPair>();
    for (Map.Entry<String, List<String>> entry : offs.entrySet()) {
      List<String> on = ons.get(entry.getKey());
      if (on != null && entry.getValue().size() == 1 && on.size() == 1) {
        pairs.put(entry.getKey(), new PreviewPair(entry.getValue().get(0), on.get(0)));
      }
    }
    return Collections.unmodifiableMap(pairs);
  }

  /**
   * The pair of one key out of a {@link #pair} result.
   */
  public static Optional<PreviewPair> find(Map<String, PreviewPair> pairs, String key) {
    return pairs == null || key == null ? Optional.<PreviewPair>empty() : Optional.ofNullable(pairs.get(key));
  }

  private static List<String> group(Map<String, List<String>> map, String key) {
    List<String> list = map.get(key);
    if (list == null) {
      list = new ArrayList<String>();
      map.put(key, list);
    }
    return list;
  }

  private SpecificityPreviewImages() {
  }
}
