package io.pebbletemplates.pebble.lexer;

import io.pebbletemplates.pebble.error.ParserException;
import io.pebbletemplates.pebble.extension.ExtensionRegistry;
import io.pebbletemplates.pebble.extension.core.CoreExtension;
import io.pebbletemplates.pebble.loader.Loader;
import io.pebbletemplates.pebble.loader.StringLoader;
import io.pebbletemplates.pebble.node.expression.AddExpression;
import io.pebbletemplates.pebble.operator.Associativity;
import io.pebbletemplates.pebble.operator.BinaryOperator;
import io.pebbletemplates.pebble.operator.BinaryOperatorImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LexerImplTest {

  @SuppressWarnings("unused")
  private final Logger logger = LoggerFactory.getLogger(LexerImplTest.class);

  /**
   * The Lexer Implementation under test.
   */
  private LexerImpl lexer;

  // Don't really care what the template name is, but need to have it.
  // Defined here to remove clutter from the tests
  private final String TEMPLATE_NAME = "Template Name";

  /**
   * Configure and instantiate a Lexer instance before each test.
   */
  @BeforeEach
  void setup() {
    Syntax syntax = new Syntax.Builder().setEnableNewLineTrimming(false).build();

    ExtensionRegistry extensionRegistry = new ExtensionRegistry();
    extensionRegistry.addExtension(new CoreExtension());

    this.lexer = new LexerImpl(syntax,
        extensionRegistry.getUnaryOperators().values(),
        extensionRegistry.getBinaryOperators().values());
  }

  /**
   * Test Tokenizing text.
   */
  @Test
  void testTokenizeText() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(" template content ");

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    assertThat(tokenStream.peek(0).getType()).isEqualTo(Token.Type.TEXT);
    assertThat(tokenStream.peek(0).getValue()).isEqualTo(" template content ");
    assertThat(tokenStream.peek(1).getType()).isEqualTo(Token.Type.EOF);
  }

  /**
   * Test tokenizing an expression, e.g. {{ expression }}
   */
  @Test
  void testTokenizeExpression() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader("{{ whatever }}");

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    assertThat(tokenStream.peek(0).getType()).isEqualTo(Token.Type.PRINT_START);
    assertThat(tokenStream.peek(0).getValue()).isNull();

    assertThat(tokenStream.peek(1).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(1).getValue()).isEqualTo("whatever");

    assertThat(tokenStream.peek(2).getType()).isEqualTo(Token.Type.PRINT_END);
    assertThat(tokenStream.peek(2).getValue()).isEqualTo("}}");

    assertThat(tokenStream.peek(3).getType()).isEqualTo(Token.Type.EOF);
    assertThat(tokenStream.peek(3).getValue()).isNull();
  }

  /**
   * Test tokenizing an expression, e.g. {{ expression }}
   */
  @Test
  void testVariableNameStartingWithOperator() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader("{{ is_active + contains0 }}");

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 0;
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.PRINT_START);
    assertThat(tokenStream.peek(i++).getValue()).isNull();

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("is_active");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("+");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("contains0");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.PRINT_END);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("}}");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EOF);
    assertThat(tokenStream.peek(i++).getValue()).isNull();
  }

  /**
   * Test that the longest operator wins and that a letter operator needs a word boundary.
   */
  @Test
  void testLongestOperatorAndWordBoundary() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader("{{ a is not b or c or_d and1 }}");

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 1;
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("a");
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("is not");
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("b");
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("or");
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("c");
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("or_d");
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("and1");
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.PRINT_END);
  }

  /**
   * Test that an empty custom operator is rejected when a template is tokenized.
   */
  @Test
  void testEmptyCustomOperator() {
    LexerImpl customLexer = this.lexerWithOperators("");

    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> this.tokens(customLexer, "{{ a and b }}"));
    assertThat(exception.getMessage()).isEqualTo("Operator symbol cannot be empty");
  }

  /**
   * Test a custom operator with a surrogate pair.
   */
  @Test
  void testCustomOperatorWithSurrogatePair() {
    LexerImpl customLexer = this.lexerWithOperators("\uD835\uDD38");

    assertThat(this.tokens(customLexer, "{{ a \uD835\uDD38 b and c }}")).containsExactly(
        "NAME a", "OPERATOR \uD835\uDD38", "NAME b", "OPERATOR and", "NAME c");
  }

  /**
   * Test that a custom operator with a lone high surrogate does not match half of a surrogate
   * pair.
   */
  @Test
  void testCustomOperatorWithLoneSurrogate() {
    LexerImpl customLexer = this.lexerWithOperators("\uD835");

    assertThat(this.tokens(customLexer, "{{ a \uD835 b }}")).containsExactly(
        "NAME a", "OPERATOR \uD835", "NAME b");
    assertThat(this.tokens(customLexer, "{{ a \uD835\uDD38 b }}")).containsExactly(
        "NAME a", "NAME \uD835\uDD38", "NAME b");
  }

  /**
   * Test non-ASCII custom operators, with and without a surrogate operator in the same set.
   */
  @Test
  void testMixedUnicodeOperators() {
    String template = "{{ a \u2260 b \u00fcnd c \u00fcndx plus\u00e9 d plus\u00e9e e "
        + "plus\u00e9\u00e9 or1 }}";
    String[] expected = {"NAME a", "OPERATOR \u2260", "NAME b", "OPERATOR \u00fcnd", "NAME c",
        "NAME \u00fcndx", "OPERATOR plus\u00e9", "NAME d", "NAME plus\u00e9e", "NAME e",
        "OPERATOR plus\u00e9", "NAME \u00e9", "NAME or1"};

    assertThat(this.tokens(this.lexerWithOperators("\u2260", "\u00fcnd", "plus\u00e9"),
        template)).containsExactly(expected);
    assertThat(this.tokens(
        this.lexerWithOperators("\u2260", "\u00fcnd", "plus\u00e9", "\uD835\uDD38"),
        template)).containsExactly(expected);
  }

  private LexerImpl lexerWithOperators(String... symbols) {
    Syntax syntax = new Syntax.Builder().setEnableNewLineTrimming(false).build();
    ExtensionRegistry extensionRegistry = new ExtensionRegistry();
    extensionRegistry.addExtension(new CoreExtension());
    List<BinaryOperator> binaryOperators =
        new ArrayList<>(extensionRegistry.getBinaryOperators().values());
    for (String symbol : symbols) {
      binaryOperators.add(
          new BinaryOperatorImpl(symbol, 30, AddExpression.class, Associativity.LEFT));
    }
    return new LexerImpl(syntax, extensionRegistry.getUnaryOperators().values(), binaryOperators);
  }

  private List<String> tokens(LexerImpl lexer, String template) {
    Reader templateReader = new StringLoader().getReader(template);
    TokenStream tokenStream = lexer.tokenize(templateReader, this.TEMPLATE_NAME);
    List<String> tokens = new ArrayList<>();
    for (int i = 1; tokenStream.peek(i).getType() != Token.Type.PRINT_END; i++) {
      tokens.add(tokenStream.peek(i).getType() + " " + tokenStream.peek(i).getValue());
    }
    return tokens;
  }

  /**
   * Test tokenizing Punctuation, such as the dot in item.itemType
   */
  @Test
  void testPunctuation() {

    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder
        .append("{% if item.itemType %}");
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(stringBuilder.toString());

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 0;
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
    assertThat(tokenStream.peek(i++).getValue()).isNull();

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("if");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.PUNCTUATION);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo(".");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("itemType");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EOF);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
  }

  /**
   * Test tokenizing an if statement that includes an operation and a String token
   */
  @Test
  void testIfStatementWithOperatorAndStringToken() {

    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder
        .append("{% if item equals \"string1\" %}");
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(stringBuilder.toString());

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 0;
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
    assertThat(tokenStream.peek(i++).getValue()).isNull();

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("if");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("equals");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.STRING);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("string1");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
  }

  /**
   * Test tokenize an "if" statement
   */
  @Test
  void testIfStatement() {

    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder
        .append("{% if item equals \"whatever\" %}\n")
        .append("some text\n")
        .append("{% endif %}");
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(stringBuilder.toString());

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 0;
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
    assertThat(tokenStream.peek(i++).getValue()).isNull();

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("if");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("equals");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.STRING);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("whatever");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");

	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("\nsome text\n");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("endif");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EOF);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
  }

  /**
   * Test tokenizing a For Loop
   */
  @Test
  void testTokenizeForLoop() {

    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder
        .append("{% for item in items %}\n")
        .append("stuff\n")
        .append("{% endfor %}");
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(stringBuilder.toString());

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    assertThat(tokenStream.peek(0).getType()).isEqualTo(Token.Type.EXECUTE_START);
    assertThat(tokenStream.peek(0).getValue()).isNull();

    assertThat(tokenStream.peek(1).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(1).getValue()).isEqualTo("for");

    assertThat(tokenStream.peek(2).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(2).getValue()).isEqualTo("item");

    assertThat(tokenStream.peek(3).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(3).getValue()).isEqualTo("in");

    assertThat(tokenStream.peek(4).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(4).getValue()).isEqualTo("items");

    assertThat(tokenStream.peek(5).getType()).isEqualTo(Token.Type.EXECUTE_END);
    assertThat(tokenStream.peek(5).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(6).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(6).getValue()).isEqualTo("\nstuff\n");
	
	assertThat(tokenStream.peek(7).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(7).getValue()).isNull(); 
	
	assertThat(tokenStream.peek(8).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(8).getValue()).isEqualTo("endfor");
	
	assertThat(tokenStream.peek(9).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(9).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(10).getType()).isEqualTo(Token.Type.EOF);
	assertThat(tokenStream.peek(10).getValue()).isNull(); 
  }

  /**
   * Test tokenizing an if statement with a Whitespace Control character, i.e. the "-"
   */
  @Test
  void testIfStatementWithWhitespaceControl() {

    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder
        .append("{% if item equals \"whatever\" -%}\n")
        .append("some text\n")
        .append("{%- endif %}");
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(stringBuilder.toString());

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 0;
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
    assertThat(tokenStream.peek(i++).getValue()).isNull();

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("if");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("equals");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.STRING);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("whatever");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");

	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("some text");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("endif");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EOF);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
  }

  /**
   * Test a combination of template syntax to demonstrate a complex token stream
   */
  @Test
  void testComplexTemplate() {

    StringBuilder stringBuilder = new StringBuilder();
    stringBuilder
        .append("text before for loop followed by blank line\n")
        .append("{% for item in items %}\n")
        .append("{% if item.itemType equals \"ITEM_TYPE1\" -%}\n")
        .append("Item 1\n")
        .append("{% elseif item.itemType equals \"ITEM_TYPE2\" -%}\n")
        .append("Item 2\n")
        .append("{%- endif -%}")
        .append("{% endfor -%}")
        .append("text after for loop preceded by blank line");
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader(stringBuilder.toString());

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    int i = 0;
    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("text before for loop followed by blank line\n");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
    assertThat(tokenStream.peek(i++).getValue()).isNull();

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("for");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("in");

    assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
    assertThat(tokenStream.peek(i++).getValue()).isEqualTo("items");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	// note that the new line character included as part of a TEXT token
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("\n");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("if");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.PUNCTUATION);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo(".");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("itemType");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("equals");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.STRING);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("ITEM_TYPE1");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}"); 
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("Item 1\n");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("elseif");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("item");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.PUNCTUATION);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo(".");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("itemType");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.OPERATOR);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("equals");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.STRING);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("ITEM_TYPE2");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("Item 2");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("endif");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_START);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 

	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.NAME);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("endfor");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EXECUTE_END);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("%}");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.TEXT);
	assertThat(tokenStream.peek(i++).getValue()).isEqualTo("text after for loop preceded by blank line");
	
	assertThat(tokenStream.peek(i).getType()).isEqualTo(Token.Type.EOF);
	assertThat(tokenStream.peek(i++).getValue()).isNull(); 
  }

  @Test
  void testPlainStringUnescapesBackslash() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader("{{ '\\\\' }}");

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    assertThat(tokenStream.peek(1).getType()).isEqualTo(Token.Type.STRING);
    assertThat(tokenStream.peek(1).getValue()).isEqualTo("\\");
  }

  @Test
  void testPlainStringUnescapesQuoteAndBackslash() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader("{{ '\\'' }}");

    TokenStream tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    assertThat(tokenStream.peek(1).getType()).isEqualTo(Token.Type.STRING);
    assertThat(tokenStream.peek(1).getValue()).isEqualTo("'");

    loader = new StringLoader();
    templateReader = loader.getReader("{{ '\\\\\\'' }}");

    tokenStream = this.lexer.tokenize(templateReader, this.TEMPLATE_NAME);

    assertThat(tokenStream.peek(1).getType()).isEqualTo(Token.Type.STRING);
    assertThat(tokenStream.peek(1).getValue()).isEqualTo("\\'");
  }

  @Test
  void testDoubleQuotedStringWithTrailingBackslashThrowsParserException() {
    Loader<String> loader = new StringLoader();
    Reader templateReader = loader.getReader("{{ \"abc\\");

    ParserException exception =
        assertThrows(ParserException.class,
            () -> this.lexer.tokenize(templateReader, this.TEMPLATE_NAME));

    assertThat(exception.getMessage()).contains("Unexpected character [\\]");
  }

}
