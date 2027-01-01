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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.Validate;

/** A business entity and the properties available on it, including inherited properties. */
public abstract class SdkBusinessEntity {

  /** How to identify and display an instance, possibly through another business entity. */
  public record InstanceIdentifier(String prefix, String schemeName, SdkBusinessEntity referencedBusinessEntity,
      SdkField identifierField, SdkField captionField) {}

  /** How a change notice identifies an instance of this business entity. */
  public record ChangeIdentification(Boolean identifyInChangeNotice, Boolean useInstanceIdentifier,
      String changeIdentifier) {}

  private final String id;
  private final String name;
  private final String description;
  private final String labelId;
  private final boolean repeatable;
  private final SdkNode node;
  private final ChangeIdentification changeIdentification;
  private InstanceIdentifier instanceIdentifier;
  private final Map<String, SdkBusinessEntityProperty> properties = new LinkedHashMap<>();
  private SdkBusinessEntity baseEntity;

  protected SdkBusinessEntity(final String id, final String name, final String description,
      final String labelId, final boolean repeatable, final SdkNode node,
      final ChangeIdentification changeIdentification) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.labelId = labelId;
    this.repeatable = repeatable;
    this.node = node;
    this.changeIdentification = changeIdentification;
  }

  void link(final SdkBusinessEntity baseEntity, final InstanceIdentifier identifier) {
    this.baseEntity = baseEntity;
    this.instanceIdentifier = identifier;
  }

  void declare(final SdkBusinessEntityProperty property) {
    Validate.isTrue(this.properties.putIfAbsent(property.getName(), property) == null,
        "Duplicate property: %s.%s", this.getId(), property.getName());
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public String getDescription() {
    return this.description;
  }

  public String getLabelId() {
    return this.labelId;
  }

  public boolean isRepeatable() {
    return this.repeatable;
  }

  /** @return the anchor node, or null for a business entity such as Address with no anchor */
  public SdkNode getNode() {
    return this.node;
  }

  /** @return the business entity from which this one inherits, or null */
  public SdkBusinessEntity getBaseEntity() {
    return this.baseEntity;
  }

  /** @return the instance identifier declared on this business entity, or null if omitted */
  public InstanceIdentifier getInstanceIdentifier() {
    return this.instanceIdentifier;
  }

  public ChangeIdentification getChangeIdentification() {
    return this.changeIdentification;
  }

  /** @return property declarations, including inherited properties, in SDK order */
  public Map<String, SdkBusinessEntityProperty> getProperties() {
    return Collections.unmodifiableMap(this.properties);
  }

  /** @return the property declaration, or null if the entity has no such property */
  public SdkBusinessEntityProperty getProperty(final String name) {
    return this.properties.get(name);
  }
}
