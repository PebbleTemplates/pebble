package io.pebbletemplates.pebble;

import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.loader.StringLoader;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests if equals is working between a char and a string.
 */
class CharEqualsTest {

  /**
   * A char variable is equal to a string of the same character on either side of the operator.
   */
  @Test
  void charVariableEqualsStringLiteral() throws IOException {
    Map<String, Object> context = Collections.singletonMap("grade", 'A');

    assertThat(this.evaluate("{{ grade == 'A' }} {{ 'A' == grade }} {{ grade != 'A' }}", context))
        .isEqualTo("true true false");
    assertThat(this.evaluate("{{ grade == 'B' }} {{ grade == 'AA' }} {{ grade == '' }}", context))
        .isEqualTo("false false false");
  }

  /**
   * The first and last filters return a char for a string.
   */
  @Test
  void firstAndLastCharacterEqualStringLiteral() throws IOException {
    Map<String, Object> context = Collections.singletonMap("path", "/home");

    assertThat(this.evaluate("{{ path | first == '/' }} {{ path | last == 'e' }}", context))
        .isEqualTo("true true");
  }

  /**
   * The range function returns chars for a range of strings.
   */
  @Test
  void rangeCharacterEqualsStringLiteral() throws IOException {
    assertThat(this.evaluate(
        "{% for c in 'a'..'c' %}{% if c == 'b' %}[b]{% else %}{{ c }}{% endif %}{% endfor %}",
        Collections.emptyMap())).isEqualTo("a[b]c");
  }

  private String evaluate(String source, Map<String, Object> context)
      throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader()).build();
    Writer writer = new StringWriter();
    pebble.getTemplate(source).evaluate(writer, context);
    return writer.toString();
  }

}
