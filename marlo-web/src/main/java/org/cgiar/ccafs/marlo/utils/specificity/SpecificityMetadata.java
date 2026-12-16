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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Immutable view of {@code specificities/specificity-metadata.json}: the allowed effect codes and one entry
 * per stored specificity key (CHG-SPECPREV-001, design.md section 3; the area grouping was removed by
 * CHG-SPECSECT-001, DD-8).
 * <p>
 * Lookup is by the <b>stored</b> key, exactly as given: the display relabel ({@code crp_} to {@code system_}) is
 * never applied here (FN-008). Unknown effects are dropped at runtime (FN-003); the declared values stay readable
 * so the consistency test can report them.
 */
public final class SpecificityMetadata {

  private static final String IMAGE_EXTENSION = ".png";

  private static final SpecificityMetadata EMPTY =
    new SpecificityMetadata(Collections.<String>emptySet(), Collections.<String, Declaration>emptyMap());

  /**
   * Metadata with no effects or entries: what a missing or unreadable source degrades to (FN-007).
   */
  public static SpecificityMetadata empty() {
    return EMPTY;
  }

  /**
   * File name of one preview image of a stored key, e.g. {@code innovation_section_active-off.png}.
   *
   * @param storedKey the key as stored in {@code parameters.key}
   * @param state {@code off} or {@code on}
   */
  public static String imageFileName(String storedKey, String state) {
    return storedKey + "-" + state + IMAGE_EXTENSION;
  }

  private final Set<String> effects;

  private final Map<String, Entry> entries;

  /**
   * @param effects allowed effect codes
   * @param declarations the effects each stored key declares, as written in the source
   */
  public SpecificityMetadata(Collection<String> effects, Map<String, Declaration> declarations) {
    this.effects = Collections.unmodifiableSet(new LinkedHashSet<>(effects));
    Map<String, Entry> built = new LinkedHashMap<>();
    for (Map.Entry<String, Declaration> declaration : declarations.entrySet()) {
      built.put(declaration.getKey(), new Entry(declaration.getKey(), declaration.getValue()));
    }
    this.entries = Collections.unmodifiableMap(built);
  }

  /**
   * Allowed effect codes.
   */
  public Set<String> getEffects() {
    return effects;
  }

  /**
   * Stored keys that have an entry, in source order.
   */
  public Set<String> getKeys() {
    return entries.keySet();
  }

  /**
   * Entry of a stored key, matched exactly; empty when the key has no entry.
   */
  public Optional<Entry> find(String storedKey) {
    if (storedKey == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(entries.get(storedKey));
  }

  /**
   * Stored keys that declare at least one effect outside the allowed set (those effects are dropped).
   */
  public Set<String> getKeysWithUnknownEffects() {
    Set<String> keys = new LinkedHashSet<>();
    for (Entry entry : entries.values()) {
      if (!effects.containsAll(entry.getDeclaredEffects())) {
        keys.add(entry.getKey());
      }
    }
    return keys;
  }

  /**
   * Stored keys that have no entry in the metadata.
   *
   * @param storedKeys stored parameter keys to check; null elements are skipped
   * @return the distinct keys without an entry, sorted; empty when every key has one or the input is null
   */
  public Set<String> keysWithoutEntry(Collection<String> storedKeys) {
    Set<String> keys = new TreeSet<>();
    if (storedKeys == null) {
      return keys;
    }
    for (String key : storedKeys) {
      if (key != null && !entries.containsKey(key)) {
        keys.add(key);
      }
    }
    return keys;
  }

  /**
   * The preview-pair rule (FN-006): a stored key with an entry gets a Preview control only when both of its
   * images exist.
   *
   * @param imageExists tells whether an image file name (see {@link #imageFileName}) exists
   * @return the keys with an entry whose OFF and ON images both exist
   */
  public Set<String> previewKeys(Predicate<String> imageExists) {
    Set<String> keys = new LinkedHashSet<>();
    for (String key : entries.keySet()) {
      if (imageExists.test(imageFileName(key, "off")) && imageExists.test(imageFileName(key, "on"))) {
        keys.add(key);
      }
    }
    return keys;
  }

  /**
   * What a stored key declares in the source, before it is checked against the effect list.
   */
  public static final class Declaration {

    private final List<String> effects;

    /**
     * @param effects declared effect codes
     */
    public Declaration(List<String> effects) {
      this.effects = Collections.unmodifiableList(new ArrayList<>(effects));
    }
  }

  /**
   * One stored key with its effects.
   */
  public final class Entry {

    private final String key;

    private final Declaration declaration;

    private Entry(String key, Declaration declaration) {
      this.key = key;
      this.declaration = declaration;
    }

    /**
     * Declared effects exactly as written.
     */
    public List<String> getDeclaredEffects() {
      return declaration.effects;
    }

    /**
     * Declared effects that are in the allowed set, in declared order.
     */
    public List<String> getEffects() {
      List<String> known = new ArrayList<>();
      for (String effect : declaration.effects) {
        if (effects.contains(effect)) {
          known.add(effect);
        }
      }
      return Collections.unmodifiableList(known);
    }

    public String getKey() {
      return key;
    }
  }
}
