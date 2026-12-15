# TDR Common Utils

Common libraries and shared code used across [Transfer Digital Records (TDR)](https://github.com/nationalarchives) services.

## Overview

This is a multi-module [sbt](https://www.scala-sbt.org/) project written in Scala 2.13. It provides reusable utilities that are published to Maven Central under the `uk.gov.nationalarchives` organisation for consumption by other TDR services.

## Modules

| Module | Artifact | Description                                                              |
|---|---|--------------------------------------------------------------------------|
| [authorisation](#authorisation) | `tdr-authorisation` | Authorisation logic for TDR transfers                                    |
| [objectkeycontext](#object-key-context) | `tdr-object-key-context` | S3 object key parsing and context extraction                             |
| [serviceinputs](#service-inputs) | `tdr-service-inputs` | Input models for triggering TDR services                                 |
| [statuses](#statuses) | `tdr-statuses` | Status type and value definitions for TDR workflows                      |
| [statecontrol](#state-control) | `tdr-state-control` | Business logic for checking whether a consignment's state can be changed | 
| [backendchecksutils](#backend-checks-utils) | `tdr-backend-checks-utils` | Shared input models and S3 helpers for backend checks |

### Authorisation

Provides a generic `Authorisation` trait and a concrete `ConsignmentAuthorisation` implementation that checks whether a user has access to a given consignment via the TDR GraphQL API.

**Key types:**

- `Authorisation[T]` — trait defining `hasAccess(input: T): IO[AuthorisationResult]`
- `ConsignmentAuthorisation` — checks consignment access using the TDR GraphQL client
- `AuthorisationResult` — sealed trait with `Allow` / `Deny` case objects

**Dependencies:** Cats Effect, TDR GraphQL Client, TDR Auth Utils

### Object Key Context

Parses AWS S3 object keys into structured context objects. Supports two key formats:

- **Default key:** `{consignmentId}/{object}`
- **Upload bucket key:** `{userId}/{assetSource}/{consignmentId}/{objectCategory}/{object}`
- **Export bucket keys:** `{asset id}.metadata`; or `{asset id}/{object}`

**Key types:**

- `ObjectKeyContext` — case class containing parsed key fields (`userId`, `transferId`, `assetSource`, `category`, `objectType`, `objectName`, `assetId`, `fileId`)
- `ObjectTypes` — `Csv`, `Error`, `Metadata`, `Record`
- `ObjectCategories` — `DryRunMetadata`, `Metadata`, `Records`
- `AssetSources` — `Droid`, `HardDrive`, `NetworkDrive`, `SharePoint`

### Service Inputs

Defines case classes for inputs used to trigger TDR backend services (e.g. Step Functions), with [Circe](https://circe.github.io/circe/) JSON encoders.

**Key types:**

- `BackendChecksInput` — triggers backend file checks (`consignmentId`, `s3SourceBucketPrefix`)
- `ExportInput` — triggers export (`consignmentId`)
- `MetadataValidationInput` — triggers metadata validation (`consignmentId`, `fileName`)

**Dependencies:** Circe Core, Circe Generic

### Statuses

Defines the status types and values used throughout the TDR workflow.

**Status types:** `Antivirus`, `ChecksumMatch`, `ClientChecks`, `ClientChecksum`, `ClientFilePath`, `ConfirmTransfer`, `DraftMetadata`, `DraftMetadataUpload`, `Export`, `FFID`, `MetadataReview`, `Redaction`, `Series`, `ServerAntivirus`, `ServerChecksum`, `ServerFFID`, `ServerRedaction`, `TransferAgreement`, `Upload`

**Status values:** `AmbiguousOriginalFile`, `Completed`, `CompletedWithIssues`, `DuplicateFileName`, `Failed`, `InProgress`, `Mismatch`, `MultipleFormats`, `NoOriginalFile`, `NonJudgmentFormat`, `Success`, `VirusDetected`, `ZeroByteFile`

Unrecognised strings are wrapped in `CustomValue(reason)` to support dynamic values (e.g. disallowed PUID reasons from the [da-metadata-schema](https://github.com/nationalarchives/da-metadata-schema) repository).

**Status scopes:** `File`, `Consignment`

**Status actions:** `UserFixable`, `TNASupport`

The `StatusActions` object maps a `(StatusType, StatusValue)` pair to an optional `StatusAction` containing the action type and a message key for use with `message.properties`:

```scala
import uk.gov.nationalarchives.tdr.common.utils.statuses.StatusActions._
import uk.gov.nationalarchives.tdr.common.utils.statuses.StatusTypes._
import uk.gov.nationalarchives.tdr.common.utils.statuses.StatusValues._

action(FFIDType, ZeroByteFileValue) returns  Some(StatusAction(UserFixable, "ffid.zeroByteFile"))

// CustomValue reason could come from the disallowed PUIDs "reason" field in da-metadata-schema
action(FFIDType, CustomValue("PasswordProtected")) returns  Some(StatusAction(UserFixable, "ffid.passwordProtected"))

action(FFIDType, SuccessValue) returns None (not a failure)
```

Returns `None` for non-failure statuses (Success, Completed, InProgress) and `Some(StatusAction(actionType, messageKey))` for failures.

**Metadata review statuses:** `Requested`, `Rejected`, `Approved`, `Transferred`

The `MetadataReviewStatus` object provides a dedicated enum for metadata review workflow states:

```scala
import uk.gov.nationalarchives.tdr.common.utils.statuses.MetadataReviewStatus

MetadataReviewStatus.Requested.value  // "Requested"
MetadataReviewStatus.Rejected.value   // "Rejected"
MetadataReviewStatus.Approved.value   // "Approved"
MetadataReviewStatus.Transferred.value  // "Transferred"

// Parse from a string:
MetadataReviewStatus.MetadataReviewStatus("Approved")
```

**Metadata review log actions:** `Submission`, `Rejection`, `Approval`, `Confirmation`

The `MetadataReviewLogAction` object provides an enum for metadata review log actions. Each action has a `reviewStatus` field that links it to the corresponding `MetadataReviewStatus`:

| Action | `reviewStatus` |
|---|---|
| `Submission` | `MetadataReviewStatus.Requested` |
| `Rejection` | `MetadataReviewStatus.Rejected` |
| `Approval` | `MetadataReviewStatus.Approved` |
| `Confirmation` | `MetadataReviewStatus.Transferred` |

```scala
import uk.gov.nationalarchives.tdr.common.utils.statuses.MetadataReviewLogAction

val action = MetadataReviewLogAction.MetadataReviewLogAction("Submission")
action.value                // "Submission"
action.reviewStatus         // MetadataReviewStatus.Requested
action.reviewStatus.value   // "Requested"
```

### State Control

Contains business logic on whether the state of a consignment can be changed to a given new state.

### Backend Checks Utils

The TDR backend checks run in a step function.

There is a size limit of 256Kb for messages passed between steps and for large consignments, the message size is more than this.

To solve this, each step reads its input from S3 and once it has carried out its step, writes the new output to S3 again.

AWS recommends this approach for [passing large messages](https://docs.aws.amazon.com/step-functions/latest/dg/avoid-exec-failures.html).

The input JSON is the same for each lambda in the backend checks so this project contains all the shared case classes.

There are also two helper methods to read the input from S3 and write the output back to S3.

## Prerequisites

- **Java** 11+
- **sbt** 1.11.7+ (defined in `project/build.properties`)

## Getting Started

### Build

```bash
sbt compile
```

### Test

```bash
sbt test
```

### Publish Snapshot Locally

To create a snapshot version locally for use with local development:

```bash
sbt publishLocal
```

The snapshot version can then be imported into local development environments.

## Using the Libraries

Add the relevant module as a dependency in your `build.sbt`:

```scala
libraryDependencies += "uk.gov.nationalarchives" %% "tdr-authorisation"          % "<version>"
libraryDependencies += "uk.gov.nationalarchives" %% "tdr-object-key-context"     % "<version>"
libraryDependencies += "uk.gov.nationalarchives" %% "tdr-service-inputs"         % "<version>"
libraryDependencies += "uk.gov.nationalarchives" %% "tdr-statuses"               % "<version>"
libraryDependencies += "uk.gov.nationalarchives" %% "tdr-state-control"          % "<version>"
libraryDependencies += "uk.gov.nationalarchives" %% "tdr-backend-checks-utils"   % "<version>"
```

Backend checks utils has its own version, independent of the other modules. For local development, run `sbt backendChecksUtils/publishLocal` and use the version in `backendchecksutils/version.sbt`.

## Release Process

Releases of the shared-version modules are automated via GitHub Actions. When a pull request is merged to `main`, the pipeline will:

1. Check for snapshot dependencies
2. Clean and run tests
3. Set and commit the release version
4. Tag the release
5. Publish signed artefacts
6. Release to Maven Central via Sonatype
7. Set and commit the next snapshot version
8. Push changes

Backend checks utils is excluded from that publication. To release it independently, run the **TDR Deploy Common Utils** workflow on `main` and select `backendChecksUtils`. It publishes only that module, uses a module-specific Git tag, and creates a version-bump pull request. Its release and next snapshot versions are managed in `backendchecksutils/version.sbt`. The default `root` selection releases the other modules.

## License

This project is licensed under the [MIT License](LICENSE).
