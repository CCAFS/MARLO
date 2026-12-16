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

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * CHG-SPECGATE-001-T01 and T02 (FN-001 to FN-007): turns the SQL text of a migration into the findings the metadata
 * gate acts on ({@link #scan}), and checks a folder of migrations against the metadata keys ({@link #gate}).
 * <p>
 * It fails closed: a statement on {@code parameters} that could create a specificity and cannot be resolved to literal
 * keys and categories is {@link Finding#unreadable}, never skipped (design.md 7.1, 7.2). That covers:
 * <ul>
 * <li>an insert whose columns, key or category are not literal, or in a form it does not recognise
 * ({@code INSERT ... SET}, {@code ON DUPLICATE KEY UPDATE});</li>
 * <li>an {@code UPDATE} that sets {@code category} or {@code key};</li>
 * <li>a hidden write: an {@code INSERT}, {@code REPLACE} or {@code UPDATE} on {@code parameters} inside a string
 * literal (dynamic SQL) or outside the head of its statement (a procedure body, an {@code IF} block).</li>
 * </ul>
 * CHG-SPECSECT-001-T10 (MIG-001 to MIG-005) adds the section rules: a category 2 insert sets {@code section_id} by the
 * code of an existing section ({@link #scan}); an {@code UPDATE} that sets {@code section_id} is a finding of its own;
 * {@link #scanSections} reads the codes {@code INSERT INTO parameter_sections} creates, and {@link #gate} accepts a
 * code only when an earlier migration, or an earlier statement of the same file, created it.
 * <p>
 * Comments are skipped and statements are split on {@code ;} outside string literals, because the lexer reads quoted
 * text as one token.
 */
final class SpecificityMigrationScanner {

  /** What the scanner found in one statement. */
  static final class Finding {

    /** CATEGORY2_INSERT: a category 2 row with a literal key; the other kinds are described on their factories. */
    private enum Kind {
      CATEGORY2_INSERT, UNREADABLE, SECTION_UPDATE, SECTION_CREATED
    }

    /** How a category 2 insert sets {@code section_id}. */
    enum Section {
      MISSING, ID, CODE
    }

    private final Kind kind;
    private final String key;
    private final String reason;
    private final Section section;
    private final String sectionCode;
    private final int position;

    private Finding(Kind kind, String key, String reason, Section section, String sectionCode, int position) {
      this.kind = kind;
      this.key = key;
      this.reason = reason;
      this.section = section;
      this.sectionCode = sectionCode;
      this.position = position;
    }

    /** A category 2 insert that sets no section ({@code section_id} absent or NULL). */
    static Finding category2Insert(String key) {
      return new Finding(Kind.CATEGORY2_INSERT, key, null, Section.MISSING, null, -1);
    }

    /** A category 2 insert whose section is the sub-select on the literal section code {@code sectionCode}. */
    static Finding category2Insert(String key, String sectionCode) {
      return new Finding(Kind.CATEGORY2_INSERT, key, null, Section.CODE, sectionCode, -1);
    }

    /** A category 2 insert whose section is a numeric id. */
    static Finding category2InsertWithSectionId(String key) {
      return new Finding(Kind.CATEGORY2_INSERT, key, null, Section.ID, null, -1);
    }

    /** A statement the scanner cannot resolve; the gate fails on it. */
    static Finding unreadable(String reason) {
      return new Finding(Kind.UNREADABLE, null, reason, null, null, -1);
    }

    /** An {@code UPDATE} on {@code parameters} that sets {@code section_id}; {@code key} is null when none is read. */
    static Finding sectionUpdate(String key) {
      return new Finding(Kind.SECTION_UPDATE, key, null, null, null, -1);
    }

    /** An {@code INSERT INTO parameter_sections} that creates the section code {@code code}. */
    static Finding sectionCreated(String code) {
      return new Finding(Kind.SECTION_CREATED, null, null, null, code, -1);
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof Finding)) {
        return false;
      }
      Finding that = (Finding) other;
      return kind == that.kind && Objects.equals(key, that.key) && Objects.equals(reason, that.reason)
        && section == that.section && Objects.equals(sectionCode, that.sectionCode);
    }

    String getKey() {
      return key;
    }

    String getReason() {
      return reason;
    }

    Section getSection() {
      return section;
    }

    String getSectionCode() {
      return sectionCode;
    }

    /** The index of the statement in its file, 0 for the first; -1 before {@link #scan} has placed it. */
    int getPosition() {
      return position;
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, key, reason, section, sectionCode);
    }

    boolean isCategory2Insert() {
      return kind == Kind.CATEGORY2_INSERT;
    }

    boolean isSectionCreated() {
      return kind == Kind.SECTION_CREATED;
    }

    boolean isSectionUpdate() {
      return kind == Kind.SECTION_UPDATE;
    }

    boolean isUnreadable() {
      return kind == Kind.UNREADABLE;
    }

    private Finding at(int statement) {
      return new Finding(kind, key, reason, section, sectionCode, statement);
    }

    @Override
    public String toString() {
      switch (kind) {
        case UNREADABLE:
          return "Unreadable(" + reason + ")";
        case SECTION_UPDATE:
          return "SectionUpdate(" + key + ")";
        case SECTION_CREATED:
          return "SectionCreated(" + sectionCode + ")";
        default:
          return "Category2Insert(" + key + ", " + section + (sectionCode == null ? "" : " " + sectionCode) + ")";
      }
    }
  }

  /** One lexical token. Type: W word, Q backtick identifier, S string literal, N number, P single symbol. */
  private static final class Token {

    private final char type;
    private final String text;
    private final int depth;

    private Token(char type, String text, int depth) {
      this.type = type;
      this.text = text;
      this.depth = depth;
    }
  }

  private static final class UnreadableException extends Exception {

    private static final long serialVersionUID = 1L;

    private UnreadableException(String reason) {
      super(reason);
    }
  }

  private static final BigInteger TWO = BigInteger.valueOf(2);

  /** The token shape (strings as {@code '}, words lower-cased) of the section sub-select, without its parentheses. */
  private static final Pattern SECTION_SUBSELECT = Pattern.compile(
    "select (?:\\w+ \\. )?id from parameter_sections (?:(?:as )?(?!where )\\w+ )?where (?:\\w+ \\. )?code = ' ");

  private static boolean isName(Token token, String name) {
    return (token.type == 'W' || token.type == 'Q') && token.text.equalsIgnoreCase(name);
  }

  private static boolean isWord(Token token, String... words) {
    return token.type == 'W' && Arrays.asList(words).contains(token.text.toUpperCase(Locale.ROOT));
  }

  private static boolean isSymbol(Token token, char symbol) {
    return token.type == 'P' && token.text.charAt(0) == symbol;
  }

  /** End (exclusive) of the quoted text opening at {@code start}; honours {@code ''} and, outside backticks, '\'. */
  private static int endOfQuoted(String sql, int start) {
    char quote = sql.charAt(start);
    int i = start + 1;
    while (i < sql.length()) {
      char c = sql.charAt(i);
      if (c == '\\' && quote != '`') {
        i += 2;
      } else if (c == quote && i + 1 < sql.length() && sql.charAt(i + 1) == quote) {
        i += 2;
      } else if (c == quote) {
        return i + 1;
      } else {
        i++;
      }
    }
    return sql.length();
  }

  private static String unquote(String raw, char quote) {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      if (c == '\\' && quote != '`' && i + 1 < raw.length()) {
        text.append(raw.charAt(++i));
      } else if (c == quote && i + 1 < raw.length() && raw.charAt(i + 1) == quote) {
        text.append(c);
        i++;
      } else {
        text.append(c);
      }
    }
    return text.toString();
  }

  /** Splits the SQL into statements of tokens; comments are dropped and {@code ;} inside strings never splits. */
  private static List<List<Token>> lex(String sql) {
    List<List<Token>> statements = new ArrayList<>();
    List<Token> current = new ArrayList<>();
    int depth = 0;
    int n = sql.length();
    int i = 0;
    while (i < n) {
      char c = sql.charAt(i);
      int end = i + 1;
      if (Character.isWhitespace(c)) {
        i = end;
      } else if (c == '#' || sql.startsWith("--", i) && (i + 2 >= n || Character.isWhitespace(sql.charAt(i + 2)))) {
        int newline = sql.indexOf('\n', i);
        i = newline < 0 ? n : newline + 1;
      } else if (sql.startsWith("/*", i)) {
        int close = sql.indexOf("*/", i + 2);
        i = close < 0 ? n : close + 2;
      } else if (c == '\'' || c == '"' || c == '`') {
        end = endOfQuoted(sql, i);
        String raw = sql.substring(i + 1, Math.max(i + 1, end - 1));
        current.add(new Token(c == '`' ? 'Q' : 'S', unquote(raw, c), depth));
        i = end;
      } else if (Character.isLetterOrDigit(c) || c == '_' || c == '$') {
        String extra = Character.isDigit(c) ? "_$." : "_$";
        while (end < n && (Character.isLetterOrDigit(sql.charAt(end)) || extra.indexOf(sql.charAt(end)) >= 0)) {
          end++;
        }
        current.add(new Token(Character.isDigit(c) ? 'N' : 'W', sql.substring(i, end), depth));
        i = end;
      } else if (c == ';') {
        statements.add(current);
        current = new ArrayList<>();
        depth = 0;
        i = end;
      } else {
        depth = c == ')' ? Math.max(0, depth - 1) : depth;
        current.add(new Token('P', String.valueOf(c), depth));
        depth = c == '(' ? depth + 1 : depth;
        i = end;
      }
    }
    statements.add(current);
    return statements;
  }

  /** Index of the {@code )} that closes the {@code (} at {@code open}. */
  private static int closing(List<Token> statement, int open) throws UnreadableException {
    for (int i = open + 1; i < statement.size(); i++) {
      if (isSymbol(statement.get(i), ')') && statement.get(i).depth == statement.get(open).depth) {
        return i;
      }
    }
    throw new UnreadableException("unbalanced parentheses");
  }

  /** The tokens in [from, to) split at the commas of the given depth. */
  private static List<List<Token>> splitItems(List<Token> statement, int from, int to, int depth) {
    List<List<Token>> items = new ArrayList<>();
    List<Token> item = new ArrayList<>();
    for (int i = from; i < to; i++) {
      Token token = statement.get(i);
      if (isSymbol(token, ',') && token.depth == depth) {
        items.add(item);
        item = new ArrayList<>();
      } else {
        item.add(token);
      }
    }
    items.add(item);
    return items;
  }

  /** The rows of {@code VALUES (…), (…)}, one list of value tokens per column. */
  private static List<List<List<Token>>> valueRows(List<Token> statement, int start) throws UnreadableException {
    List<List<List<Token>>> rows = new ArrayList<>();
    int i = start;
    while (true) {
      if (i >= statement.size() || !isSymbol(statement.get(i), '(')) {
        throw new UnreadableException("VALUES is not followed by a parenthesised row");
      }
      int close = closing(statement, i);
      rows.add(splitItems(statement, i + 1, close, statement.get(i).depth + 1));
      i = close + 1;
      if (i < statement.size() && isSymbol(statement.get(i), ',')) {
        i++;
      } else {
        break;
      }
    }
    if (i < statement.size()) {
      throw new UnreadableException("unexpected text after VALUES");
    }
    return rows;
  }

  /** The rows of {@code SELECT list [FROM …] [UNION [ALL] SELECT list [FROM …]]…}, one per top-level SELECT. */
  private static List<List<List<Token>>> selectRows(List<Token> statement, int start) throws UnreadableException {
    List<List<List<Token>>> rows = new ArrayList<>();
    int i = start;
    while (true) {
      int base = statement.get(i).depth;
      int end = i + 1;
      while (end < statement.size()
        && !(statement.get(end).depth == base && isWord(statement.get(end), "FROM", "WHERE", "UNION"))) {
        end++;
      }
      rows.add(splitItems(statement, i + 1, end, base));
      i = end;
      // What follows the select list up to the next UNION is the FROM/WHERE body. It only reads. The one top-level
      // clause that could write there, ON DUPLICATE KEY UPDATE, is rejected for the whole statement in scanInsert.
      while (i < statement.size() && !(statement.get(i).depth == base && isWord(statement.get(i), "UNION"))) {
        i++;
      }
      if (i >= statement.size()) {
        return rows;
      }
      i++;
      if (i < statement.size() && isWord(statement.get(i), "ALL", "DISTINCT")) {
        i++;
      }
      if (i >= statement.size() || !isWord(statement.get(i), "SELECT")) {
        throw new UnreadableException("UNION operand is not a plain SELECT");
      }
    }
  }

  private static BigInteger literalInteger(List<Token> item) {
    boolean literal = item.size() == 1 && (item.get(0).type == 'N' || item.get(0).type == 'S')
      && item.get(0).text.matches("\\d+");
    return literal ? new BigInteger(item.get(0).text) : null;
  }

  private static String literalString(List<Token> item) {
    return item.size() == 1 && item.get(0).type == 'S' ? item.get(0).text : null;
  }

  /**
   * True when the statement carries the words {@code ON DUPLICATE KEY}. Quoted text and comments never reach the
   * token list as words, so only the clause itself matches. The clause can rewrite {@code category} on a row that
   * already exists, which a row-by-row read of the inserted values cannot see.
   */
  private static boolean hasOnDuplicateKey(List<Token> statement) {
    for (int i = 0; i + 2 < statement.size(); i++) {
      if (isWord(statement.get(i), "ON") && isWord(statement.get(i + 1), "DUPLICATE")
        && isWord(statement.get(i + 2), "KEY")) {
        return true;
      }
    }
    return false;
  }

  /** The index just past {@code INSERT|REPLACE [INTO] [schema.]table} if it names {@code table}, else -1. */
  private static int afterInsertHead(List<Token> statement, String table) {
    int i = 1;
    while (i < statement.size()
      && isWord(statement.get(i), "LOW_PRIORITY", "DELAYED", "HIGH_PRIORITY", "IGNORE", "INTO")) {
      i++;
    }
    while (i + 2 < statement.size() && isSymbol(statement.get(i + 1), '.')) {
      i += 2;
    }
    return i < statement.size() && isName(statement.get(i), table) ? i + 1 : -1;
  }

  /**
   * The section of a category 2 row (MIG-001): absent or NULL is missing, a number is an id, and the one accepted
   * form is {@code (SELECT id FROM parameter_sections [alias] WHERE [alias.]code = '<literal>')}. Anything else is
   * unreadable.
   */
  private static Finding categoryTwoRow(String key, List<List<Token>> row, int sectionColumn)
    throws UnreadableException {
    List<Token> item = sectionColumn < 0 ? new ArrayList<Token>() : row.get(sectionColumn);
    if (item.isEmpty() || item.size() == 1 && isWord(item.get(0), "NULL")) {
      return Finding.category2Insert(key);
    }
    if (literalInteger(item) != null) {
      return Finding.category2InsertWithSectionId(key);
    }
    if (isSymbol(item.get(0), '(') && closing(item, 0) == item.size() - 1) {
      StringBuilder shape = new StringBuilder();
      for (Token token : item.subList(1, item.size() - 1)) {
        shape.append(token.type == 'S' ? "'" : token.text.toLowerCase(Locale.ROOT)).append(' ');
      }
      if (SECTION_SUBSELECT.matcher(shape).matches()) {
        return Finding.category2Insert(key, item.get(item.size() - 2).text);
      }
    }
    throw new UnreadableException("the section of '" + key
      + "' is not a (SELECT id FROM parameter_sections WHERE code = '<literal>') sub-select");
  }

  private static void scanInsert(List<Token> statement, List<Finding> out) {
    int i = afterInsertHead(statement, "parameters");
    if (i < 0) {
      return;
    }
    try {
      if (hasOnDuplicateKey(statement)) {
        throw new UnreadableException("INSERT ... ON DUPLICATE KEY UPDATE is not supported");
      }
      if (i >= statement.size() || !isSymbol(statement.get(i), '(')) {
        throw new UnreadableException(i < statement.size() && isWord(statement.get(i), "SET")
          ? "INSERT ... SET form is not supported" : "no explicit column list");
      }
      int close = closing(statement, i);
      List<String> columns = new ArrayList<>();
      for (Token column : statement.subList(i + 1, close)) {
        if (column.type == 'W' || column.type == 'Q') {
          columns.add(column.text.toLowerCase(Locale.ROOT));
        } else if (!isSymbol(column, ',')) {
          throw new UnreadableException("unreadable column list");
        }
      }
      int keyColumn = columns.indexOf("key");
      int categoryColumn = columns.indexOf("category");
      int sectionColumn = columns.indexOf("section_id");
      if (keyColumn < 0 || categoryColumn < 0) {
        throw new UnreadableException("the column list lacks key or category");
      }
      i = close + 1;
      if (i >= statement.size() || !isWord(statement.get(i), "VALUES", "VALUE", "SELECT")) {
        throw new UnreadableException("unrecognised insert form");
      }
      for (List<List<Token>> row : isWord(statement.get(i), "SELECT") ? selectRows(statement, i)
        : valueRows(statement, i + 1)) {
        if (row.size() != columns.size()) {
          throw new UnreadableException("a row has " + row.size() + " values for " + columns.size() + " columns");
        }
        String key = literalString(row.get(keyColumn));
        if (key == null) {
          throw new UnreadableException("the key is not a single string literal");
        }
        BigInteger category = literalInteger(row.get(categoryColumn));
        if (category == null) {
          throw new UnreadableException("the category of '" + key + "' is not an integer literal");
        }
        if (TWO.equals(category)) {
          out.add(categoryTwoRow(key, row, sectionColumn));
        }
      }
    } catch (UnreadableException e) {
      out.add(Finding.unreadable(e.getMessage()));
    }
  }

  /** The literal keys the WHERE at {@code where} names: {@code [alias.]key = '<k>'}, {@code key IN ('<k>', ...)}. */
  private static Set<String> whereKeys(List<Token> statement, int where) {
    Set<String> keys = new LinkedHashSet<>();
    for (int i = where + 1; i + 2 < statement.size(); i++) {
      if (!isName(statement.get(i), "key")) {
        continue;
      }
      if (isSymbol(statement.get(i + 1), '=') && statement.get(i + 2).type == 'S') {
        keys.add(statement.get(i + 2).text);
      } else if (isWord(statement.get(i + 1), "IN") && isSymbol(statement.get(i + 2), '(')) {
        for (int j = i + 3; j < statement.size(); j++) {
          Token item = statement.get(j);
          if (item.type == 'S') {
            keys.add(item.text);
          } else if (!isSymbol(item, ',')) {
            break;
          }
        }
      }
    }
    return keys;
  }

  private static void scanUpdate(List<Token> statement, List<Finding> out) {
    boolean onParameters = false;
    int set = 1;
    while (set < statement.size() && !(statement.get(set).depth == 0 && isWord(statement.get(set), "SET"))) {
      onParameters |= isName(statement.get(set), "parameters");
      set++;
    }
    if (!onParameters || set >= statement.size()) {
      return;
    }
    int end = set + 1;
    while (end < statement.size() && !(statement.get(end).depth == 0 && isWord(statement.get(end), "WHERE"))) {
      end++;
    }
    for (List<Token> assignment : splitItems(statement, set + 1, end, 0)) {
      for (int i = 1; i < assignment.size(); i++) {
        // The assignment is "=" or ":=" (the lexer emits ':' then '='); the column name sits before either.
        int column = isSymbol(assignment.get(i), '=') && isSymbol(assignment.get(i - 1), ':') ? i - 2 : i - 1;
        if (isSymbol(assignment.get(i), '=') && column >= 0 && isName(assignment.get(column), "section_id")) {
          Set<String> keys = whereKeys(statement, end);
          for (String key : keys.isEmpty() ? Collections.<String>singleton(null) : keys) {
            out.add(Finding.sectionUpdate(key));
          }
          return;
        }
        if (isSymbol(assignment.get(i), '=') && column >= 0 && (isName(assignment.get(column), "category")
          || isName(assignment.get(column), "key"))) {
          out.add(Finding.unreadable("an UPDATE sets category or key"));
          return;
        }
      }
    }
  }

  /** Scans the SQL text of one migration. */
  static List<Finding> scan(String sql) {
    List<Finding> findings = new ArrayList<>();
    List<List<Token>> statements = lex(sql);
    for (int position = 0; position < statements.size(); position++) {
      List<Token> statement = statements.get(position);
      int before = findings.size();
      if (!statement.isEmpty() && isWord(statement.get(0), "INSERT", "REPLACE")) {
        scanInsert(statement, findings);
      } else if (!statement.isEmpty() && isWord(statement.get(0), "UPDATE")) {
        scanUpdate(statement, findings);
      }
      scanHiddenWrites(statement, findings);
      place(findings, before, position);
    }
    return findings;
  }

  /** Stamps the statement position on the findings added since {@code from}. */
  private static void place(List<Finding> findings, int from, int position) {
    for (int i = from; i < findings.size(); i++) {
      findings.set(i, findings.get(i).at(position));
    }
  }

  /**
   * The section codes the SQL text creates (MIG-003): one {@link Finding#sectionCreated} per row of an
   * {@code INSERT INTO parameter_sections}, in statement order, and an unreadable finding for an insert whose codes
   * cannot be read. The code is a literal in {@code VALUES}, a literal in the {@code SELECT} list, or a column of the
   * derived table the {@code SELECT} reads from, as in {@code SELECT v.code, ... FROM (SELECT 'x' AS code) v}.
   */
  static List<Finding> scanSections(String sql) {
    List<Finding> findings = new ArrayList<>();
    List<List<Token>> statements = lex(sql);
    for (int position = 0; position < statements.size(); position++) {
      List<Token> statement = statements.get(position);
      int before = findings.size();
      if (!statement.isEmpty() && isWord(statement.get(0), "INSERT", "REPLACE")) {
        scanSectionInsert(statement, findings);
      }
      place(findings, before, position);
    }
    return findings;
  }

  private static void scanSectionInsert(List<Token> statement, List<Finding> out) {
    int i = afterInsertHead(statement, "parameter_sections");
    if (i < 0) {
      return;
    }
    try {
      if (hasOnDuplicateKey(statement) || i >= statement.size() || !isSymbol(statement.get(i), '(')) {
        throw new UnreadableException("a parameter_sections insert without an explicit column list, or with"
          + " ON DUPLICATE KEY UPDATE");
      }
      int close = closing(statement, i);
      List<String> columns = new ArrayList<>();
      for (Token column : statement.subList(i + 1, close)) {
        columns.add(column.type == 'W' || column.type == 'Q' ? column.text.toLowerCase(Locale.ROOT) : "");
      }
      columns.removeIf(String::isEmpty);
      int codeColumn = columns.indexOf("code");
      i = close + 1;
      if (codeColumn < 0 || i >= statement.size() || !isWord(statement.get(i), "VALUES", "VALUE", "SELECT")) {
        throw new UnreadableException("a parameter_sections insert whose column list lacks code or whose form is"
          + " not VALUES or SELECT");
      }
      boolean select = isWord(statement.get(i), "SELECT");
      List<List<List<Token>>> rows = select ? selectRows(statement, i) : valueRows(statement, i + 1);
      for (List<List<Token>> row : rows) {
        if (row.size() != columns.size()) {
          throw new UnreadableException("a parameter_sections row has " + row.size() + " values for "
            + columns.size() + " columns");
        }
        String literal = literalString(row.get(codeColumn));
        if (literal != null) {
          out.add(Finding.sectionCreated(literal));
        } else if (select && rows.size() == 1) {
          for (String code : derivedCodes(statement, i, row.get(codeColumn))) {
            out.add(Finding.sectionCreated(code));
          }
        } else {
          throw new UnreadableException("a section code is not a string literal");
        }
      }
    } catch (UnreadableException e) {
      out.add(Finding.unreadable(e.getMessage()));
    }
  }

  /** The literal codes of {@code v.code} (or {@code code}) when the SELECT at {@code select} reads FROM (SELECT) v. */
  private static List<String> derivedCodes(List<Token> statement, int select, List<Token> item)
    throws UnreadableException {
    boolean named = item.size() == 1 && item.get(0).type == 'W'
      || item.size() == 3 && item.get(0).type == 'W' && isSymbol(item.get(1), '.') && item.get(2).type == 'W';
    int from = select;
    while (from < statement.size()
      && !(statement.get(from).depth == statement.get(select).depth && isWord(statement.get(from), "FROM"))) {
      from++;
    }
    if (!named || from + 2 >= statement.size() || !isSymbol(statement.get(from + 1), '(')
      || !isWord(statement.get(from + 2), "SELECT")) {
      throw new UnreadableException("a section code is neither a string literal nor a column of a derived table");
    }
    int close = closing(statement, from + 1);
    int alias = close + 1 < statement.size() && isWord(statement.get(close + 1), "AS") ? close + 2 : close + 1;
    String qualifier = item.size() == 3 ? item.get(0).text : null;
    if (alias >= statement.size() || qualifier != null && !isName(statement.get(alias), qualifier)) {
      throw new UnreadableException("a section code names a derived table that the SELECT does not read from");
    }
    List<List<List<Token>>> rows = selectRows(statement.subList(from + 2, close), 0);
    String column = item.get(item.size() - 1).text;
    int index = -1;
    for (int i = 0; i < rows.get(0).size(); i++) {
      List<Token> candidate = rows.get(0).get(i);
      if (candidate.size() >= 2 && isName(candidate.get(candidate.size() - 1), column)) {
        index = i;
      }
    }
    List<String> codes = new ArrayList<>();
    for (List<List<Token>> row : rows) {
      List<Token> value = index < 0 || index >= row.size() ? new ArrayList<Token>() : row.get(index);
      if (value.isEmpty() || value.get(0).type != 'S' || value.size() > 1 && (value.size() > 3
        || value.size() == 3 && !isWord(value.get(1), "AS"))) {
        throw new UnreadableException("the derived table gives a section code that is not a string literal");
      }
      codes.add(value.get(0).text);
    }
    return codes;
  }

  /**
   * The index just past a write head ({@code INSERT [IGNORE] [INTO]}, {@code REPLACE [INTO]} or {@code UPDATE}, with
   * its modifiers) and an optional schema prefix when the {@code parameters} table follows at {@code at}, else -1.
   */
  private static int writeOnParameters(List<Token> statement, int at) {
    if (!isWord(statement.get(at), "INSERT", "REPLACE", "UPDATE")) {
      return -1;
    }
    int i = at + 1;
    while (i < statement.size()
      && isWord(statement.get(i), "LOW_PRIORITY", "DELAYED", "HIGH_PRIORITY", "IGNORE", "INTO")) {
      i++;
    }
    while (i + 2 < statement.size() && isSymbol(statement.get(i + 1), '.')) {
      i += 2;
    }
    return i < statement.size() && isName(statement.get(i), "parameters") ? i : -1;
  }

  private static boolean holdsWriteOnParameters(List<Token> statement, int from) {
    for (int i = from; i < statement.size(); i++) {
      if (writeOnParameters(statement, i) >= 0) {
        return true;
      }
    }
    return false;
  }

  /**
   * Hidden writes (design 7.1): dynamic SQL in a string literal, and a write on {@code parameters} that does not head
   * its statement (a procedure body after {@code DELIMITER}, an {@code IF ... THEN} block).
   */
  private static void scanHiddenWrites(List<Token> statement, List<Finding> out) {
    if (!statement.isEmpty() && writeOnParameters(statement, 0) < 0 && holdsWriteOnParameters(statement, 1)) {
      out.add(Finding.unreadable("a write on parameters sits outside its head (procedure body or IF block)"));
    }
    for (Token token : statement) {
      if (token.type == 'S') {
        for (List<Token> inner : lex(token.text)) {
          if (holdsWriteOnParameters(inner, 0)) {
            out.add(Finding.unreadable("a string literal holds a write on parameters (dynamic SQL)"));
            return;
          }
        }
      }
    }
  }

  private static final Pattern VERSION = Pattern.compile("^V(\\d+(?:_\\d+)*)__.+\\.sql$");

  /** Flyway's order: the version split at {@code _}, each segment compared as a number, a missing one as 0. */
  private static int compareVersions(String left, String right) {
    String[] a = VERSION.matcher(left).replaceFirst("$1").split("_");
    String[] b = VERSION.matcher(right).replaceFirst("$1").split("_");
    for (int i = 0; i < Math.max(a.length, b.length); i++) {
      int order = (i < a.length ? new BigInteger(a[i]) : BigInteger.ZERO)
        .compareTo(i < b.length ? new BigInteger(b[i]) : BigInteger.ZERO);
      if (order != 0) {
        return order;
      }
    }
    return 0;
  }

  private static List<String> sqlNames(Path folder) throws IOException {
    List<String> names = new ArrayList<>();
    try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.sql")) {
      for (Path file : files) {
        names.add(file.getFileName().toString());
      }
    }
    return names;
  }

  /** The {@code .sql} files in the folder that carry a Flyway version, in Flyway order. */
  private static List<String> sqlFiles(Path folder) throws IOException {
    List<String> names = sqlNames(folder);
    names.removeIf(name -> !VERSION.matcher(name).matches());
    names.sort(SpecificityMigrationScanner::compareVersions);
    return names;
  }

  /** The migrations the gate reads: strictly after the baseline version, in Flyway order. */
  static List<String> gatedFiles(Path folder, String baseline) throws IOException {
    List<String> gated = new ArrayList<>();
    for (String name : sqlFiles(folder)) {
      if (compareVersions(name, baseline) > 0) {
        gated.add(name);
      }
    }
    return gated;
  }

  /** Where a section code is created: the file and the position of the statement in it. */
  private static final class Creation {

    private final String file;
    private final int position;

    private Creation(String file, int position) {
      this.file = file;
      this.position = position;
    }
  }

  private static String read(Path folder, String name) throws IOException {
    return new String(Files.readAllBytes(folder.resolve(name)), StandardCharsets.UTF_8);
  }

  /** Every section code created by every migration (lower-cased), plus the failures of unreadable creations. */
  private static Map<String, List<Creation>> sectionCreations(Path folder, List<String> files,
    Set<String> exempt, List<String> failures) throws IOException {
    Map<String, List<Creation>> created = new LinkedHashMap<>();
    for (String name : files) {
      for (Finding finding : scanSections(read(folder, name))) {
        if (finding.isUnreadable() && !exempt.contains(name)) {
          failures.add(name + ": cannot read an INSERT into parameter_sections (" + finding.getReason()
            + ") — rewrite it as INSERT ... (code, ...) VALUES/SELECT with a literal code, or add an exemption"
            + " with a reason.");
        } else if (finding.isSectionCreated()) {
          created.computeIfAbsent(finding.getSectionCode().toLowerCase(Locale.ROOT), k -> new ArrayList<>())
            .add(new Creation(name, finding.getPosition()));
        }
      }
    }
    return created;
  }

  /** The MIG-003 failure for a code used by {@code file} at {@code position}, or null when an earlier one made it. */
  private static String sectionCodeFailure(String file, int position, String key, String code,
    Map<String, List<Creation>> created) {
    List<Creation> creations = created.get(code.toLowerCase(Locale.ROOT));
    if (creations == null) {
      return file + ": specificity '" + key + "' uses section code '" + code + "', which no migration creates"
        + " — create it with INSERT INTO parameter_sections in an earlier migration or earlier in this file,"
        + " or fix the spelling of the code.";
    }
    for (Creation creation : creations) {
      int order = compareVersions(creation.file, file);
      if (order < 0 || order == 0 && creation.file.equals(file) && creation.position < position) {
        return null;
      }
    }
    return file + ": specificity '" + key + "' uses section code '" + code + "', which is created only later (in "
      + creations.get(0).file + ") — create the section in an earlier migration, or before this statement.";
  }

  /** The MIG-004 failure for a key's declared effects, or null when it declares at least one and all are allowed. */
  private static String effectsFailure(String file, String key, Map<String, List<String>> declared,
    Set<String> allowed) {
    if (!declared.containsKey(key)) {
      return file + ": specificity '" + key + "' has no entry in specificity-metadata.json"
        + " — add it with an effects array.";
    }
    if (declared.get(key).isEmpty()) {
      return file + ": specificity '" + key + "' declares no effects in specificity-metadata.json"
        + " — add at least one of " + allowed + ".";
    }
    for (String effect : declared.get(key)) {
      if (!allowed.contains(effect)) {
        return file + ": specificity '" + key + "' declares the effect '" + effect + "', which is not allowed"
          + " — use one of " + allowed + ".";
      }
    }
    return null;
  }

  /**
   * The gate check (design 7.3, 7.4): the failure messages, empty when every category 2 key of every gated migration
   * has an entry in {@code declared} whose effects are all in {@code allowed}, sets its section by an existing
   * section code, and no gated statement is unreadable or moves a section.
   *
   * @param declared the effects each metadata key declares, as written
   * @param allowed the effect codes the metadata allows
   */
  static List<String> gate(Path folder, String baseline, Map<String, String> exemptions,
    Map<String, List<String>> declared, Set<String> allowed) throws IOException {
    List<String> failures = new ArrayList<>();
    List<String> all = sqlFiles(folder);
    for (String name : sqlNames(folder)) {
      if (!all.contains(name)) {
        failures.add(name + ": not a Flyway version file name (V<n>_<n>...__<description>.sql),"
          + " so the gate cannot place it against the baseline.");
      }
    }
    if (!all.contains(baseline)) {
      failures.add(baseline + ": the baseline is not a file in " + folder + " — name an existing migration.");
      return failures;
    }
    List<String> gated = gatedFiles(folder, baseline);
    for (Map.Entry<String, String> exemption : exemptions.entrySet()) {
      String name = exemption.getKey();
      if (exemption.getValue() == null || exemption.getValue().trim().isEmpty()) {
        failures.add(name + ": the exemption has no reason — state why this migration may skip the gate.");
      } else if (!all.contains(name)) {
        failures.add(name + ": the exemption names no such migration in the folder.");
      } else if (!gated.contains(name)) {
        failures.add(name + ": the exemption names a file that is not gated (at or before the baseline).");
      }
    }
    Map<String, List<Creation>> created = sectionCreations(folder, all, exemptions.keySet(), failures);
    for (String name : gated) {
      if (exemptions.containsKey(name)) {
        continue;
      }
      Set<String> reported = new LinkedHashSet<>();
      for (Finding finding : scan(read(folder, name))) {
        String failure = null;
        if (finding.isUnreadable()) {
          failure = name + ": cannot read a statement on parameters (" + finding.getReason()
            + ") — rewrite it as INSERT ... (cols) VALUES/SELECT with literal key and category and a section_id"
            + " code sub-select, or add an exemption with a reason.";
        } else if (finding.isSectionUpdate()) {
          failure = name + ": an UPDATE on parameters sets section_id for "
            + (finding.getKey() == null ? "the key(s) its WHERE selects" : "'" + finding.getKey() + "'")
            + " — set the section in the INSERT that creates the key, and move an existing key from the Super Admin"
            + " Specificities screen.";
        } else if (finding.isCategory2Insert()) {
          addInsertFailures(name, finding, declared, allowed, created, reported);
        }
        if (failure != null) {
          reported.add(failure);
        }
      }
      failures.addAll(reported);
    }
    return failures;
  }

  private static void addInsertFailures(String name, Finding finding, Map<String, List<String>> declared,
    Set<String> allowed, Map<String, List<Creation>> created, Set<String> reported) {
    String key = finding.getKey();
    String effects = effectsFailure(name, key, declared, allowed);
    if (effects != null) {
      reported.add(effects);
    }
    if (finding.getSection() == Finding.Section.MISSING) {
      reported.add(name + ": specificity '" + key + "' sets no section — add section_id to the INSERT with"
        + " (SELECT id FROM parameter_sections WHERE code = '<code>').");
    } else if (finding.getSection() == Finding.Section.ID) {
      reported.add(name + ": specificity '" + key + "' sets its section by numeric id — ids differ between"
        + " databases, so use (SELECT id FROM parameter_sections WHERE code = '<code>') instead.");
    } else {
      String code = sectionCodeFailure(name, finding.getPosition(), key, finding.getSectionCode(), created);
      if (code != null) {
        reported.add(code);
      }
    }
  }

  private SpecificityMigrationScanner() {
  }
}
