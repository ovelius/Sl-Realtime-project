package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Test;

import se.locutus.util.Clock;
import se.poochoo.PositionExtractor;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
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
      .setTime(2000)
      .build();

  private SelectionDeviceData.Position SECOND = SelectionDeviceData.Position.newBuilder()
      .setAccuracy(85)
      .setLat(2.0)
      .setLng(2.0)
      .setTime(1000)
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

  @After
  public void resetTime() {
    Clock.reset();
  }

  @Test
  public void testNoExtrapolate() {
    Clock.setTimeForTest(FIRST.getTime() + 1000);
    assertEquals(null, PositionExtractor.fromRequest(SmartRequest.getDefaultInstance()));
    assertEquals(null, PositionExtractor.fromRequest(requestWithPosition(null, null)));
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(FIRST, null)));
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND.toBuilder().setTime(3000).build())));
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND.toBuilder().setAccuracy(110).build())));
    Clock.setTimeForTest(FIRST.getTime() + 10000000);
    assertEquals(FIRST, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND)));
  }

  @Test
  public void testExtrapolate() {
    Clock.setTimeForTest(FIRST.getTime() + 1000);
    assertEquals(THIRD, PositionExtractor.fromRequest(requestWithPosition(
        FIRST,
        SECOND)));
    Clock.setTimeForTest(SECOND.getTime() + 1000);
    assertEquals(FOURTH, PositionExtractor.fromRequest(requestWithPosition(
        SECOND,
        FIRST.toBuilder().setTime(SECOND.getTime() - 1000).build())));
  }

  @Test
  public void testRealExample() {
   Position current = Position.newBuilder()
       .setAccuracy(24)
       .setLat(59.2787316)
       .setLng(17.8770232)
       .setTime(1396218508637L)
       .build();

   Position previous = Position.newBuilder()
       .setAccuracy(27)
       .setLat(59.2786345)
       .setLng(17.8772241)
       .setTime(1396218223629L)
       .build();
  
   Position expected = Position.newBuilder()
       .setAccuracy(24)
       .setLat(59.2788287)
       .setLng(17.8768223)
       .setTime(-1)
       .build();

   long diff = current.getTime() - previous.getTime();
   Clock.setTimeForTest(current.getTime() + diff);
   assertEquals(expected, PositionExtractor.fromRequest(requestWithPosition(
       current,
       previous)));
  }
}
