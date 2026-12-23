/*
 * This file is part of Pebble.
 *
 * Copyright (c) 2014 by Mitchell Bösecke
 *
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */
package io.pebbletemplates.pebble.extension.escaper;

import io.pebbletemplates.pebble.extension.AbstractNodeVisitor;
import io.pebbletemplates.pebble.node.ArgumentsNode;
import io.pebbletemplates.pebble.node.AutoEscapeNode;
import io.pebbletemplates.pebble.node.NamedArgumentNode;
import io.pebbletemplates.pebble.node.PrintNode;
import io.pebbletemplates.pebble.node.expression.BlockFunctionExpression;
import io.pebbletemplates.pebble.node.expression.ConcatenateExpression;
import io.pebbletemplates.pebble.node.expression.Expression;
import io.pebbletemplates.pebble.node.expression.FilterExpression;
import io.pebbletemplates.pebble.node.expression.FilterInvocationExpression;
import io.pebbletemplates.pebble.node.expression.LiteralStringExpression;
import io.pebbletemplates.pebble.node.expression.ParentFunctionExpression;
import io.pebbletemplates.pebble.node.expression.RenderableNodeExpression;
import io.pebbletemplates.pebble.node.expression.TernaryExpression;
import io.pebbletemplates.pebble.template.PebbleTemplateImpl;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class EscaperNodeVisitor extends AbstractNodeVisitor {

  private final LinkedList<String> strategies = new LinkedList<>();

  private final LinkedList<Boolean> active = new LinkedList<>();

  public EscaperNodeVisitor(PebbleTemplateImpl template, boolean autoEscapting) {
    super(template);
    this.pushAutoEscapeState(autoEscapting);
  }

  @Override
  public void visit(PrintNode node) {
    Expression<?> expression = node.getExpression();

    // The raw filter disables escaping of the complete filter result, so visit the body to
    // autoescape its print tags individually while preserving the body's literal markup.
    RenderableNodeExpression filterTagBody = this.filterTagBody(expression);
    if (filterTagBody != null && this.endsWithRaw(expression)) {
      filterTagBody.getNode().accept(this);
    }

    if (expression instanceof TernaryExpression) {
      TernaryExpression ternary = (TernaryExpression) expression;
      Expression<?> left = ternary.getExpression2();
      Expression<?> right = ternary.getExpression3();
      if (this.isUnsafe(left)) {
        ternary.setExpression2(this.escape(left));
      }
      if (this.isUnsafe(right)) {
        ternary.setExpression3(this.escape(right));
      }
    } else {
      if (this.isUnsafe(expression)) {
        node.setExpression(this.escape(expression));
      }
    }
  }

  @Override
  public void visit(AutoEscapeNode node) {
    this.active.push(node.isActive());
    this.strategies.push(node.getStrategy());

    node.getBody().accept(this);

    this.active.pop();
    this.strategies.pop();
  }

  /**
   * Simply wraps the input expression with a {@link EscapeFilter}.
   */
  private Expression<?> escape(Expression<?> expression) {

    /*
     * Build the arguments to the escape filter. The arguments will just
     * include the strategy being used.
     */
    List<NamedArgumentNode> namedArgs = new ArrayList<>();
    if (!this.strategies.isEmpty() && this.strategies.peek() != null) {
      String strategy = this.strategies.peek();
      namedArgs.add(new NamedArgumentNode("strategy",
          new LiteralStringExpression(strategy, expression.getLineNumber())));
    }
    ArgumentsNode args = new ArgumentsNode(null, namedArgs, expression.getLineNumber());

    /*
     * Create the filter invocation with the newly created named arguments.
     */
    FilterInvocationExpression filter = new FilterInvocationExpression("escape", args,
        expression.getLineNumber());

    /*
     * The given expression and the filter invocation now become a binary
     * expression which is what is returned.
     */
    FilterExpression binary = new FilterExpression();
    binary.setLeft(expression);
    binary.setRight(filter);
    return binary;
  }

  private boolean isUnsafe(Expression<?> expression) {

    // check whether the autoescaper is even active
    if (this.active.peek() == Boolean.FALSE) {
      return false;
    }

    boolean unsafe = true;

    // string literals are safe
    if (expression instanceof LiteralStringExpression) {
      unsafe = false;
    } else if (expression instanceof ParentFunctionExpression
        || expression instanceof BlockFunctionExpression) {
      unsafe = false;
    } else if (this.isSafeConcatenateExpr(expression)) {
      unsafe = false;
    }

    return unsafe;
  }

  /**
   * Returns true if {@code expr} is a {@link ConcatenateExpression} made up of two {@link
   * LiteralStringExpression}s.
   */
  private boolean isSafeConcatenateExpr(Expression<?> expr) {
    if (!(expr instanceof ConcatenateExpression)) {
      return false;
    }
    ConcatenateExpression cexpr = (ConcatenateExpression) expr;
    return cexpr.getLeftExpression() instanceof LiteralStringExpression
        && cexpr.getRightExpression() instanceof LiteralStringExpression;
  }

  private RenderableNodeExpression filterTagBody(Expression<?> expression) {
    Expression<?> current = expression;
    while (current instanceof FilterExpression) {
      current = ((FilterExpression) current).getLeftExpression();
    }
    return current instanceof RenderableNodeExpression ? (RenderableNodeExpression) current : null;
  }

  private boolean endsWithRaw(Expression<?> expression) {
    if (!(expression instanceof FilterExpression)) {
      return false;
    }
    Expression<?> invocation = ((FilterExpression) expression).getRightExpression();
    return invocation instanceof FilterInvocationExpression
        && "raw".equals(((FilterInvocationExpression) invocation).getFilterName());
  }

  public void pushAutoEscapeState(boolean auto) {
    this.active.push(auto);
  }

}
