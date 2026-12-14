import graphql.codegen.GetConsignmentStatus.getConsignmentStatus.GetConsignment.ConsignmentStatuses
import org.scalatest.matchers.should.Matchers.convertToAnyShouldWrapper
import org.scalatest.prop.{TableDrivenPropertyChecks, TableFor4}
import uk.gov.nationalarchives.tdr.common.utils.statecontrol._
import uk.gov.nationalarchives.tdr.common.utils.statuses.StatusTypes._
import uk.gov.nationalarchives.tdr.common.utils.statuses.StatusValues._

import java.util.UUID

class AssetProcessingStateSpec extends BaseTestSpec with TableDrivenPropertyChecks {
  override val statusType: StatusType = AssetProcessingType

  private def setCurrentState(
      uploadStatus: Option[StatusValue] = Some(InProgressValue),
      clientChecksStatus: Option[StatusValue] = Some(InProgressValue),
      exportStatus: Option[StatusValue] = None,
      assetProcessingStatus: Option[StatusValue] = None
  ): List[ConsignmentStatuses] = {
    val upload = if (uploadStatus.nonEmpty) {
      Some(ConsignmentStatuses(UUID.randomUUID(), consignmentId, UploadType.id, uploadStatus.get.value, someDateTime, None))
    } else None

    val clientChecks = if (clientChecksStatus.nonEmpty) {
      Some(ConsignmentStatuses(UUID.randomUUID(), consignmentId, ClientChecksType.id, clientChecksStatus.get.value, someDateTime, None))
    } else None

    val export = if (exportStatus.nonEmpty) {
      Some(ConsignmentStatuses(UUID.randomUUID(), consignmentId, ExportType.id, exportStatus.get.value, someDateTime, None))
    } else None

    val assetProcessing = if (assetProcessingStatus.nonEmpty) {
      Some(ConsignmentStatuses(UUID.randomUUID(), consignmentId, AssetProcessingType.id, assetProcessingStatus.get.value, someDateTime, None))
    } else None

    List(upload, clientChecks, export, assetProcessing).flatten
  }

  private def expectedErrorMessage(value: StatusValue) = s"AssetProcessing state change ${value.value} for $consignmentId not allowed"

  private val assetProcessingStatusInputs: TableFor4[StatusValue, List[ConsignmentStatuses], String, Either[StateChangeException, ValidStateChange]] = Table(
    ("stateChangeValue", "currentStatuses", "currentStateDescription", "expectedResult"),
    (InProgressValue, setCurrentState(), "state correct", Right(ValidStateChange())),
    (InProgressValue, setCurrentState(uploadStatus = None), "no upload status",
      Left(StateChangeException(expectedErrorMessage(InProgressValue)))),
    (InProgressValue, setCurrentState(clientChecksStatus = None), "no client checks status",
      Left(StateChangeException(expectedErrorMessage(InProgressValue)))),
    (InProgressValue, setCurrentState(uploadStatus = None, clientChecksStatus = None), "no upload or client checks statuses",
      Left(StateChangeException(expectedErrorMessage(InProgressValue)))),
    (InProgressValue, setCurrentState(exportStatus = Some(InProgressValue)), "export status present",
      Left(StateChangeException(expectedErrorMessage(InProgressValue)))),
    (InProgressValue, setCurrentState(assetProcessingStatus = Some(InProgressValue)), "asset processing status present",
      Left(StateChangeException(expectedErrorMessage(InProgressValue)))),
    (InProgressValue,
      setCurrentState(assetProcessingStatus = Some(InProgressValue), exportStatus = Some(InProgressValue)),
      "asset processing and export statuses present", Left(StateChangeException(expectedErrorMessage(InProgressValue)))),
    (CompletedValue, setCurrentState(assetProcessingStatus = Some(InProgressValue)), "state correct", Right(ValidStateChange())),
    (CompletedValue, setCurrentState(), "no asset processing status",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedValue, setCurrentState(assetProcessingStatus = Some(CompletedValue)), "asset processing status not in progress",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedValue, setCurrentState(uploadStatus = None, assetProcessingStatus = Some(InProgressValue)), "no upload status and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedValue, setCurrentState(uploadStatus = Some(CompletedValue), assetProcessingStatus = Some(InProgressValue)), "upload status completed and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedValue, setCurrentState(uploadStatus = Some(CompletedWithIssuesValue), assetProcessingStatus = Some(InProgressValue)), "upload status completed with issues and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedValue, setCurrentState(uploadStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "upload status failed and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedValue, setCurrentState(exportStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "export status present and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedValue)))),
    (CompletedWithIssuesValue, setCurrentState(assetProcessingStatus = Some(InProgressValue)), "state correct", Right(ValidStateChange())),
    (CompletedWithIssuesValue, setCurrentState(assetProcessingStatus = Some(CompletedValue)), "asset processing status not in progress",
      Left(StateChangeException(expectedErrorMessage(CompletedWithIssuesValue)))),
    (CompletedWithIssuesValue, setCurrentState(uploadStatus = None, assetProcessingStatus = Some(InProgressValue)), "no upload status and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedWithIssuesValue)))),
    (CompletedWithIssuesValue, setCurrentState(uploadStatus = Some(CompletedValue), assetProcessingStatus = Some(InProgressValue)), "upload status completed and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedWithIssuesValue)))),
    (CompletedWithIssuesValue, setCurrentState(uploadStatus = Some(CompletedWithIssuesValue), assetProcessingStatus = Some(InProgressValue)), "upload status completed with issues and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedWithIssuesValue)))),
    (CompletedWithIssuesValue, setCurrentState(uploadStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "upload status failed and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedWithIssuesValue)))),
    (CompletedWithIssuesValue, setCurrentState(exportStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "export status present and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(CompletedWithIssuesValue)))),
    (FailedValue, setCurrentState(assetProcessingStatus = Some(InProgressValue)), "state correct", Right(ValidStateChange())),
    (FailedValue, setCurrentState(assetProcessingStatus = Some(FailedValue)), "asset processing status not in progress",
      Left(StateChangeException(expectedErrorMessage(FailedValue)))),
    (FailedValue, setCurrentState(uploadStatus = None, assetProcessingStatus = Some(InProgressValue)), "no upload status and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(FailedValue)))),
    (FailedValue, setCurrentState(uploadStatus = Some(CompletedValue), assetProcessingStatus = Some(InProgressValue)), "upload status completed and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(FailedValue)))),
    (FailedValue, setCurrentState(uploadStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "upload status completed with issues and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(FailedValue)))),
    (FailedValue, setCurrentState(uploadStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "upload status failed and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(FailedValue)))),
    (FailedValue, setCurrentState(exportStatus = Some(FailedValue), assetProcessingStatus = Some(InProgressValue)), "export status present and asset processing state correct",
      Left(StateChangeException(expectedErrorMessage(FailedValue)))),
  )

  forAll(assetProcessingStatusInputs) {
    (stateChangeValue, currentStatuses, currentStateDescription, expectedResult) =>
    {
      s"for state change: ${stateChangeValue.value} with current state of: $currentStateDescription" should s"return $expectedResult" in {
        val checker = TransferState.apply(statusType)
        println(currentStatuses)
        val result = checker.checkStateChange(stateChangeValue, CurrentState(consignmentId, currentStatuses))
        result shouldBe expectedResult
      }
    }
  }
}
