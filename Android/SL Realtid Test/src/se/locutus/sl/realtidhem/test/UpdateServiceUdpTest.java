package se.locutus.sl.realtidhem.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import se.locutus.sl.realtidhem.test.util.UpdateServiceTester;

import android.test.ServiceTestCase;

public class UpdateServiceUdpTest extends ServiceTestCase<UpdateServiceTester>  {

  public UpdateServiceUdpTest() {
    super(UpdateServiceTester.class);
  }

  public void testAllMethodsWithUdpTransport() throws Exception {
    for (Method m : UpdateServiceTest.class.getMethods()) {
      if (m.isAnnotationPresent(UpdateServiceTest.AlsoRunAsUdpProtoTest.class)) {
         System.err.println("Running " + m + " as UdpTest");
         UpdateServiceTest test = new UpdateServiceTest();
         test.setContext(getContext());
         test.setUp();
         test.putBooleanSetting("udpMode", true);
         try {
           m.invoke(test);
         } catch (InvocationTargetException e) {
           e.getCause().printStackTrace();
           fail("Invocation failed " + m + " \n Exception:  " + e);
         }
         //test.tea
      }
   }
  }
}
