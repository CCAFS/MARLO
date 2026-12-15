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
 * Comments are skipped and statements are split on {@code ;} outside string literals, because the lexer reads quoted
 * text as one token.
 */
final class SpecificityMigrationScanner {

  /** What the scanner found in one statement: a category 2 row with a literal key, or a statement it cannot read. */
  static final class Finding {

    private final String key;
    private final String reason;

    private Finding(String key, String reason) {
      this.key = key;
      this.reason = reason;
    }

    static Finding category2Insert(String key) {
      return new Finding(key, null);
    }

    static Finding unreadable(String reason) {
      return new Finding(null, reason);
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Finding && Objects.equals(key, ((Finding) other).key)
        && Objects.equals(reason, ((Finding) other).reason);
    }

    String getKey() {
      return key;
    }

    String getReason() {
      return reason;
    }

    @Override
    public int hashCode() {
      return Objects.hash(key, reason);
    }

    boolean isUnreadable() {
      return reason != null;
    }

    @Override
    public String toString() {
      return isUnreadable() ? "Unreadable(" + reason + ")" : "Category2Insert(" + key + ")";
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

  private static void scanInsert(List<Token> statement, List<Finding> out) {
    int i = 1;
    while (i < statement.size()
      && isWord(statement.get(i), "LOW_PRIORITY", "DELAYED", "HIGH_PRIORITY", "IGNORE", "INTO")) {
      i++;
    }
    while (i + 2 < statement.size() && isSymbol(statement.get(i + 1), '.')) {
      i += 2;
    }
    if (i >= statement.size() || !isName(statement.get(i), "parameters")) {
      return;
    }
    i++;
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
          out.add(Finding.category2Insert(key));
        }
      }
    } catch (UnreadableException e) {
      out.add(Finding.unreadable(e.getMessage()));
    }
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
    for (List<Token> statement : lex(sql)) {
      if (!statement.isEmpty() && isWord(statement.get(0), "INSERT", "REPLACE")) {
        scanInsert(statement, findings);
      } else if (!statement.isEmpty() && isWord(statement.get(0), "UPDATE")) {
        scanUpdate(statement, findings);
      }
      scanHiddenWrites(statement, findings);
    }
    return findings;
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

  /**
   * The gate check (design 7.3): the failure messages, empty when every category 2 key of every gated migration has
   * an entry in {@code keys} and no gated statement is unreadable.
   */
  static List<String> gate(Path folder, String baseline, Map<String, String> exemptions, Set<String> keys)
    throws IOException {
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
    for (String name : gated) {
      if (exemptions.containsKey(name)) {
        continue;
      }
      Set<String> reported = new LinkedHashSet<>();
      for (Finding finding : scan(new String(Files.readAllBytes(folder.resolve(name)), StandardCharsets.UTF_8))) {
        if (finding.isUnreadable()) {
          reported.add(name + ": cannot read a statement on parameters (" + finding.getReason()
            + ") — rewrite it as INSERT ... (cols) VALUES/SELECT with literal key and category,"
            + " or add an exemption with a reason.");
        } else if (!keys.contains(finding.getKey())) {
          reported.add(name + ": specificity '" + finding.getKey() + "' has no entry in specificity-metadata.json"
            + " — add it with an existing area and its effects.");
        }
      }
      failures.addAll(reported);
    }
    return failures;
  }

  private SpecificityMigrationScanner() {
  }
}
