scalaVersion := "3.7.4"

name := "smart-home-alarm"

val pekkoVersion = "1.5.0"

libraryDependencies ++= Seq(
  "org.apache.pekko" %% "pekko-cluster-typed" % pekkoVersion,
  "org.apache.pekko" %% "pekko-serialization-jackson" % pekkoVersion,
  "ch.qos.logback" % "logback-classic" % "1.5.34"
)

Compile / run / fork := true
Compile / run / connectInput := true
