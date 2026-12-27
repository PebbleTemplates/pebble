/*
 * This file is part of Pebble.
 *
 * Copyright (c) 2014 by Mitchell Bösecke
 *
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */
package io.pebbletemplates.pebble;

import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.loader.StringLoader;
import io.pebbletemplates.pebble.template.PebbleTemplate;
import io.pebbletemplates.pebble.utils.Pair;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class LogicTest {

  @Test
  void testUnaryOperators() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if -2 == -+(5 - 3) %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testNotUnaryOperator() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if not (val) %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    Writer writer;

    // "val" value not set at all yet

    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    context.put("val", null);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    context.put("val", false);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    context.put("val", true);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test
  void testNotUnaryOperatorWithStrictVariables() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(true).build();

    String source = "{% if not (val) %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    Writer writer;

    // "val" value not set at all yet

    try {
      writer = new StringWriter();
      template.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    try {
      context.put("val", null);
      writer = new StringWriter();
      template.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    context.put("val", false);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    context.put("val", true);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  /**
   * Issue #36
   */
  @Test
  void testTruthinessOfNullVariableWithoutStrictMode() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if foobar %}true{% else %}false{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    Writer writer = new StringWriter();

    // "foobar" value not set at all yet

    template.evaluate(writer, context);
    assertEquals("false", writer.toString());

    context.put("foobar", null);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("false", writer.toString());

    context.put("foobar", false);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("false", writer.toString());

    context.put("foobar", true);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());
  }

  @Test
  void testTruthinessOfNullVariableWithStrictMode() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(true).build();

    String source = "{% if foobar %}true{% else %}false{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    Writer writer;

    // "foobar" value not set at all yet

    try {
      writer = new StringWriter();
      template.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    try {
      writer = new StringWriter();
      context.put("foobar", null);
      template.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    writer = new StringWriter();
    context.put("foobar", false);
    template.evaluate(writer, context);
    assertEquals("false", writer.toString());

    writer = new StringWriter();
    context.put("foobar", true);
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());
  }

  @Test
  void testBinaryOperators() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ 8 + 5 * 4 - (6 + 10 / 2)  + 44 }}-{{ 10%3 }}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("61-1", writer.toString());
  }

  /**
   * Problem existed where getAttribute would return an Object type which was an invalid operand for
   * java's algebraic operators.
   */
  @Test
  void testBinaryOperatorOnAttribute() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source =
        "{{ 1 + item.changeInt }} " + "{{ 1 - item.changeInt }} " + "{{ 2 * item.changeInt }} "
            + "{{ 11 / item.changeInt }} " + "{{ 4 % item.changeInt }}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("4 -2 6 3 1", writer.toString());
  }

  @Test
  void testBinaryOperatorsBigDecimal() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ number1 + number2 * number1 / number2 }}-{{number1 % number2}}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigDecimal.valueOf(100d));
    context.put("number2", BigDecimal.valueOf(30d));

    template.evaluate(writer, context);
    assertEquals("200.0-10.0", writer.toString());
  }

  @Test
  void testBinaryOperatorsBigDecimalWithDouble() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ number1 + number2 * number1 / number2 }}-{{number1 % number2}}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigDecimal.valueOf(100d));
    context.put("number2", 30d);

    template.evaluate(writer, context);
    assertEquals("200.0-10.0", writer.toString());
  }

  @Test
  void testBinaryOperatorsBigInteger() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ number1 + number2 * number1 / number2 }}-{{number1 % number2}}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigInteger.valueOf(100));
    context.put("number2", BigInteger.valueOf(30));

    template.evaluate(writer, context);
    assertEquals("200-10", writer.toString());
  }

  @Test
  void testBinaryOperatorsBigIntegerWithLong() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ number1 + number2 * number1 / number2 }}-{{number1 % number2}}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigInteger.valueOf(100));
    context.put("number2", 30L);

    template.evaluate(writer, context);
    assertEquals("200-10", writer.toString());
  }

  @Test
  void testBinaryOperatorsShort() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ number1 + number2 * number1 / number2 }}-{{number1 % number2}}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();

    Map<String, Object> context = new HashMap<>();
    context.put("number1", (short) 100);
    context.put("number2", (short) 30);

    template.evaluate(writer, context);
    assertEquals("200-10", writer.toString());
  }

  @ParameterizedTest
  @MethodSource("binaryOperatorTestData")
  void testBinaryOperatorsWithStringOperands(Object left, Object right, String operator, String expected) throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ left " + operator + " right }}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("left", left);
    context.put("right", right);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals(expected, writer.toString());
  }

  private static Stream<Arguments> binaryOperatorTestData() {
    return Stream.of(
        // Addition (+)
        arguments(10, 2, "+", "12"),            // int + int
        arguments(10, "2", "+", "102"),         // int + string = string concatenation
        arguments(10, 2.5f, "+", "12.5"),       // int + float
        arguments(10, 2.5d, "+", "12.5"),       // int + double
        arguments(10, 2L, "+", "12"),           // int + long

        arguments("10", 2, "+", "102"),         // string + int = string concatenation
        arguments("10", "2", "+", "102"),       // string + string = string concatenation
        arguments("10", 2.5f, "+", "102.5"),    // string + float = string concatenation
        arguments("10", 2.5d, "+", "102.5"),    // string + double = string concatenation
        arguments("10", 2L, "+", "102"),        // string + long = string concatenation

        arguments(10.5f, 2, "+", "12.5"),       // float + int
        arguments(10.5f, "2", "+", "10.52"),    // float + string = string concatenation
        arguments(10.5f, 2.5f, "+", "13.0"),    // float + float
        arguments(10.5f, 2.5d, "+", "13.0"),    // float + double
        arguments(10.5f, 2L, "+", "12.5"),      // float + long

        arguments(10.5d, 2, "+", "12.5"),       // double + int
        arguments(10.5d, "2", "+", "10.52"),    // double + string = string concatenation
        arguments(10.5d, 2.5f, "+", "13.0"),    // double + float
        arguments(10.5d, 2.5d, "+", "13.0"),    // double + double
        arguments(10.5d, 2L, "+", "12.5"),      // double + long

        arguments(10L, 2, "+", "12"),           // long + int
        arguments(10L, "2", "+", "102"),        // long + string = string concatenation
        arguments(10L, 2.5f, "+", "12.5"),      // long + float
        arguments(10L, 2.5d, "+", "12.5"),      // long + double
        arguments(10L, 2L, "+", "12"),          // long + long


        // Subtraction (-)
        arguments(10, 2, "-", "8"),             // int - int
        arguments(10, "2", "-", "8"),           // int - string
        arguments(10, 2.5f, "-", "7.5"),        // int - float
        arguments(10, 2.5d, "-", "7.5"),        // int - double
        arguments(10, 2L, "-", "8"),            // int - long

        arguments("10", 2, "-", "8"),           // string - int
        arguments("10", "2", "-", "8"),         // string - string
        arguments("10", 2.5f, "-", "7.5"),      // string - float
        arguments("10", 2.5d, "-", "7.5"),      // string - double
        arguments("10", 2L, "-", "8"),          // string - long

        arguments(10.5f, 2, "-", "8.5"),        // float - int
        arguments(10.5f, "2", "-", "8.5"),      // float - string
        arguments(10.5f, 2.5f, "-", "8.0"),     // float - float
        arguments(10.5f, 2.5d, "-", "8.0"),     // float - double
        arguments(10.5f, 2L, "-", "8.5"),       // float - long

        arguments(10.5d, 2, "-", "8.5"),        // double - int
        arguments(10.5d, "2", "-", "8.5"),      // double - string
        arguments(10.5d, 2.5f, "-", "8.0"),     // double - float
        arguments(10.5d, 2.5d, "-", "8.0"),     // double - double
        arguments(10.5d, 2L, "-", "8.5"),       // double - long

        arguments(10L, 2, "-", "8"),            // long - int
        arguments(10L, "2", "-", "8"),          // long - string
        arguments(10L, 2.5f, "-", "7.5"),       // long - float
        arguments(10L, 2.5d, "-", "7.5"),       // long - double
        arguments(10L, 2L, "-", "8"),           // long - long

        // Multiplication (*)
        arguments(10, 2, "*", "20"),            // int * int
        arguments(10, "2", "*", "20"),          // int * string
        arguments(10, 2.5f, "*", "25.0"),       // int * float
        arguments(10, 2.5d, "*", "25.0"),       // int * double
        arguments(10, 2L, "*", "20"),           // int * long

        arguments("10", 2, "*", "20"),          // string * int
        arguments("10", "2", "*", "20"),        // string * string
        arguments("10", 2.5f, "*", "25.0"),     // string * float
        arguments("10", 2.5d, "*", "25.0"),     // string * double
        arguments("10", 2L, "*", "20"),         // string * long

        arguments(10.5f, 2, "*", "21.0"),       // float * int
        arguments(10.5f, "2", "*", "21.0"),     // float * string
        arguments(10.5f, 2.5f, "*", "26.25"),   // float * float
        arguments(10.5f, 2.5d, "*", "26.25"),   // float * double
        arguments(10.5f, 2L, "*", "21.0"),      // float * long

        arguments(10.5d, 2, "*", "21.0"),       // double * int
        arguments(10.5d, "2", "*", "21.0"),     // double * string
        arguments(10.5d, 2.5f, "*", "26.25"),   // double * float
        arguments(10.5d, 2.5d, "*", "26.25"),   // double * double
        arguments(10.5d, 2L, "*", "21.0"),      // double * long

        arguments(10L, 2, "*", "20"),           // long * int
        arguments(10L, "2", "*", "20"),         // long * string
        arguments(10L, 2.5f, "*", "25.0"),      // long * float
        arguments(10L, 2.5d, "*", "25.0"),      // long * double
        arguments(10L, 2L, "*", "20"),          // long * long


        // Division (/)
        arguments(10, 2, "/", "5"),             // int / int
        arguments(10, "2", "/", "5"),           // int / string
        arguments(10, 2.5f, "/", "4.0"),        // int / float
        arguments(10, 2.5d, "/", "4.0"),        // int / double
        arguments(10, 2L, "/", "5"),            // int / long

        arguments("10", 2, "/", "5"),           // string / int
        arguments("10", "2", "/", "5"),         // string / string
        arguments("10", 2.5f, "/", "4.0"),      // string / float
        arguments("10", 2.5d, "/", "4.0"),      // string / double
        arguments("10", 2L, "/", "5"),          // string / long

        arguments(10.5f, 2, "/", "5.25"),       // float / int
        arguments(10.5f, "2", "/", "5.25"),     // float / string
        arguments(10.5f, 2.5f, "/", "4.2"),     // float / float
        arguments(10.5f, 2.5d, "/", "4.2"),     // float / double
        arguments(10.5f, 2L, "/", "5.25"),      // float / long

        arguments(10.5d, 2, "/", "5.25"),       // double / int
        arguments(10.5d, "2", "/", "5.25"),     // double / string
        arguments(10.5d, 2.5f, "/", "4.2"),     // double / float
        arguments(10.5d, 2.5d, "/", "4.2"),     // double / double
        arguments(10.5d, 2L, "/", "5.25"),      // double / long

        arguments(10L, 2, "/", "5"),            // long / int
        arguments(10L, "2", "/", "5"),          // long / string
        arguments(10L, 2.5f, "/", "4.0"),       // long / float
        arguments(10L, 2.5d, "/", "4.0"),       // long / double
        arguments(10L, 2L, "/", "5"),           // long / long


        // Modulo (%)
        arguments(10, 2, "%", "0"),             // int % int
        arguments(10, "2", "%", "0"),           // int % string
        arguments(10, 2.5f, "%", "0.0"),        // int % float
        arguments(10, 2.5d, "%", "0.0"),        // int % double
        arguments(10, 2L, "%", "0"),            // int % long

        arguments("10", 2, "%", "0"),           // string % int
        arguments("10", "2", "%", "0"),         // string % string
        arguments("10", 2.5f, "%", "0.0"),      // string % float
        arguments("10", 2.5d, "%", "0.0"),      // string % double
        arguments("10", 2L, "%", "0"),          // string % long

        arguments(10.5f, 2, "%", "0.5"),        // float % int
        arguments(10.5f, "2", "%", "0.5"),      // float % string
        arguments(10.5f, 2.5f, "%", "0.5"),     // float % float
        arguments(10.5f, 2.5d, "%", "0.5"),     // float % double
        arguments(10.5f, 2L, "%", "0.5"),       // float % long

        arguments(10.5d, 2, "%", "0.5"),        // double % int
        arguments(10.5d, "2", "%", "0.5"),      // double % string
        arguments(10.5d, 2.5f, "%", "0.5"),     // double % float
        arguments(10.5d, 2.5d, "%", "0.5"),     // double % double
        arguments(10.5d, 2L, "%", "0.5"),       // double % long

        arguments(10L, 2, "%", "0"),            // long % int
        arguments(10L, "2", "%", "0"),          // long % string
        arguments(10L, 2.5f, "%", "0.0"),       // long % float
        arguments(10L, 2.5d, "%", "0.0"),       // long % double
        arguments(10L, 2L, "%", "0")            // long % long
    );
  }

  /**
   * Problem existed where getAttribute would return an Object type which was an invalid operand for
   * java's algebraic operators.
   */
  @Test
  void testUnaryOperatorOnAttribute() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if -5 > -item.changeInt %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test
  void testNotUnaryOperatorOnAttribute() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if not(item.truthy) %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test
  void testLogicOperatorOnAttributes() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if item.truthy and item.falsy %}yes{% else %}no{% endif %}"
        + "{% if item.truthy or item.falsy %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("noyes", writer.toString());
  }

  @Test
  void testLogicOperatorsWithNullValues() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if a %}yes{% else %}no{% endif %}"
        + "{% if b %}yes{% else %}no{% endif %}"
        + "{% if c %}yes{% else %}no{% endif %}"
        + "{% if d %}yes{% else %}no{% endif %}"

        + "{% if true and a %}yes{% else %}no{% endif %}"
        + "{% if true and b %}yes{% else %}no{% endif %}"
        + "{% if true and c %}yes{% else %}no{% endif %}"
        + "{% if true and d %}yes{% else %}no{% endif %}"

        + "{% if a and true %}yes{% else %}no{% endif %}"
        + "{% if b and true %}yes{% else %}no{% endif %}"
        + "{% if c and true %}yes{% else %}no{% endif %}"
        + "{% if d and true %}yes{% else %}no{% endif %}"

        + "{% if false or a %}yes{% else %}no{% endif %}"
        + "{% if false or b %}yes{% else %}no{% endif %}"
        + "{% if false or c %}yes{% else %}no{% endif %}"
        + "{% if false or d %}yes{% else %}no{% endif %}"

        + "{% if a or false %}yes{% else %}no{% endif %}"
        + "{% if b or false %}yes{% else %}no{% endif %}"
        + "{% if c or false %}yes{% else %}no{% endif %}"
        + "{% if d or false %}yes{% else %}no{% endif %}";

    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("b", null);
    context.put("c", false);
    context.put("d", true);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("nononoyes" + "nononoyes" + "nononoyes" + "nononoyes" + "nononoyes",
        writer.toString());
  }

  @Test
  void testLogicOperatorsWithNullValuesWithStrictVariables()
      throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(true).build();

    String andSource = "{% if a and b %}yes{% else %}no{% endif %}";
    String orSource = "{% if a or b %}yes{% else %}no{% endif %}";
    PebbleTemplate andTemplate = pebble.getTemplate(andSource);
    PebbleTemplate orTemplate = pebble.getTemplate(orSource);

    Map<String, Object> context = new HashMap<>();
    Writer writer;

    // values not set at all yet

    try {
      writer = new StringWriter();
      andTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    try {
      writer = new StringWriter();
      orTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    context.put("a", null);
    context.put("b", null);

    try {
      writer = new StringWriter();
      andTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    try {
      writer = new StringWriter();
      orTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    context.put("a", null);
    context.put("b", false);

    try {
      writer = new StringWriter();
      andTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    try {
      writer = new StringWriter();
      orTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    context.put("a", false);
    context.put("b", null);

    writer = new StringWriter();
    andTemplate.evaluate(writer, context);
    assertEquals("no", writer.toString());

    try {
      writer = new StringWriter();
      orTemplate.evaluate(writer, context);
      fail("Exception not thrown");
    } catch (PebbleException e) {
    }

    context.put("a", true);
    context.put("b", false);

    writer = new StringWriter();
    andTemplate.evaluate(writer, context);
    assertEquals("no", writer.toString());

    writer = new StringWriter();
    orTemplate.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testNotOperatorPrecedence() throws IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if not item.falsy and not item.truthy %}This should not be displayed{% else %}All's good{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("All's good", writer.toString());
  }

  @Test
  void testNotOperatorWithParenthesisPrecedence() throws IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if (not item.falsy) and (not item.truthy) %}This should not be displayed{% else %}All's good{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("All's good", writer.toString());
  }

  @Test
  void testTernary() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ true ? 1 : 2 }}-{{ 1 + 4 == 5 ?(2-1) : 2 }}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("1-1", writer.toString());
  }

  @Test
  void testComparisons() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 3 > 2 %}yes{% endif %}" +
        "{% if 2 > 3 %}no{% endif %}" +
        "{% if 2 > 2 %}no{% endif %}" +
        "{% if 2 < 3 %}yes{% endif %}" +
        "{% if 3 < 2 %}no{% endif %}" +
        "{% if 2 < 2 %}no{% endif %}" +
        "{% if 3 >= 3 %}yes{% endif %}" +
        "{% if 3 >= 2 %}yes{% endif %}" +
        "{% if 2 >= 3 %}no{% endif %}" +
        "{% if 3 <= 3 %}yes{% endif %}" +
        "{% if 3 <= 2 %}no{% endif %}" +
        "{% if 2 <= 3 %}yes{% endif %}" +
        "{% if 100 <= 100 %}yes{% endif %}" +
        "{% if 2 == 2 %}yes{% endif %}" +
        "{% if 2 == 3 %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("yesyesyesyesyesyesyesyes", writer.toString());
  }

  @Test
  void testComparisonsOnDifferingOperands() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 3 > 2.0 %}yes{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("yes", writer.toString());
  }

  @Test()
  void testEqualsOperator() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 'test' equals obj2 %}yes{% endif %}{% if 'blue' equals 'red' %}no{% else %}yes{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("obj2", "test");

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yesyes", writer.toString());
  }

  @Test()
  void testEqualsOperatorWithNulls() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if null equals null %}yes{% endif %}{% if null equals obj %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("obj", null);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yesyes", writer.toString());
  }

  @Test()
  void testNotEqualsOperator() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 'Mitchell' != name %}no{% else %}yes{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("name", "Mitchell");

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test()
  void testEqualsOperatorWithPrimitives() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 1 equals 1 %}yes{% endif %}{% if 3 equals item.changeInt %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yesyes", writer.toString());
  }

  /**
   * There was an bug where two Number objects (Integer, Double etc.) were compared for equality
   * using ==. This was fixed to use equals().
   *
   * @see https://github.com/mbosecke/pebble/issues/46
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  @Test()
  void testEqualsOperatorWithNumberObjects() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if (v == 1) %}num1{% elseif (v == 999999) %}num999999{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    // Test Integer, Long, Float and Double.
    List<Pair<Number, String>> tests = new ArrayList<>();
    tests.add(new Pair(1, "num1"));
    tests.add(new Pair(999999, "num999999"));
    tests.add(new Pair(1l, "num1"));
    tests.add(new Pair(999999l, "num999999"));
    tests.add(new Pair(1f, "num1"));
    tests.add(new Pair(999999f, "num999999"));
    tests.add(new Pair(1d, "num1"));
    tests.add(new Pair(999999d, "num999999"));

    for (Pair<Number, String> test : tests) {
      Map<String, Object> context = new HashMap<>();
      context.put("v", test.getLeft());

      Writer writer = new StringWriter();
      template.evaluate(writer, context);
      assertEquals(test.getRight(), writer.toString());
    }
  }

  /**
   * There was an issue where if one of the comparison operands came from a variable object, the
   * template could not be compiled. This is because the getAttribute() method of the
   * AbstractPebbleTemplate returns Objects and Objects can not be compared to primitives.
   */
  @Test()
  void testComparisonWithAttributeOperand() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if item.change < 2.0 %}yes{% else %}no{% endif %}"
        + "{% if item.change <= 2.0 %}yes{% else %}no{% endif %}"
        + "{% if item.change > 2.0 %}yes{% else %}no{% endif %}"
        + "{% if item.change >= 2.0 %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("item", new Item());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yesyesnono", writer.toString());
  }

  @Test()
  void testComparisonBigDecimal() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if number1 > number2 %}yes{% endif %}" +
        "{% if number2 > number1 %}no{% endif %}" +
        "{% if number2 > number2 %}no{% endif %}" +
        "{% if number2 < number1 %}yes{% endif %}" +
        "{% if number1 < number2 %}no{% endif %}" +
        "{% if number2 < number2 %}no{% endif %}" +
        "{% if number1 >= number1 %}yes{% endif %}" +
        "{% if number1 >= number2 %}yes{% endif %}" +
        "{% if number2 >= number1 %}no{% endif %}" +
        "{% if number1 <= number1 %}yes{% endif %}" +
        "{% if number1 <= number2 %}no{% endif %}" +
        "{% if number2 <= number1 %}yes{% endif %}" +
        "{% if number2 <= number2 %}yes{% endif %}" +
        "{% if number2 == number2 %}yes{% endif %}" +
        "{% if number2 == number1 %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigDecimal.valueOf(3d));
    context.put("number2", BigDecimal.valueOf(2d));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yesyesyesyesyesyesyesyes", writer.toString());
  }

  @Test()
  void testComparisonWithNull() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if number1 > number2 %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("number1", null);
    context.put("number2", BigDecimal.valueOf(2d));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test()
  void testComparisonWithNull2() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if number1 > number2 %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigDecimal.valueOf(3d));
    context.put("number2", null);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test()
  void testComparisonBigDecimalWithDouble() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if number1 > number2 %}yes{% endif %}" +
        "{% if number2 > number1 %}no{% endif %}" +
        "{% if number2 > number2 %}no{% endif %}" +
        "{% if number2 < number1 %}yes{% endif %}" +
        "{% if number1 < number2 %}no{% endif %}" +
        "{% if number2 < number2 %}no{% endif %}" +
        "{% if number1 >= number1 %}yes{% endif %}" +
        "{% if number1 >= number2 %}yes{% endif %}" +
        "{% if number2 >= number1 %}no{% endif %}" +
        "{% if number1 <= number1 %}yes{% endif %}" +
        "{% if number1 <= number2 %}no{% endif %}" +
        "{% if number2 <= number1 %}yes{% endif %}" +
        "{% if number2 <= number2 %}yes{% endif %}" +
        "{% if number2 == number2 %}yes{% endif %}" +
        "{% if number2 == number1 %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("number1", BigDecimal.valueOf(3d));
    context.put("number2", 2d);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yesyesyesyesyesyesyesyes", writer.toString());
  }

  public class Item {

    public double change = 1.234;

    public Integer changeInt = 3;

    public boolean truthy = true;

    public Boolean falsy = false;
  }

  @Test()
  void testIsOperatorPrecedence() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 1 + 2 is odd %} true {% else %} false {% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals(" true ", writer.toString());
  }

  @Test()
  void testIsOperatorPrecedenceWithAnd() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if 3 is odd and 5 is odd %} true {% else %} false {% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals(" true ", writer.toString());
  }

  @Test
  void testContainsOperator() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if names contains 'John' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", Arrays.asList("Bob", "Maria", "John"));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testContainsOperatorWithNull() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if null contains 'John' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("no", writer.toString());
  }

  @SuppressWarnings("serial")
  @Test
  void testContainsOperator2() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if names contains 'Maria' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", new HashMap<String, String>() {

      {
        this.put("Bob", "Bob");
        this.put("Maria", "Maria");
        this.put("John", "John");
      }
    });

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testContainsOperator4() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if names contains 'Cobra' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", Arrays.asList("Bob", "Maria", "John"));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test
  void testContainsOperator5() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if names contains 'Cobra' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", "Bob Maria John");

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  @Test
  void testContainsOperatorWithAnd() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if names contains 'Bob' and names contains 'Maria' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", Arrays.asList("Bob", "Maria", "John"));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testContainsOperatorWithOr() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if names contains 'John' or names contains 'Cobra' %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", Arrays.asList("Bob", "Maria", "John"));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testContainsOperatorWithNot() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if not (names contains 'Cobra') %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("names", Arrays.asList("Bob", "Maria", "John"));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testContainsWithArrays() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if values contains value %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    Writer writer;

    // Objects
    writer = new StringWriter();
    context.put("values", new String[]{"Bob", "Marley"});
    context.put("value", "Bob");
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // boolean
    writer = new StringWriter();
    context.put("values", new boolean[]{true, false});
    context.put("value", Boolean.TRUE);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // byte
    writer = new StringWriter();
    context.put("values", new byte[]{1, 2});
    context.put("value", (byte) 1);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // char
    writer = new StringWriter();
    context.put("values", new char[]{'a', 'b'});
    context.put("value", 'a');
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // double
    writer = new StringWriter();
    context.put("values", new double[]{1.0d, 2.0d});
    context.put("value", 1.0d);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // float
    writer = new StringWriter();
    context.put("values", new float[]{1.0f, 2.0f});
    context.put("value", 1.0f);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // int
    writer = new StringWriter();
    context.put("values", new int[]{1, 2});
    context.put("value", 1);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // long
    writer = new StringWriter();
    context.put("values", new long[]{1, 2});
    context.put("value", 1L);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());

    // short
    writer = new StringWriter();
    context.put("values", new short[]{1, 2});
    context.put("value", (short) 1);
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void containsSupportsCollectionsAndObjectArraysWithNullValues() throws PebbleException,
      IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("{{ values contains value }}");
    Map<String, Object> context = new HashMap<>();

    context.put("values", Arrays.asList("one", "two", "three"));
    context.put("value", Arrays.asList("one", "three"));
    assertEquals("true", this.evaluate(template, context));
    context.put("value", Arrays.asList("one", "missing"));
    assertEquals("false", this.evaluate(template, context));

    context.put("values", new Object[]{null, "value"});
    context.put("value", null);
    assertEquals("true", this.evaluate(template, context));
    context.put("value", "missing");
    assertEquals("false", this.evaluate(template, context));
  }

  @Test
  void containsMatchesEqualNumbersAcrossTypes() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("{{ values contains value }}");
    Map<String, Object> context = new HashMap<>();

    // Collections, sorted sets, maps, and primitive/object arrays
    context.put("values", Arrays.asList(1, 2, 3));
    context.put("value", 2L);
    assertEquals("true", this.evaluate(template, context));
    context.put("value", Arrays.asList(1L, 3L));
    assertEquals("true", this.evaluate(template, context));
    context.put("value", Arrays.asList(1L, 4L));
    assertEquals("false", this.evaluate(template, context));

    context.put("values", new java.util.TreeSet<>(Arrays.asList(1, 2, 3)));
    context.put("value", 2L);
    assertEquals("true", this.evaluate(template, context));

    Map<Integer, String> intMap = new HashMap<>();
    intMap.put(1, "one");
    context.put("values", intMap);
    context.put("value", 1L);
    assertEquals("true", this.evaluate(template, context));

    java.util.TreeMap<Integer, String> sortedMap = new java.util.TreeMap<>();
    sortedMap.put(1, "one");
    context.put("values", sortedMap);
    context.put("value", 1L);
    assertEquals("true", this.evaluate(template, context));

    Object[][] matchingCases = {
        {new byte[]{1}, 1},
        {new double[]{1.0}, 1},
        {new float[]{1.0f}, 1.0d},
        {new int[]{1}, 1L},
        {new long[]{1L}, 1},
        {new short[]{1}, 1},
        {new Object[]{1, 2}, 2L}
    };
    for (Object[] testCase : matchingCases) {
      context.put("values", testCase[0]);
      context.put("value", testCase[1]);
      assertEquals("true", this.evaluate(template, context));
    }

    Object[][] nonMatchingCases = {
        {new boolean[]{true}, "true"},
        {new char[]{'a'}, "a"},
        {new int[]{1}, "1"}
    };
    for (Object[] testCase : nonMatchingCases) {
      context.put("values", testCase[0]);
      context.put("value", testCase[1]);
      assertEquals("false", this.evaluate(template, context));
    }
  }

  @Test
  void containsRejectsUnsupportedLeftHandTypes() {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("{{ value contains 'item' }}");

    assertThrows(PebbleException.class,
        () -> template.evaluate(new StringWriter(), Collections.singletonMap("value", 42)));
  }

  private String evaluate(PebbleTemplate template, Map<String, Object> context)
      throws PebbleException, IOException {
    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    return writer.toString();
  }

  /**
   * Tests if the string concatenation is working.
   */
  @Test
  void testStringConcatenation() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{{ name1 ~ name2 ~ name3 | lower }}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("name1", "Bob");
    context.put("name2", "Maria");
    context.put("name3", "John");

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("bobmariajohn", writer.toString());

  }

  /**
   * Tests if the macro output SafeString concatenation is working.
   */
  @Test
  void testMacroSafeStringConcatenation() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% macro macro1() %}Bob{% endmacro %}\n"
        + "{% macro macro2() %}Maria{% endmacro %}\n"
        + "{% macro macro3() %}John{% endmacro %}\n"
        + "{{ (macro1() + macro2() + macro3()) | lower }}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("bobmariajohn", writer.toString());

  }

  @Test
  void testListSizeEmpty() throws IOException {
    PebbleEngine pebble = new PebbleEngine.Builder()
        .loader(new StringLoader())
        .strictVariables(false)
        .build();

    String source = "{% if dirEntries.size > 0 %}\n"
        + "<p>There are available files.</p>\n"
        + "{% else %}\n"
        + "<p>There are no available files.</p>\n"
        + "{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("dirEntries", new ArrayList<>());

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("<p>There are no available files.</p>\n", writer.toString());
  }

  @Test
  void testListSize() throws IOException {
    PebbleEngine pebble = new PebbleEngine.Builder()
        .loader(new StringLoader())
        .strictVariables(false)
        .build();

    String source = "{% if dirEntries.size > 0 %}\n"
        + "<p>There are available files.</p>\n"
        + "{% else %}\n"
        + "<p>There are no available files.</p>\n"
        + "{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("dirEntries", Arrays.asList("Test"));

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("<p>There are available files.</p>\n", writer.toString());
  }
}
