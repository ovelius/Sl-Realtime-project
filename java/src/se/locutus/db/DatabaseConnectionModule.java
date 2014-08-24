package se.locutus.db;

import java.sql.Connection;

import com.google.inject.AbstractModule;
import com.google.inject.Scopes;

public class DatabaseConnectionModule extends AbstractModule {

  @Override
  protected void configure() {
    bind(PositionQuery.class).in(Scopes.SINGLETON);
    bind(SQLWrapper.class).asEagerSingleton();
    bind(Connection.class).toProvider(SQLWrapper.class);
  }

}
