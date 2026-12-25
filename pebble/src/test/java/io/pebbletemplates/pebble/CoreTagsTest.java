/**
 * **************************************************************************** his file is part of
 * Pebble.
 * <p>
 * Copyright (c) 2014 by Mitchell Bösecke
 * <p>
 * For the full copyright and license information, please view the LICENSE file that was distributed
 * with this source code. ****************************************************************************
 */
package io.pebbletemplates.pebble;

import io.pebbletemplates.pebble.attributes.methodaccess.AllowlistMethodAccessValidator;
import io.pebbletemplates.pebble.error.ParserException;
import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.loader.StringLoader;
import io.pebbletemplates.pebble.template.PebbleTemplate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

class CoreTagsTest {

  private static final AllowlistMethodAccessValidator TEST_METHOD_ACCESS_VALIDATOR =
      AllowlistMethodAccessValidator.builder().allowDefaults()
          .allowPackages("io.pebbletemplates.pebble").build();

  public static final String LINE_SEPARATOR = System.lineSeparator();

  @Test
  void testBlock() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.grandfather.peb");
    Writer writer = new StringWriter();
    template.evaluate(writer);
  }

  /**
   * This ensures that block inheritance works properly even if it skips a generation.
   */
  @Test
  void skipGenerationBlock() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.skipGenerationBlock1.peb");
    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("success", writer.toString());
  }

  /**
   * The template used to fail if the user wrapped the block name in quotes.
   */
  @Test
  void testBlockWithStringLiteralName() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% block 'content' %}hello{% endblock 'content' %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("hello", writer.toString());
  }

  @Test
  void testIf() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if false or steve == true  %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("yes", true);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("no", writer.toString());
  }

  /**
   * Issue #34
   */
  @Test
  void testIfThenElse() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if alpha %}alpha{% elseif beta %}beta{% else %}gamma{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("alpha", true);
    context.put("beta", false);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("alpha", writer.toString());
  }

  @Test
  void testIfWithDirectProperty() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% if variable %}yes{% else %}no{% endif %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("variable", true);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }


  @Test
  void testIfWhenInvalidOrNoEndifTag() throws PebbleException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();
    String source = "{% if variable %}smth{ endif %}";
    try {
      pebble.getTemplate(source);

      fail("Should fail due to invalid endif tag");
    } catch (ParserException ex) {
      assertEquals(ex.getPebbleMessage(),
          "Unexpected end of template. Pebble was looking for the \"endif\" tag");
      assertEquals(ex.getLineNumber(), (Integer) 1);
      assertEquals(ex.getFileName(), source);
    }
  }

  @Test
  void testFlush() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "start{% flush %}end";
    PebbleTemplate template = pebble.getTemplate(source);

    FlushAwareWriter writer = new FlushAwareWriter();
    template.evaluate(writer);
    List<String> flushedBuffers = writer.getFlushedBuffers();

    assertEquals("start", flushedBuffers.get(0));
    assertEquals("startend", flushedBuffers.get(1));
  }

  @Test
  void testFor() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();

    String source = "{% for user in users %}{% if loop.first %}[{{ loop.length }}]{% endif %}{% if loop.last %}[{{ loop.length }}]{% endif %}{{ loop.index }}{{ loop.revindex }}{{ user.username }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    List<User> users = new ArrayList<>();
    users.add(new User("Alex"));
    users.add(new User("Bob"));
    users.add(new User("John"));
    context.put("users", users);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("[3]02Alex11Bob[3]20John", writer.toString());
  }

  @Test
  void testForWithIterable() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();

    String source = "{% for user in users %}{% if loop.first %}[first]{% endif %}{% if loop.last %}[last]{% endif %}{{ loop.index }}{{ user.username }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Iterable<User> users = () -> new Iterator<User>() {

      User[] fixture = new User[]{new User("Alex"), new User("Bob"), new User("John")};
      int pos = 0;

      @Override
      public boolean hasNext() {
        return this.pos < this.fixture.length;
      }

      @Override
      public User next() {
        return this.fixture[this.pos++];
      }

      @Override
      public void remove() {
        throw new UnsupportedOperationException(
            "Not supported yet."); //To change body of generated methods, choose Tools | Templates.
      }
    };

    Map<String, Object> context = new HashMap<>();
    context.put("users", users);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("[first]0Alex1Bob[last]2John", writer.toString());
  }


  @Test
  void testForWithMap() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    Map<String, Integer> data = new LinkedHashMap<>();
    data.put("One", 1);
    data.put("Two", 2);
    data.put("Three", 3);

    String source = "{% for entry in data %}{{ entry.key }} {{ entry.value }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("data", data);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("One 1Two 2Three 3", writer.toString());
  }

  @Test
  void testForSequenceNumber() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for i in 0..5 %}{{i}}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("012345", writer.toString());
  }

  @Test
  void testForSequenceNumberException() throws PebbleException, IOException {
    assertThrows(PebbleException.class, () -> {
      PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
          .strictVariables(false).build();

      String source = "{% for i in 'a'..5 %}{{i}}{% endfor %}";
      PebbleTemplate template = pebble.getTemplate(source);
      Map<String, Object> context = new HashMap<>();

      Writer writer = new StringWriter();
      template.evaluate(writer, context);
    });
  }

  @Test
  void testForWhenInvalidOrNoEndforTag() throws PebbleException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();
    String source = "{% for i in 'a'..5 %}{{i}}% endfor %}";
    try {
      pebble.getTemplate(source);

      fail("Should fail due to invalid endfor tag");
    } catch (ParserException ex) {
      assertEquals(ex.getPebbleMessage(),
          "Unexpected end of template. Pebble was looking for the \"endfor\" tag");
      assertEquals(ex.getLineNumber(), (Integer) 1);
      assertEquals(ex.getFileName(), source);
    }
  }

  @Test
  void testFilterTag() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% filter upper %}hello{% endfilter %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("HELLO", writer.toString());
  }

  @Test
  void testChainedFilterTag() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% filter lower | escape %}HELLO<br>{% endfilter %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("hello&lt;br&gt;", writer.toString());
  }

  /**
   * Issue #15
   */
  @Test
  void testForIteratingOverProperty() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();

    String source = "{% for user in classroom.users %}{{ user.username }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    List<User> users = new ArrayList<>();
    users.add(new User("Alex"));
    users.add(new User("Bob"));
    Classroom classroom = new Classroom();
    classroom.setUsers(users);
    context.put("classroom", classroom);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("AlexBob", writer.toString());
  }

  @Test
  void testForWithNullIterable() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for user in users %}{{ loop.index }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("users", null);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("", writer.toString());
  }

  @Test
  void testForWithArray() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for user in users %}{{ user }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();

    String[] users = new String[3];
    users[0] = "User 1";
    users[1] = "User 2";
    users[2] = "User 3";
    context.put("users", users);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("User 1User 2User 3", writer.toString());
  }

  @Test
  void testForWithArrayOfPrimitives() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for num in ints %}{{ num }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();

    int[] ints = new int[3];
    ints[0] = 1;
    ints[1] = 2;
    ints[2] = 3;
    context.put("ints", ints);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("123", writer.toString());
  }

  /**
   * There were compilation issues when having two for loops in the same template due to the same
   * variable name being declared twice.
   */
  @Test
  void multipleForLoops() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();

    String source = "" + "{% for user in users %}{{ user.username }}{% endfor %}"
        + "{% for user in users %}{{ user.username }}{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    List<User> users = new ArrayList<>();
    users.add(new User("Alex"));
    users.add(new User("Bob"));
    context.put("users", users);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);

    assertEquals("AlexBobAlexBob", writer.toString());
  }

  @Test
  void testForElse() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for user in users %}{{ user.username }}{% else %}yes{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    List<User> users = new ArrayList<>();
    context.put("users", users);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testForElseWithNullIterable() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for user in users %}{{ user.username }}{% else %}yes{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("users", null);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("yes", writer.toString());
  }

  @Test
  void testForElseWithMissingIterable() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% for user in users %}{{ user.username }}{% else %}yes{% endfor %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    template.evaluate(writer, new HashMap<>());
    assertEquals("yes", writer.toString());
  }


  @Test
  void testCache() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% cache 'test' %}{% if foobar %}true{% else %}false{% endif %}{% endcache %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("foobar", true);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());

    //Value should be cached
    context.put("foobar", false);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());
  }

  @Test
  void testDisabledCache() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false)
        .cacheActive(false).build();

    String source = "{% cache 'test' %}{% if foobar %}true{% else %}false{% endif %}{% endcache %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("foobar", true);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());

    //Value should NOT be cached
    context.put("foobar", false);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("false", writer.toString());
  }

  @Test
  void testCacheWithVariable() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% cache 'test' + var %}{% if foobar %}true{% else %}false{% endif %}{% endcache %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Map<String, Object> context = new HashMap<>();
    context.put("foobar", true);
    context.put("var", 12);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());

    //Value should be cached
    context.put("foobar", false);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("true", writer.toString());
  }

  @Test
  void testCacheWithNoName() throws PebbleException, IOException {
    assertThrows(PebbleException.class, () -> {
      PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
          .strictVariables(false).build();

      String source = "{% cache %}{% if foobar %}true{% else %}false{% endif %}{% endcache %}";
      PebbleTemplate template = pebble.getTemplate(source);

      Map<String, Object> context = new HashMap<>();
      context.put("foobar", true);

      Writer writer = new StringWriter();
      template.evaluate(writer, context);
      assertEquals("true", writer.toString());
    });
  }

  public static class SimpleObjectA {

    private String value;

    public String getValue() {
      return this.value;
    }

    void setValue(String value) {
      this.value = value;
    }
  }

  /**
   * It is important that this object has an identical method signature as SimpleObjectA for the
   * following tests.
   *
   * @author mbosecke
   */
  public static class SimpleObjectB {

    private String value;

    public String getValue() {
      return this.value;
    }

    void setValue(String value) {
      this.value = value;
    }
  }

  /**
   * Gets the attribute of an object once so that the attribute is cached within the
   * GetAttributeExpression then evaluates the exact same template but with a null object.
   * <p>
   * Issue #57
   */
  @Test
  void testMemberCacheWithNullObject() throws PebbleException, IOException {
    SimpleObjectA a = new SimpleObjectA();
    a.setValue("A");

    Map<String, Object> context = new HashMap<>();
    context.put("object", a);

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("{{ object.value }}");

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("A", writer.toString());

    context.put("object", null);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("", writer.toString());
  }

  /**
   * Gets the attribute of an object once so that the attribute is cached within the
   * GetAttributeExpression then evaluates the exact same template but with a new type of object
   * that happens to have the same method signature.
   * <p>
   * Pull #62
   */
  @Test
  void testMemberCacheWithDifferingObjectTypes() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();

    PebbleTemplate template = pebble.getTemplate("{{ object.value }}");

    SimpleObjectA objectA = new SimpleObjectA();
    objectA.setValue("A");

    SimpleObjectB objectB = new SimpleObjectB();
    objectB.setValue("B");

    Map<String, Object> context = new HashMap<>();
    context.put("object", objectA);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("A", writer.toString());

    // swap out the object with similar one to try and break the cache
    context.put("object", objectB);

    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("B", writer.toString());
  }

  @Test
  void testImportWithinBlock() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.importWithinBlock.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("\t<input name=\"company\" value=\"forcorp\" type=\"text\" />" + LINE_SEPARATOR,
        writer.toString());
  }


  @Test
  void testDynamicInclude() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.include.dynamic.peb");

    Map<String, Object> context = new HashMap<>();

    context.put("admin", false);
    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("default footer", writer.toString());

    context.put("admin", true);
    writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("admin footer", writer.toString());
  }

  @Test
  void testNonExistingMacroOrFunction() throws PebbleException, IOException {
    assertThrows(PebbleException.class, () -> {
      PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
          .strictVariables(false).build();
      PebbleTemplate template = pebble.getTemplate("{{ nonExisting('test') }}");

      Writer writer = new StringWriter();
      template.evaluate(writer);
    });
  }

  @Test
  void testInclude() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.include1.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals(
        "TEMPLATE2" + LINE_SEPARATOR + "TEMPLATE1" + LINE_SEPARATOR + "TEMPLATE2" + LINE_SEPARATOR,
        writer.toString());
  }

  /**
   * There was an issue when including a template that had it's own inheritance chain.
   */
  @Test
  void testIncludeInheritance() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.includeInheritance1.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("success", writer.toString());
  }

  @Test
  void testIncludeWithinBlock() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.includeWithinBlock.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("TEMPLATE2" + LINE_SEPARATOR + "TEMPLATE1" + LINE_SEPARATOR, writer.toString());
  }

  /**
   * Issue #16
   */
  @Test
  void testIncludePropagatesContext() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.includePropagatesContext.peb");
    Writer writer = new StringWriter();
    Map<String, Object> context = new HashMap<>();
    context.put("name", "Mitchell");
    template.evaluate(writer, context);
    assertEquals("Mitchell", writer.toString());
  }

  /**
   * Ensures that when including a template it is safe to have conflicting block names.
   */
  @Test
  void testIncludeOverridesBlocks() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.includeOverrideBlock.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("TWO" + LINE_SEPARATOR + "ONE" + LINE_SEPARATOR + "TWO" + LINE_SEPARATOR,
        writer.toString());
  }

  /**
   * Ensures that an include with a variable override works even if a null value is passed.
   */
  @Test
  void testIncludeOverridesVariable() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.includeOverrideVariable1.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("One: one (overridden)" + LINE_SEPARATOR + "Two: ", writer.toString());
  }

  @Test
  void testSet() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% set name = 'alex'  %}{{ name }}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    context.put("name", "steve");

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("alex", writer.toString());
  }

  @Test
  void testSetInChildTemplateOutsideOfBlock() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(false).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.set.child.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("SUCCESS", writer.toString());
  }

  @Test
  void testReSetInForLoop() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();

    String source = "{% set total = 0 %}{% for i in 1..1 %}{% for item in items %}{% set total = total + item.balance %}{% endfor %}{% endfor %}{{ total }}";
    PebbleTemplate template = pebble.getTemplate(source);
    Map<String, Object> context = new HashMap<>();
    List<Map<String, Object>> items = new ArrayList<>();
    for (int i = 1; i < 4; ++i) {
      Map<String, Object> item = new HashMap<>();
      item.put("balance", i);
      items.add(item);
    }
    context.put("items", items);

    Writer writer = new StringWriter();
    template.evaluate(writer, context);
    assertEquals("6", writer.toString());
  }

  @Test
  void testVerbatim() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false).build();
    PebbleTemplate template = pebble
        .getTemplate("{% verbatim %}{{ foo }}{{ bar }}{% endverbatim %}");
    Map<String, Object> context = new HashMap<>();
    context.put("foo", "baz");

    Writer writer = new StringWriter();
    template.evaluate(writer);
    assertEquals("{{ foo }}{{ bar }}", writer.toString());
  }

  @Test
  @Timeout(value = 400, unit = TimeUnit.MILLISECONDS)
  void testParallel() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false)
        .executorService(Executors.newCachedThreadPool()).build();
    String source = "beginning {% parallel %}{{ slowObject.first }}{% endparallel %} middle {% parallel %}{{ slowObject.second }}{% endparallel %} end {% parallel %}{{ slowObject.third }}{% endparallel %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    Map<String, Object> context = new HashMap<>();
    context.put("slowObject", new SlowObject());
    template.evaluate(writer, context);

    assertEquals("beginning first middle second end third", writer.toString());

  }


  /**
   * The for loop will add variables into the evaluation context during runtime and there was an
   * issue where the evaluation context wasn't thread safe.
   */
  @Test
  void testParallelTagWhileEvaluationContextIsChanging()
      throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .strictVariables(false)
        .executorService(Executors.newCachedThreadPool()).build();
    String source = "{% for num in array %}{% parallel %}{{ loop.index }}{% endparallel %}{% endfor%}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    Map<String, Object> context = new HashMap<>();

    context.put("array", new int[10]);
    template.evaluate(writer, context);

    assertEquals("0123456789", writer.toString());
  }

  /**
   * Nested parallel tags were throwing an error.
   */
  @Test
  @Timeout(value = 600, unit = TimeUnit.MILLISECONDS)
  void testNestedParallel() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false)
        .executorService(Executors.newCachedThreadPool()).build();
    // @formatter:off
    String source = "{% parallel %}"
        + "{% parallel %}{{ slowObject.fourth() }}{% endparallel %} {% parallel %}{{ slowObject.first() }}{% endparallel %} "
        + "{% parallel %}{{ slowObject.fourth() }}{% endparallel %} {% parallel %}{{ slowObject.first() }}{% endparallel %}"
        + "{% endparallel %}";
    // @formatter:on
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    Map<String, Object> context = new HashMap<>();

    context.put("slowObject", new SlowObject());
    template.evaluate(writer, context);

    assertEquals("fourth first fourth first", writer.toString());
  }

  @Test
  @Timeout(value = 300, unit = TimeUnit.MILLISECONDS)
  void testIncludeWithinParallelTag() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().strictVariables(true)
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .executorService(Executors.newCachedThreadPool()).build();

    PebbleTemplate template = pebble.getTemplate("templates/template.parallelInclude1.peb");

    Writer writer = new StringWriter();
    Map<String, Object> context = new HashMap<>();
    context.put("slowObject", new SlowObject());
    template.evaluate(writer, context);
    assertEquals("first" + LINE_SEPARATOR + "TEMPLATE1" + LINE_SEPARATOR + "first",
        writer.toString());
  }

  @Test
  void testParallelWithoutExecutorService() throws PebbleException, IOException {

    PebbleEngine pebble = new PebbleEngine.Builder().loader(new StringLoader())
        .methodAccessValidator(TEST_METHOD_ACCESS_VALIDATOR)
        .strictVariables(false).build();

    String source = "beginning {% parallel %}{{ slowObject.first }}{% endparallel %}";
    PebbleTemplate template = pebble.getTemplate(source);

    Writer writer = new StringWriter();
    Map<String, Object> context = new HashMap<>();
    context.put("slowObject", new SlowObject());
    template.evaluate(writer, context);

    assertEquals("beginning first", writer.toString());
  }


  /**
   * Issue #159
   */
  @Test
  void testParallelWithImport() throws PebbleException, IOException {
    PebbleEngine pebble = new PebbleEngine.Builder()
        .executorService(Executors.newCachedThreadPool()).build();
    PebbleTemplate template = pebble.getTemplate("templates/template.parallelWithImport.peb");

    Writer writer = new StringWriter();
    template.evaluate(writer);

    assertEquals("success", writer.toString());
  }

  public class SlowObject {

    public String first() {
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "first";
    }

    public String second() {
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "second";
    }

    public String third() {
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "third";
    }

    public String fourth() {
      try {
        Thread.sleep(400);
      } catch (InterruptedException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
      return "fourth";
    }
  }

  public class User {

    private final String username;

    public User(String username) {
      this.username = username;
    }

    public String getUsername() {
      return this.username;
    }
  }

  public class Classroom {

    private List<User> users = new ArrayList<>();

    public List<User> getUsers() {
      return this.users;
    }

    void setUsers(List<User> users) {
      this.users = users;
    }
  }

  public class FlushAwareWriter extends StringWriter {

    private List<String> buffers = new ArrayList<>();

    @Override
    public void flush() {
      this.buffers.add(this.getBuffer().toString());
      super.flush();
    }

    public List<String> getFlushedBuffers() {
      return this.buffers;
    }
  }
}
