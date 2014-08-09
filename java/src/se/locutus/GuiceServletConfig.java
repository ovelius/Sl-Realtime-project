package se.locutus;

import java.util.Map;

import se.locutus.servlets.Ajax;
import se.locutus.servlets.Fetcher;
import se.locutus.servlets.ParameterServlet;
import se.locutus.servlets.PositionsServlet;
import se.locutus.servlets.SMSServlet;
import se.locutus.servlets.TripSerlvet;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.servlet.GuiceServletContextListener;
import com.google.inject.servlet.ServletModule;

public class GuiceServletConfig extends GuiceServletContextListener {

  @Override
  protected Injector getInjector() {
    Injector i =  Guice.createInjector(new ServletModule() {
      @Override
      protected void configureServlets() {
        serve("/F").with(Fetcher.class);
        serve("/P").with(PositionsServlet.class);
        serve("/T").with(TripSerlvet.class);
        serve("/Ajax").with(Ajax.class);
        serve("/M").with(ParameterServlet.class);
        serve("/sms").with(SMSServlet.class);
      }
    });
    for (Map.Entry<?, ?> e : i.getAllBindings().entrySet()) {
      System.err.println(e);
    }
    return i;
  }
}