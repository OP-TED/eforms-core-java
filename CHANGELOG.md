# Changes since 2.0.0-alpha.2

These changes are on the `develop` branch and will be part of the next pre-release.

## Improvements

- **Register EFX rewriters separately from translators.** The component factory now recognises `EFX_EXPRESSION_REWRITER`, `EFX_RULES_REWRITER` and `EFX_TEMPLATE_REWRITER`. In a subclass of `SdkComponentFactory`, use `isSupported(sdkVersion, componentType, qualifier)` to check for a particular implementation before constructing its dependencies.

- **Read the schema order of a field or node** with `SdkField.getXsdSequenceOrder()` and `SdkNode.getXsdSequenceOrder()`. Both methods return an immutable `List<XsdPosition>`, including intermediate elements. Each record gives the element name and its position within its parent through `elementName()` and `position()`. An absent or incomplete sequence gives an empty list.

- **Date and time fields are paired**: a field reads `dateFieldId` and `timeFieldId` from the fields file, for SDK 1 and SDK 2. `SdkField.getDateFieldId()` gives the date field that the SDK pairs a time field with, and `getTimeFieldId()` the time field paired with a date field, or null. `getDateField()` and `getTimeField()` give the field itself, linked when the repository is built, or null when the SDK does not have it. The EFX Toolkit uses the pair to join a date with its time.
- **Compare notice subtype identifiers** in SDK order with `SdkNoticeSubtype.compareIds`.
- **Read the possible targets of a reference field** with `SdkField.getReferencedBusinessEntityIds()`. For SDK 1 and SDK 2, the list follows the order in `fields.json` and is empty when the SDK supplies no IDs.

### Business entities in SDK 2

- **Load the business entity model** with `SdkRepositoryFactory.getSdkBusinessEntityRepository`, `getSdkBusinessEntityRepositoryFromFolder` or `getSdkBusinessEntityRepositoryFromJson`. The new component type is `SdkComponentType.BUSINESS_ENTITY_REPOSITORY`.
- **Read declarations and the Notice composition separately** through `SdkBusinessEntityRepository` and its SDK 2 implementation `SdkBusinessEntityRepositoryV2`. `getNotice()` returns the Notice business entity with its property declarations. `getNoticeComposition()` returns the top-level properties in composition order. `getNoticeProperty` follows a path through the composition.
- **Inspect a property** through `SdkBusinessEntityProperty` and its nested types. `Primitive` gives the data type and field. `EntityValued` gives the entity type and node. Only `ContainedEntity` exposes nested properties at the current path. `SdkBusinessEntity.getBaseEntity()` follows inheritance. `SdkBusinessEntityProperty.getEnclosingProperty()` follows containment.
- **Follow a reference** using the stored reference field and target node on `SdkBusinessEntityProperty.ReferencedEntity` or its subclass `ReferencedSupertype`. `SdkBusinessEntityRepository.getTargetIdentifierField` gives the field to compare on an instance of the target entity. For a tenderer this is the local reference to its organisation. The `sdk.json.businessentity` records retain the original published metadata.
- **Build the model from SDK records** with `SdkEntityFactory.getSdkBusinessEntities`. It creates `SdkBusinessEntityV2` instances through `SdkComponentType.BUSINESS_ENTITY` and links their base entities, identifiers and property declarations. `getSdkNoticeComposition` uses those entities to resolve the fields and nodes at each path. Both methods take `SdkVersion` first and throw `IllegalArgumentException` for SDK versions without a registered implementation, including SDK 1.
- **The repository rejects a lookup without a matching reference property.** The error identifies the lookup in the property declarations or its path in the Notice composition. A reference can still have a stored identifier when its target has no node.

## What you need to change

### Codelist index classes

If you use these classes directly, change your imports from `eu.europa.ted.eforms.sdk.domain.codelist` to `eu.europa.ted.eforms.sdk.json.codelist`. Update the class names and recompile.

| Old class | New class |
|---|---|
| `CodelistsIndex` | `CodelistIndex` |
| `CodelistForIndex` | `CodelistIndexEntry` |

### Business entity file names

The old file names did not match the files published under `fields/fwd` in SDK 2. Update references to these `SdkConstants` fields and `SdkConstants.SdkResource` enum values before recompiling.

