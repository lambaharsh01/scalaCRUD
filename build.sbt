name := "mongo-crud"

version := "1.0"

scalaVersion := "2.13.12"

libraryDependencies ++= Seq(
  "org.mongodb.scala" %% "mongo-scala-driver" % "4.11.0"
)

Compile / mainClass := Some("crud.Main")

fork := true
