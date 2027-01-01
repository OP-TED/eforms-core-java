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
package eu.europa.ted.eforms.sdk.json.businessentity;

import java.io.Serializable;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A business entity as published, before resolving its parent and its properties. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BusinessEntity(String id, String name, String description, String labelId,
    Boolean repeatable, String parentId, String nodeId, InstanceIdentifier instanceIdentifier,
    ChangeIdentification changeIdentification) implements Serializable {
  /** The identifier and caption fields, possibly obtained from another entity. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record InstanceIdentifier(String prefix, String schemeName, String referencedBusinessEntityId,
      String identifierFieldId, String captionFieldId) implements Serializable {}

  /** How a change notice identifies an instance of this business entity. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ChangeIdentification(Boolean identifyInChangeNotice, Boolean useInstanceIdentifier,
      String changeIdentifier) implements Serializable {}
}
