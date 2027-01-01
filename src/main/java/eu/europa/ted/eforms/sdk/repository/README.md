# Reading SDK files

Use [`SdkRepositoryFactory`](SdkRepositoryFactory.java) to load [SDK entities](../entity/) for a given SDK version.

| Repository | What it provides |
|---|---|
| [`SdkFieldRepository`](SdkFieldRepository.java) | Fields and their parent nodes |
| [`SdkNodeRepository`](SdkNodeRepository.java) | Nodes in the notice structure |
| [`SdkCodelistRepository`](SdkCodelistRepository.java) | Codelists and their codes |
| [`SdkNoticeTypeRepository`](SdkNoticeTypeRepository.java) | Notice subtypes |
| [`SdkDataTypeRepository`](SdkDataTypeRepository.java) | Field data types |
| [`SdkBusinessEntityRepository`](SdkBusinessEntityRepository.java) | Business entity declarations and the Notice composition in SDK 2 |

## Business entities and their properties

Load the nodes, fields and business entities for the same SDK version. Here `version` is an `SdkVersion` and `sdkRoot` is the `Path` to the folder containing one directory per SDK version.

```java
var nodes = SdkRepositoryFactory.getSdkNodeRepository(version, sdkRoot);
var fields = SdkRepositoryFactory.getSdkFieldRepository(version, sdkRoot, nodes);
var repository = SdkRepositoryFactory.getSdkBusinessEntityRepository(version, sdkRoot, fields, nodes);
```

If you have the folder of a single SDK, use `getSdkBusinessEntityRepositoryFromFolder`. If you already have the JSON, pass the hierarchy, properties and composition as three `JsonNode` arguments to `getSdkBusinessEntityRepositoryFromJson`. Both methods also take the SDK version and the field and node repositories.

`getBusinessEntities()` gives the business entities and their property declarations. `getNotice()` returns the same entity as `getBusinessEntities().get("Notice")`. Use `getNoticeComposition()` to list the top-level properties in the published composition or `getNoticeProperty(...)` to follow a path.

```java
var address = repository.getBusinessEntities().get("Address");
var town = address.getProperty("town");  // No field until we know which address.
var businessTown = (SdkBusinessEntityProperty.Primitive) repository.getNoticeProperty("businessParty", "address", "town");
var uboTown = (SdkBusinessEntityProperty.Primitive) repository.getNoticeProperty("ubos", "address", "town");
```

Here `businessTown.getField()` returns the SDK field `BT-513-Business`, while `uboTown.getField()` returns `BT-513-UBO`. A missing field or node binding gives `null`. If an explicit identifier is absent from the corresponding repository, loading fails.

If a declaration is absent from the composition it remains accessible on the business entity. Use `getPropertiesForField(fieldId)` and `getPropertiesForNode(nodeId)` to find every property with a given binding. The Notice root node is available through `getNotice().getNode()`.

### The three forms of composition

In **structural composition**, one business entity contains another. The address and its town in the example above are part of the same branch of the Notice.

In **referential composition**, a lot result refers to a lot. Given `var reference = (SdkBusinessEntityProperty.ReferencedEntity) lotResult.getProperty("lotReference")`, `reference.getReferenceField()` gives the field storing the identifier and `reference.getNode()` gives the lot node. Searching by either ID finds the same property. Use `repository.getTargetIdentifierField(reference.getEntityType().getId())` to find the field to compare on each lot.

In **polymorphic composition**, a buyer is an organisation acting in the buyer role. The buyer's `_self_` property is an `SdkBusinessEntityProperty.ReferencedSupertype`. Its reference field holds the identifier of the organisation. `getTargetIdentifierField("Buyer")` gives this local field. To follow the reference to `BuyerOrganisation`, `getTargetIdentifierField("BuyerOrganisation")` gives the identifier field inherited from `Organisation`.

The published `_lookup_…_` entries supply target nodes. Their names are available in the JSON records. The repository exposes one property per reference.

### Published metadata

`getInstanceIdentifier()` returns the identifier declared on the business entity. A missing declaration returns `null`. For a primitive property, `getDataType()` returns the bound field's type when available and falls back to the declaration. `getDeclaredDataType()` always reads the declaration.

Each property declaration must identify the owning entity and the property name. For a structural property, the declaration determines the child type. For a reference, `getEntityType()` gives the target of the lookup and `getDeclaredEntityType()` gives the type in the declaration, if any.

For applications that inspect the published metadata before resolution, the [JSON records](../json/businessentity/) preserve list order, duplicate declarations and the types reported in the files. They ignore unknown keys. Read the original JSON if you need those keys.
