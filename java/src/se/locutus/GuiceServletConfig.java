package se.locutus;

import java.time.Clock;

import se.locutus.servlets.Ajax;
import se.locutus.servlets.Fetcher;
import se.locutus.servlets.ParameterServlet;
import se.locutus.servlets.PositionsServlet;
import se.locutus.servlets.SMSServlet;
import se.locutus.servlets.TripSerlvet;
import se.poochoo.PooChooModule;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.servlet.GuiceServletContextListener;
import com.google.inject.servlet.ServletModule;

public class GuiceServletConfig extends GuiceServletContextListener {

  @Override
  protected Injector getInjector() {
    return Guice.createInjector(new ServletModule() {
      @Override
      protected void configureServlets() {
        serve("/F").with(Fetcher.class);
        serve("/P").with(PositionsServlet.class);
        serve("/T").with(TripSerlvet.class);
        serve("/Ajax").with(Ajax.class);
        serve("/M").with(ParameterServlet.class);
        serve("/sms").with(SMSServlet.class);
      }
    },
    new PooChooModule(),
    new AbstractModule() {
      @Override
      protected void configure() {
        bind(java.time.Clock.class).toInstance(Clock.systemUTC());
      }
    });
  }
}