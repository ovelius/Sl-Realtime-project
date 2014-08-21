package se.poochoo.fetchchain;

import com.google.common.base.Function;

/**
 * Class that allows processing of data in intermediate steps.
 */
public abstract class AbstractChainedFunction<K, V> implements Function<K, V> {
  Function<K, V> inner;

  public AbstractChainedFunction<K, V> chain(
      Function<K, V> inner) {
    this.inner = inner;
    return this;
  }
}
