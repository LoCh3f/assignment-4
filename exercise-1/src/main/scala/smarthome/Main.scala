package smarthome

import com.typesafe.config.ConfigFactory
import org.apache.pekko.actor.typed.{ActorSystem, Behavior, SupervisorStrategy}
import org.apache.pekko.actor.typed.scaladsl.Behaviors

import scala.concurrent.Await
import scala.concurrent.duration.{Duration, DurationLong}
import scala.io.StdIn

object Main:
  def main(args: Array[String]): Unit =
    args.toList match
      case List("keypad")     => runNode(2551, DeviceConsole.keypad, interactive = true)
      case List("controller") => runNode(2552, controller, interactive = false)
      case List("sensors")    => runNode(2553, DeviceConsole.sensors, interactive = true)
      case _ =>
        System.err.println("Usage: run <keypad|controller|sensors>")
        sys.exit(1)

  private def controller: Behavior[DeviceConsole.Command] = Behaviors.setup { context =>
    val config = context.system.settings.config.getConfig("alarm")
    val behavior = AlarmController(
      config.getString("pin"),
      config.getDuration("exit-delay").toNanos.nanos,
      config.getDuration("entry-delay").toNanos.nanos
    )
    context.spawn(Behaviors.supervise(behavior).onFailure[Exception](SupervisorStrategy.restart), "controller")
    Behaviors.ignore
  }

  private def runNode(port: Int, behavior: Behavior[DeviceConsole.Command], interactive: Boolean): Unit =
    val nodeConfig = ConfigFactory.parseString(s"pekko.remote.artery.canonical.port = $port")
    val config = ConfigFactory.load(nodeConfig.withFallback(ConfigFactory.defaultApplication()))
    val system = ActorSystem(behavior, "SmartHomeAlarm", config)

    if interactive then
      try
        Iterator.continually(StdIn.readLine()).takeWhile(_ != null).foreach { line =>
          system ! DeviceConsole.Input(line.trim)
        }
      finally system.terminate()

    Await.ready(system.whenTerminated, Duration.Inf)
