package io.pebbletemplates.spring.reactive;

import io.pebbletemplates.pebble.PebbleEngine;
import org.springframework.web.reactive.result.view.AbstractUrlBasedView;
import org.springframework.web.reactive.result.view.UrlBasedViewResolver;

public class PebbleReactiveViewResolver extends UrlBasedViewResolver {

  private final PebbleEngine pebbleEngine;
  private boolean exposeBeans;

  public PebbleReactiveViewResolver(PebbleEngine pebbleEngine) {
    this.setViewClass(this.requiredViewClass());
    this.pebbleEngine = pebbleEngine;
  }

  @Override
  protected AbstractUrlBasedView createView(String viewName) {
    PebbleReactiveView view = (PebbleReactiveView) super.createView(viewName);
    view.setPebbleEngine(this.pebbleEngine);
    view.setTemplateName(viewName);
    view.setExposeBeans(this.exposeBeans);

    return view;
  }

  public void setExposeBeans(boolean exposeBeans) {
    this.exposeBeans = exposeBeans;
  }

  @Override
  protected Class<?> requiredViewClass() {
    return PebbleReactiveView.class;
  }
}
