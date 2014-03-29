package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import se.poochoo.PositionExtractor;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;

public class PositionExtractorTest {

  private SmartRequest requestWithPosition(
      SelectionDeviceData.Position first,
      SelectionDeviceData.Position second) {
    SelectionDeviceData.Builder dataBuilder = SelectionDeviceData.newBuilder();
    if (first != null) {
      dataBuilder.setPosition(first);
    }
    if (second != null) {
      dataBuilder.addPreviousPosition(second);
    }
    return SmartRequest.newBuilder()
        .setDeviceData(dataBuilder)
        .build();
  }

  private SelectionDeviceData.Position FIRST = SelectionDeviceData.Position.newBuilder()
      .setAccuracy(80)
      .setLat(1.0)
      .setLng(1.0)
      .setTime(-1000)
      .build();

  private SelectionDeviceData.Position SECOND = SelectionDeviceData.Position.newBuilder()
      .setAccuracy(85)
      .setLat(2.0)
      .setLng(2.0)
      .setTime(-2000)
      .build();

  private SelectionDeviceData.Position THIRD = SelectionDeviceData.Position.newBuilder()
      .setAccuracy(80)
      .setLat(0.0)
      .setLng(0.0)
      .setTime(-1)
      .build();

  private SelectionDeviceData.Position FOURTH = SelectionDeviceData.Position.newBuilder()
      .setAccuracy(85)
      .setLat(3.0)
      .setLng(3.0)
      .setTime(-1)
      .build();

  @Test
  public void testNoExtrapolate() {
    assertEquals(null, PositionExtractor.fromRequest(SmartRequest.getDefaultInstance()));
    assertEquals(null, PositionExtractor.fromRequest(requestWithPosition(null, null)));
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(FIRST, null)));
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND.toBuilder().setTime(10).build())));
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND.toBuilder().setAccuracy(110).build())));
  }

  @Test
  public void testExtrapolate() {
    assertEquals(THIRD, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND)));
    assertEquals(FOURTH, PositionExtractor.fromRequest(requestWithPosition(
        SECOND,
        FIRST.toBuilder().setTime(SECOND.getTime() - 1000).build())));
  }
}
