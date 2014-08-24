package se.locutus.testing.util;

import java.net.URI;
import java.util.List;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
import com.google.common.base.Throwables;
import com.google.common.collect.Lists;

public class TestDataLoader implements Function<URI, String> {

  private final List<String> nextFromFile = Lists.newArrayList();

  public void addResponseFile(String fileName) {
    nextFromFile.add(fileName);
  }

  @Override
  public String apply(URI arg0) {
    Preconditions.checkState(!nextFromFile.isEmpty(),
        "No responses available");
    try {
      return TestUtil.fileContents(nextFromFile.remove(0));
    } catch (Exception e) {
      Throwables.propagate(e);
      return null;
    }
  }
}
