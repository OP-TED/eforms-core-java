# Common Entities

The entities in this package can be used while reading data from the eForms SDK. The following entities are implemented here:

* `SdkField`: Can hold basic information about a field, including repeatability, parent node, XPath metadata, and privacy settings.
* `SdkNode`: Can hold basic information about a node and reconstruct the node hierarchy via parent references and ancestor chain traversal.
  Both `SdkField` and `SdkNode` return an immutable `List<XsdPosition>` from `getXsdSequenceOrder()`. Each [`XsdPosition`](XsdPosition.java) gives the XML element name through `elementName()` and its one-based position within its parent through `position()`.
* `SdkCodelist`: Can hold codelist information including its codes.
* `SdkNoticeSubtype`: Can hold information about a notice subtype from the SDK's notice-types.json file.
* `SdkDataType`: Can hold field type-level metadata including privacy masking values.
* `SdkBusinessEntity` describes a business entity, its base entity (`getBaseEntity()`), anchor node, instance identifier and properties. The Notice is itself a business entity.
* `SdkBusinessEntityProperty` represents a member of a business entity. Its declaration and its uses in the Notice share the same name and declaring entity. At a path, `getEnclosingProperty()` gives the containing property, or `null` at the top level. The public nested classes describe each kind of property.
  * `Primitive` supplies a field value.
  * `EntityValued` gives the entity type and the selected node. Its two subclasses describe how the property reaches that entity.
    * `ContainedEntity` exposes the properties nested at this path.
    * `ReferencedEntity` supplies the field holding the reference. Its subclass `ReferencedSupertype` identifies the reference from a derived entity to its base entity.

Abstract entity classes have specific implementations for different major versions of the eForms SDK where needed.

This package also includes a factory class (`SdkEntityFactory`) that is meant to be used for instantiating concrete implementations of these abstract entity classes for different major versions of the eForms SDK.

