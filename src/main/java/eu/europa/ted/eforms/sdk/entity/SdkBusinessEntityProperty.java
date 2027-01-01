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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.Validate;
import eu.europa.ted.eforms.sdk.json.businessentity.BusinessEntityProperty;
import eu.europa.ted.eforms.sdk.json.businessentity.NoticeComposition;

/**
 * A property declared by a business entity. In the Notice composition, its path determines
 * which field or node supplies it. For example, each use of Address.town can have a different field.
 *
 * <p>A {@link Primitive} gives a field value. An {@link EntityValued} property selects
 * either a {@link ContainedEntity} or a {@link ReferencedEntity}.
 */
public abstract sealed class SdkBusinessEntityProperty
    permits SdkBusinessEntityProperty.Primitive, SdkBusinessEntityProperty.EntityValued {
  final BusinessEntityProperty declaration;
  private final SdkBusinessEntity declaringEntity;
  private final ContainedEntity enclosingProperty;
  private final List<String> path;

  SdkBusinessEntityProperty(final BusinessEntityProperty declaration, final SdkBusinessEntity declaringEntity) {
    this.declaration = declaration;
    this.declaringEntity = declaringEntity;
    this.enclosingProperty = null;
    this.path = null;
  }

  SdkBusinessEntityProperty(final SdkBusinessEntityProperty property, final ContainedEntity enclosingProperty) {
    this.declaration = property.declaration;
    this.declaringEntity = property.declaringEntity;
    this.enclosingProperty = enclosingProperty;
    final var names = new ArrayList<String>();
    if (enclosingProperty != null) {
      names.addAll(enclosingProperty.getPath());
    }
    names.add(this.getName());
    this.path = List.copyOf(names);
  }

  public String getName() {
    return this.declaration.name();
  }

  public String getBusinessTermId() {
    return this.declaration.businessTermId();
  }

  public boolean isRepeatable() {
    return Boolean.TRUE.equals(this.declaration.repeatable());
  }

  /** @return the business entity that declared this property, including when inherited */
  public SdkBusinessEntity getDeclaringEntity() {
    return this.declaringEntity;
  }

  /** @return the property containing this one, or null for a top-level property or a declaration */
  public ContainedEntity getEnclosingProperty() {
    return this.enclosingProperty;
  }

  /** @return the property names from Notice, or null outside the Notice composition */
  public List<String> getPath() {
    return this.path;
  }

  /** A property whose value is an eForms primitive, including a standalone id-ref. */
  public static final class Primitive extends SdkBusinessEntityProperty {
    private final SdkField field;

    Primitive(final BusinessEntityProperty declaration, final SdkBusinessEntity declaringEntity) {
      super(declaration, declaringEntity);
      this.field = null;
    }

    Primitive(final SdkBusinessEntityProperty property, final ContainedEntity parent,
        final SdkField field) {
      super(property, parent);
      this.field = field;
    }

    /** @return the bound field's data type, or the declared eForms type without a field */
    public String getDataType() {
      return this.field == null ? this.declaration.dataType() : this.field.getType();
    }

    /** @return the type in the property declaration, or null if unspecified */
    public String getDeclaredDataType() {
      return this.declaration.dataType();
    }

    /** @return the field at this path, or null if no field is specified */
    public SdkField getField() {
      return this.field;
    }
  }

  /** A property that selects a business entity at a node in the notice. */
  public abstract static sealed class EntityValued extends SdkBusinessEntityProperty
      permits ContainedEntity, ReferencedEntity {
    private final SdkBusinessEntity entityType;
    private final SdkNode node;

    EntityValued(final BusinessEntityProperty declaration, final SdkBusinessEntity declaringEntity,
        final SdkBusinessEntity entityType) {
      super(declaration, declaringEntity);
      this.entityType = entityType;
      this.node = null;
    }

    EntityValued(final EntityValued property, final ContainedEntity parent, final SdkNode node) {
      super(property, parent);
      this.entityType = property.entityType;
      this.node = node;
    }

    /** @return the business entity selected by this property */
    public SdkBusinessEntity getEntityType() {
      return this.entityType;
    }

    /** @return the selected entity's node, or null if no node is specified */
    public SdkNode getNode() {
      return this.node;
    }
  }

  /** An entity described at this path in the notice, such as the address of an organisation. */
  public static final class ContainedEntity extends EntityValued {
    private final Map<String, SdkBusinessEntityProperty> properties;

    ContainedEntity(final BusinessEntityProperty declaration, final SdkBusinessEntity declaringEntity,
        final SdkBusinessEntity entityType) {
      super(declaration, declaringEntity, entityType);
      this.properties = Map.of();
    }

    ContainedEntity(final ContainedEntity property, final ContainedEntity parent, final SdkNode node,
        final NoticeComposition.Element element, final Map<String, SdkField> fields, final Map<String, SdkNode> nodes) {
      super(property, parent, node);
      this.properties = element.properties() == null ? Map.of()
          : SdkEntityFactory.compose(this.getEntityType(), this, element.properties(), fields, nodes);
    }

    /** @return the properties nested at this path in SDK order, or an empty map for a declaration */
    public Map<String, SdkBusinessEntityProperty> getProperties() {
      return this.properties;
    }

    /** @return the nested property with the given name, or null if absent */
    public SdkBusinessEntityProperty getProperty(final String name) {
      return this.properties.get(name);
    }
  }

  /**
   * An entity selected by a stored identifier. For example, LotResult.lotReference holds
   * a field on the lot result and selects a Lot at the lot node.
   */
  public static sealed class ReferencedEntity extends EntityValued
      permits ReferencedSupertype {
    private final SdkBusinessEntity declaredEntityType;
    private final SdkField referenceField;

    ReferencedEntity(final BusinessEntityProperty declaration, final SdkBusinessEntity declaringEntity,
        final SdkBusinessEntity declaredEntityType, final SdkBusinessEntity target) {
      super(declaration, declaringEntity, target);
      this.declaredEntityType = declaredEntityType;
      this.referenceField = null;
    }

    ReferencedEntity(final ReferencedEntity property, final ContainedEntity parent,
        final SdkField referenceField, final SdkNode targetNode) {
      super(property, parent, targetNode);
      this.declaredEntityType = property.declaredEntityType;
      this.referenceField = referenceField;
    }

    ReferencedEntity bind(final ContainedEntity parent, final SdkField field, final SdkNode node) {
      return new ReferencedEntity(this, parent, field, node);
    }

    /** @return the field storing the identifier at this path, or null without a binding */
    public SdkField getReferenceField() {
      return this.referenceField;
    }

    /** @return the entity named on the id-ref declaration, which can differ from the lookup type or be absent */
    public SdkBusinessEntity getDeclaredEntityType() {
      return this.declaredEntityType;
    }
  }

  /**
   * The derived entity's own reference to the instance supplying its inherited properties.
   * For example, Buyer references the BuyerOrganisation whose role it represents.
   */
  public static final class ReferencedSupertype extends ReferencedEntity {
    ReferencedSupertype(final BusinessEntityProperty declaration, final SdkBusinessEntity declaringEntity,
        final SdkBusinessEntity declaredEntityType, final SdkBusinessEntity target) {
      super(declaration, declaringEntity, declaredEntityType, target);
      Validate.isTrue(target == declaringEntity.getBaseEntity(),
          "Expected the supertype of %s, found %s", declaringEntity.getId(), target.getId());
    }

    private ReferencedSupertype(final ReferencedSupertype property,
        final ContainedEntity parent, final SdkField field, final SdkNode node) {
      super(property, parent, field, node);
    }

    @Override
    ReferencedSupertype bind(final ContainedEntity parent, final SdkField field, final SdkNode node) {
      return new ReferencedSupertype(this, parent, field, node);
    }
  }
}
