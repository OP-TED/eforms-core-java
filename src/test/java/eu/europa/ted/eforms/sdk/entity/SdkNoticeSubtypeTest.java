/*
 * Copyright 2026 European Union
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the European
 * Commission – subsequent versions of the EUPL (the "Licence"); You may not use this work except in
 * compliance with the Licence. You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the Licence
 * is distributed on an "AS IS" basis, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the Licence for the specific language governing permissions and limitations under
 * the Licence.
 */
package eu.europa.ted.eforms.sdk.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import org.junit.jupiter.api.Test;
import eu.europa.ted.eforms.sdk.entity.v2.SdkNoticeSubtypeV2;

class SdkNoticeSubtypeTest {
  @Test
  void sortsIdsInTheSameOrderAsSubtypes() {
    var ids = List.of("X10", "10", "E2", "2b", "CEI", "2", "X02", "2a", "1");
    var sorted = ids.stream().sorted(SdkNoticeSubtype::compareIds).toList();
    assertEquals(List.of("1", "2", "2a", "2b", "10", "CEI", "E2", "X02", "X10"), sorted);
    assertEquals(ids.stream().map(id -> new SdkNoticeSubtypeV2(id, "document", "type"))
        .sorted().map(SdkNoticeSubtype::getId).toList(), sorted);
    assertEquals(0, SdkNoticeSubtype.compareIds("X02", "X2"));
    assertEquals(0, SdkNoticeSubtype.compareIds("CEI", "CEI"));
  }
}
