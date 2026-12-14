import sbt.*

object Dependencies {
  private val circeVersion = "0.14.17"
  private val bouncyCastleVersion = "1.87"

  lazy val bcpkix = "org.bouncycastle" % "bcpkix-jdk18on" % bouncyCastleVersion
  lazy val bcprov = "org.bouncycastle" % "bcprov-jdk18on" % bouncyCastleVersion
  lazy val bcutil = "org.bouncycastle" % "bcutil-jdk18on" % bouncyCastleVersion

  lazy val catsEffect = "org.typelevel" %% "cats-effect" % "3.7.1"
  lazy val awsS3 = "software.amazon.awssdk" % "s3" % "2.54.12"
  lazy val circeCore = "io.circe" %% "circe-core" % circeVersion
  lazy val circeGeneric = "io.circe" %% "circe-generic" % circeVersion
  lazy val circeParser = "io.circe" %% "circe-parser" % circeVersion

  lazy val generatedGraphql = "uk.gov.nationalarchives" %% "tdr-generated-graphql" % "0.0.501"
  lazy val graphqlClient = "uk.gov.nationalarchives" %% "tdr-graphql-client" % "0.0.309"

  lazy val scalaTest = "org.scalatest" %% "scalatest" % "3.2.20"
  lazy val mockito = "org.mockito" %% "mockito-scala" % "2.2.4"

  lazy val tdrAuthUtils = "uk.gov.nationalarchives" %% "tdr-auth-utils" % "0.0.311"
}
