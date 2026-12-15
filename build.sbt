import Dependencies.*
import sbt.uri
import sbtrelease.ReleaseStateTransformations.*

def releaseSteps(publishSteps: Seq[ReleaseStep]): Seq[ReleaseStep] =
  Seq[ReleaseStep](
    checkSnapshotDependencies,
    inquireVersions,
    runClean,
    runTest,
    setReleaseVersion,
    commitReleaseVersion,
    tagRelease
  ) ++ publishSteps ++ Seq[ReleaseStep](
    releaseStepCommand("sonaRelease"),
    setNextVersion,
    commitNextVersion,
    pushChanges
  )

lazy val commonSettings = Seq(
  libraryDependencies ++= Seq(
    scalaTest % Test,
    mockito % Test,
  ),
  dependencyOverrides ++= Seq(
    bcpkix,
    bcprov,
    bcutil,
  ),
  scalaVersion := "2.13.18",
  version := version.value,
  organization := "uk.gov.nationalarchives",

  scmInfo := Some(
    ScmInfo(
      uri("https://github.com/nationalarchives/tdr-common-utils"),
      "git@github.com:nationalarchives/tdr-common-utils"
    )
  ),
  developers := List(
    Developer(
      id = "tna-da-bot",
      name = "TNA Digital Archiving",
      email = "181243999+tna-da-bot@users.noreply.github.com",
      url = uri("https://github.com/nationalarchives/tdr-common-utils")
    )
  ),

  licenses := List(sbt.librarymanagement.License.MIT),
  homepage := Some(uri("https://github.com/nationalarchives/tdr-common-utils")),

  useGpgPinentry := true,
  publishTo := {
    val centralSnapshots = "https://central.sonatype.com/repository/maven-snapshots/"
    if (isSnapshot.value) Some("central-snapshots" at centralSnapshots)
    else localStaging.value
  },
  publishMavenStyle := true,

  releaseProcess := releaseSteps(Seq(releaseStepCommand("publishSigned")))
)

lazy val authorisation = (project in file("authorisation"))
  .settings(commonSettings).settings(
    name := "tdr-authorisation",
    description := "A project containing authorisation logic to TDR transfers",
    libraryDependencies ++= Seq(
      catsEffect,
      generatedGraphql,
      graphqlClient,
      tdrAuthUtils
    )
  )

lazy val objectKeyContext = (project in file("objectkeycontext"))
  .settings(commonSettings).settings(
    name := "tdr-object-key-context",
    description := "A project contain TDR object context",
    libraryDependencies ++= Seq()
  )

lazy val serviceInputs = (project in file("serviceinputs"))
  .settings(commonSettings).settings(
    name := "tdr-service-inputs",
    description := "A project containing inputs to trigger TDR services",
    libraryDependencies ++= Seq(
      circeCore,
      circeGeneric
    )
  )

lazy val statuses = (project in file("statuses"))
  .settings(commonSettings).settings(
    name := "tdr-statuses",
    description := "A project containing TDR statuses",
    libraryDependencies ++= Seq()
  )

lazy val stateControl = (project in file("statecontrol"))
  .dependsOn(statuses % "test->test;compile->compile")
  .settings(commonSettings).settings(
    name := "tdr-state-control",
    description := "A project to check TDR transfer state",
    libraryDependencies ++= Seq(
      generatedGraphql,
      tdrAuthUtils
    )
  )

lazy val backendChecksUtils = (project in file("backendchecksutils"))
  .settings(commonSettings).settings(
    name := "tdr-backend-checks-utils",
    description := "Utility classes and methods to support backend check processing for TDR",
    releaseUseGlobalVersion := false,
    releaseTagName := s"tdr-backend-checks-utils-v${version.value}",
    libraryDependencies ++= Seq(
      awsS3,
      circeCore,
      circeGeneric,
      circeParser
    )
  )

lazy val root = (project in file("."))
  .settings(commonSettings)
  .settings(
    name := "tdr-common-utils",
    publish / skip := true,
    releaseProcess := releaseSteps(Seq(
      releaseStepCommand("authorisation/publishSigned"),
      releaseStepCommand("objectKeyContext/publishSigned"),
      releaseStepCommand("serviceInputs/publishSigned"),
      releaseStepCommand("statuses/publishSigned"),
      releaseStepCommand("stateControl/publishSigned")
    ))
  ).aggregate(authorisation, objectKeyContext, serviceInputs, statuses, stateControl, backendChecksUtils)
