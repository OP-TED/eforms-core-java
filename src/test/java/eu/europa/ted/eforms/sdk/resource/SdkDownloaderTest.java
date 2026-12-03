package eu.europa.ted.eforms.sdk.resource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import eu.europa.ted.MavenTestSetup;

class SdkDownloaderTest extends MavenTestSetup {
  private static final Path SDK_ROOT_DIR = Path.of("target/eforms-sdk");

  private void checkVersions(String sdkBaseVersion, String sdkFullVersion, String sdkDirName)
      throws IOException {
    Path versionFilePath = Path.of(SDK_ROOT_DIR.toString(), sdkDirName, "VERSION");
    Assertions.assertEquals(sdkFullVersion, Files.readString(versionFilePath));

    Path fieldsJsonPath = Path.of(SDK_ROOT_DIR.toString(), sdkDirName, "fields", "fields.json");
    String sdkVersionOnFieldsJson = StringUtils.EMPTY;

    try (JsonParser jsonParser = new JsonFactory().createParser(fieldsJsonPath.toFile())) {
      while (jsonParser.nextToken() != JsonToken.END_OBJECT) {
        if ("sdkVersion".equals(jsonParser.getCurrentName())) {
          jsonParser.nextToken();
          sdkVersionOnFieldsJson =
              StringUtils.removeStart(jsonParser.getValueAsString(), "eforms-sdk-");
          break;
        }
      }
    }

    Assertions.assertEquals(sdkBaseVersion, sdkVersionOnFieldsJson);
  }

  @Test
  void testDownloadSdkMinor() throws IOException {
    SdkDownloader.downloadSdk("0.6", SDK_ROOT_DIR);
    checkVersions("0.6.0", "0.6.2", "0.6");

    SdkDownloader.downloadSdk("0.7", SDK_ROOT_DIR);
    checkVersions("0.7.0", "0.7.3", "0.7");

    SdkDownloader.downloadSdk("1.0", SDK_ROOT_DIR);
    checkVersions("1.0.0", "1.0.2", "1.0");

    SdkDownloader.downloadSdk("1.1", SDK_ROOT_DIR, false);
    checkVersions("1.1.0", "1.1.3", "1.1");
    
    SdkDownloader.downloadSdk("1.1", SDK_ROOT_DIR, true);
    checkVersions("1.1.4", "1.1.4-SNAPSHOT", "1.1");
    
    SdkDownloader.downloadSdk("2.0", SDK_ROOT_DIR, false);
    checkVersions("2.0.0", "2.0.0-rc.1", "2.0");
    
    SdkDownloader.downloadSdk("2.0", SDK_ROOT_DIR, true);
    checkVersions("2.0.0", "2.0.0-SNAPSHOT", "2.0");
  }

  @Test
  void testDownloadSdkPatch() throws IOException {
    SdkDownloader.downloadSdk("0.6.2", SDK_ROOT_DIR);
    checkVersions("0.6.0", "0.6.2", "0.6.2");

    SdkDownloader.downloadSdk("0.7.3", SDK_ROOT_DIR);
    checkVersions("0.7.0", "0.7.3", "0.7.3");

    SdkDownloader.downloadSdk("1.0.0-beta.1", SDK_ROOT_DIR);
    checkVersions("1.0.0", "1.0.0-beta.1", "1.0.0-beta.1");

    SdkDownloader.downloadSdk("1.0.2", SDK_ROOT_DIR);
    checkVersions("1.0.0", "1.0.2", "1.0.2");

    SdkDownloader.downloadSdk("1.1.3", SDK_ROOT_DIR);
    checkVersions("1.1.0", "1.1.3", "1.1.3");
  }

  /**
   * Some published SDK packages contain {@code ${project.version}} in their VERSION file instead of
   * their version (TEDEFO-5428). The library writes the version it downloaded into the file, so that a
   * second call finds it and does not unpack the SDK again.
   */
  @Test
  void testDownloadSdkWithWrongVersionFile() throws IOException {
    // Start from an empty folder: a folder left by an earlier run would hide the problem.
    FileUtils.deleteDirectory(SDK_ROOT_DIR.resolve("0.8.0").toFile());

    SdkDownloader.downloadSdk("0.8.0", SDK_ROOT_DIR);
    checkVersions("0.8.0", "0.8.0", "0.8.0");

    // A file that unpacking again would delete, along with the whole folder.
    Path marker = Path.of(SDK_ROOT_DIR.toString(), "0.8.0", "marker");
    Files.writeString(marker, "kept");

    SdkDownloader.downloadSdk("0.8.0", SDK_ROOT_DIR);
    checkVersions("0.8.0", "0.8.0", "0.8.0");
    Assertions.assertTrue(Files.exists(marker), "The SDK was unpacked again");
  }

  /**
   * A snapshot is unpacked again at every call, because a newer build of the same snapshot version
   * may be available (TEDEFO-5429).
   */
  @Test
  void testDownloadSnapshotUnpacksAgain() throws IOException {
    SdkDownloader.downloadSdk("1.1", SDK_ROOT_DIR, true);
    checkVersions("1.1.4", "1.1.4-SNAPSHOT", "1.1");

    // A file that unpacking again deletes, along with the whole folder.
    Path marker = Path.of(SDK_ROOT_DIR.toString(), "1.1", "marker");
    Files.writeString(marker, "removed");

    SdkDownloader.downloadSdk("1.1", SDK_ROOT_DIR, true);
    checkVersions("1.1.4", "1.1.4-SNAPSHOT", "1.1");
    Assertions.assertFalse(Files.exists(marker), "The snapshot was not unpacked again");
  }
}