| Old name | New name |
|---|---|
| `BUSINESS_ENTITIES_PROPERTIES_JSON_FILE_NAME` | `BUSINESS_ENTITY_PROPERTIES_JSON_FILE_NAME` |
| `BUSINESS_ENTITIES_HIERARCHIES_JSON_FILE_NAME` | `BUSINESS_ENTITY_HIERARCHY_JSON_FILE_NAME` |
| `BUSINESS_ENTITIES_COMPOSITION_JSON_FILE_NAME` | `BUSINESS_ENTITY_COMPOSITION_JSON_FILE_NAME` |
| `FIELDS_FWD_BUSINESS_ENTITIES_PROPERTIES` | `FIELDS_FWD_BUSINESS_ENTITY_PROPERTIES` |
| `FIELDS_FWD_BUSINESS_ENTITIES_HIERARCHIES` | `FIELDS_FWD_BUSINESS_ENTITY_HIERARCHY` |
| `FIELDS_FWD_BUSINESS_ENTITIES_COMPOSITION` | `FIELDS_FWD_BUSINESS_ENTITY_COMPOSITION` |

Java inlines the file name constants, so previously compiled callers keep the old file names. Accessing a removed enum value from previously compiled code can throw `NoSuchFieldError` at runtime.

# eForms Core Library 2.0.0-alpha.2 Release Notes

The eForms Core Library is a collection of utilities used by the EFX Toolkit for Java Developers and other eForms applications.

## In this release

This is the second pre-release of version 2.0.0. It reads SDK 2 from its `fields/fwd` folder, moves to Jackson 3, and changes how applications obtain the SDK repositories. Most applications must adapt their code, as described below.

### What you need to change

The SDK repositories are now obtained only through `SdkRepositoryFactory`. The public constructors of `SdkNodeRepository`, `SdkFieldRepository`, `SdkDataTypeRepository`, `SdkCodelistRepository` and `SdkNoticeTypeRepository`, and `SdkDataTypeRepository.createDefault()`, are removed. The methods of the factory take an `SdkVersion` and the root SDK folder, as `SdkResourceLoader` does, instead of the version as text and the folder of one SDK version. When a repository cannot be created, for example because a file is missing, they throw an `InstantiationException` that gives the reason.

For SDK 2, the nodes, the fields and the data types are read from the `fields/fwd` folder. `SdkFieldV2` reads only this format, so JSON that you build yourself for an SDK 2 field must follow `fields/fwd/fields.json`.

The library now uses Jackson 3 (`tools.jackson`) instead of Jackson 2. The constructors and methods that take a `JsonNode` now take a `tools.jackson.databind.JsonNode`. Jackson 2 and Jackson 3 can be used side by side. If your application keeps Jackson 2, make sure that its build resolves `com.fasterxml.jackson.core:jackson-annotations` to version 2.23 or later, which Jackson 3 needs.

The forms of `SdkComponentFactory.getComponentImpl` and of `SdkEntityFactory` that take the SDK version as text are deprecated; use the forms that take an `SdkVersion`. Two methods deprecated long ago are removed: `XPathProcessor.join(String, String)` and `XPathStep.isSimilarTo(XPathStep)`. `SdkVersion` is now final.

### What is new

`SdkRepositoryFactory` can also read the repositories of an SDK from the folder of that SDK, wherever it is, with the `…FromFolder` methods. It can also build them from the content of the SDK files, with the `…FromJson` methods, for an application that receives this content instead of an SDK folder. It now also gives the code lists and the notice types.

### Corrections

`SdkDownloader` no longer unpacks an SDK again at every call when the `VERSION` file of the package is wrong, as in SDK 1.16.0 and 2.0.0-alpha.6.

## Download

You can download the latest eForms Core library from Maven Central.

[![Maven Central](https://img.shields.io/maven-central/v/eu.europa.ted.eforms/eforms-core-java?label=Download%20&style=flat-square)](https://central.sonatype.com/artifact/eu.europa.ted.eforms/eforms-core-java)

# eForms Core Library 2.0.0-alpha.1 Release Notes

The eForms Core Library is a collection of utilities used by the EFX Toolkit for Java Developers and other eForms applications.

## In this release

This is the first pre-release of version 2.0.0. It contains all the changes of version 1.10.0, together with the following changes.

Version 1.10.0 is the final release of the 1.x line, which will not receive further updates. Although version 2.0.0 is still in pre-release, it is the version that the EFX Toolkit and our production deployments use. The final release of version 2.0.0 will be published together with the final release of the eForms SDK 2.0.0.

The library now requires Java 21 or later.

The alias of fields and nodes has been removed, as EFX 2 no longer uses aliases. `SdkFieldV2` and `SdkNodeV2` no longer provide `getAlias()`, and their constructors no longer take an alias parameter. Applications that call these constructors or this method must be adapted. JSON that is deserialised directly into these classes must no longer contain an `alias` property, as it is now rejected.

## Download

You can download the latest eForms Core library from Maven Central.

[![Maven Central](https://img.shields.io/maven-central/v/eu.europa.ted.eforms/eforms-core-java?label=Download%20&style=flat-square)](https://central.sonatype.com/artifact/eu.europa.ted.eforms/eforms-core-java)
