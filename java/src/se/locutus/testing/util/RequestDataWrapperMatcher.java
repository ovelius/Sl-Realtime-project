package se.locutus.testing.util;

import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;

import se.locutus.proto.Messages.RequestDataWrapper;

import com.google.protobuf.ByteString;

public class RequestDataWrapperMatcher extends BaseMatcher<RequestDataWrapper> {

  public static RequestDataWrapperMatcher requestData(RequestDataWrapper data) {
    return new RequestDataWrapperMatcher(data);
  }

  final RequestDataWrapper requestDataWrapper;

  private RequestDataWrapperMatcher(RequestDataWrapper requestDataWrapper) {
    this.requestDataWrapper = withConstantHeader(requestDataWrapper);
  }

  private RequestDataWrapper withConstantHeader(RequestDataWrapper wrapper) {
    RequestDataWrapper.Builder builder = wrapper.toBuilder();
    builder.getHeaderBuilder().setSourceAddress(ByteString.EMPTY);
    return builder.build();
  }

  @Override
  public boolean matches(Object item) {
    if (item instanceof RequestDataWrapper) {
      return requestDataWrapper.equals(withConstantHeader((RequestDataWrapper) item));
    }
    return false;
  }

  @Override
  public void describeTo(Description description) {
    description.appendText(this.requestDataWrapper.toString());
  }
}
