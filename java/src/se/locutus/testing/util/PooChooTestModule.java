package se.locutus.testing.util;

import java.sql.Connection;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import se.locutus.db.SQLWrapper;
import se.locutus.ng.NgAdapter;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.util.DepartureStatistics;
import se.poochoo.ColorAdapter;
import se.poochoo.PooChooModule;
import se.poochoo.net.HttpLoaderModule;

import com.google.common.collect.ImmutableMap;
import com.google.guiceberry.GuiceBerryModule;
import com.google.inject.AbstractModule;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;
import com.google.inject.Provider;
import com.google.inject.Scopes;
import com.google.inject.servlet.RequestParameters;
import com.google.inject.servlet.RequestScoped;

import jakarta.servlet.http.HttpServletRequest;

public class PooChooTestModule extends AbstractModule {

  @Override
  protected void configure() {
    install(new GuiceBerryModule());
    install(new PooChooModule());
    install(new AbstractModule() {
      @Override
      protected void configure() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        bind(HttpServletRequest.class).toInstance(request);
        bind(MockHttpServletRequest.class).toInstance(request);
        bind(HttpLoaderModule.HTTP_LOADER_KEY)
            .to(TestDataLoader.class);
        bindScope(RequestScoped.class, Scopes.NO_SCOPE);
        bind(Connection.class).toProvider(
            SQLWrapper.withLocalDb());
        bind(Clock.class)
            .to(TestClock.class)
            .in(Scopes.SINGLETON);
        bind(ExecutorService.class).toInstance(
            Executors.newSingleThreadExecutor());
        bind(Key.get(new TypeLiteral<Map<String, String[]>>() { },
                     RequestParameters.class))
            .toInstance(request.getParameterMap());
        
        bind(DepartureStatistics.class).toProvider(DepartureStatistics.DISABLED_PROVIDER).in(Scopes.SINGLETON);
      }
    });
  }
}
