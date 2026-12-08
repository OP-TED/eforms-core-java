package eu.europa.ted.eforms.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Test;

public class SdkVersionTest {
  @Test
  void testGetMajor() {
    assertEquals("1", new SdkVersion("1.2.3").getMajor());
  }

  @Test
  void testGetMinor() {
    assertEquals("2", new SdkVersion("1.2.3").getMinor());
  }

  @Test
  void testGetPatch() {
    assertEquals("3", new SdkVersion("1.2.3").getPatch());
  }

  @Test
  void testGetNextMajor() {
    assertEquals("2.2.3", new SdkVersion("1.2.3").getNextMajor());
  }

  @Test
  void testGetNextMinor() {
    assertEquals("1.3.3", new SdkVersion("1.2.3").getNextMinor());
  }

  @Test
  void testIsMajor() {
    // SdkVersion always has a minor version number, so isMajor can never be true
    assertFalse(new SdkVersion("1.0").isMajor());
    assertFalse(new SdkVersion("1.2").isMajor());
  }

  @Test
  void testIsMinor() {
    assertTrue(new SdkVersion("2.0").isMinor());

    assertFalse(new SdkVersion("1.2.3").isMinor());
  }

  @Test
  void testIsPatch() {
    assertEquals(false, new SdkVersion("1.2").isPatch());
    
    assertEquals(true, new SdkVersion("1.2.3").isPatch());
    assertEquals(true, new SdkVersion("1.2.3-rc.4").isPatch());
  }

  @Test
  void testToNormalisedStringWithPatch() {
    assertEquals("1.2.3", new SdkVersion("1.2.3").toNormalisedString(true));
    assertEquals("1.2.3", new SdkVersion("1.2.3-SNAPSHOT").toNormalisedString(true));
    assertEquals("1.2.3", new SdkVersion("1.2.3-rc.4").toNormalisedString(true));
  }

  @Test
  void testToStringWithoutPatch() {
    assertEquals("1.2", new SdkVersion("1.2.3").toStringWithoutPatch());
    assertEquals("1.2", new SdkVersion("1.2.3-SNAPSHOT").toStringWithoutPatch());
    assertEquals("1.2", new SdkVersion("1.2.3-rc.4").toStringWithoutPatch());
  }

  @Test
  void testCompare() {
    assert(new SdkVersion("1.2.3").compareTo(new SdkVersion("1.2.2")) > 0);
    assert(new SdkVersion("1.2.3").compareTo(new SdkVersion("1.2")) > 0);
    assert(new SdkVersion("1.2.3").compareTo(new SdkVersion("1.2.3-SNAPSHOT")) > 0);
    assert(new SdkVersion("1.2.3").compareTo(new SdkVersion("1.2.3-rc.3")) > 0);
    assert(new SdkVersion("2.0.0").compareTo(new SdkVersion("2.0.0-alpha.1")) > 0);
  }

  /** A version read back after serialisation is the same version. */
  @Test
  void testASerialisedVersionIsReadBackUnchanged() throws IOException, ClassNotFoundException {
    for (final String text : new String[] {"1.13.2", "2.0.0-alpha.1", "1.13", "eforms-sdk-2.0"}) {
      final SdkVersion version = new SdkVersion(text);
      final SdkVersion readBack = serialiseAndRead(version);

      assertEquals(version, readBack, text);
      assertEquals(version.toString(), readBack.toString(), text);
      assertEquals(version.toStringWithoutPatch(), readBack.toStringWithoutPatch(), text);
      assertEquals(version.isPatch(), readBack.isPatch(), text);
      assertEquals(0, version.compareTo(readBack), text);
    }
  }

  private static SdkVersion serialiseAndRead(final SdkVersion version)
      throws IOException, ClassNotFoundException {
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(version);
    }
    try (ObjectInputStream in =
        new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      return (SdkVersion) in.readObject();
    }
  }
}
