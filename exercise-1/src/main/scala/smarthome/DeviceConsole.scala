package smarthome

import org.apache.pekko.actor.typed.{ActorRef, Behavior}
import org.apache.pekko.actor.typed.receptionist.Receptionist
import org.apache.pekko.actor.typed.scaladsl.{ActorContext, Behaviors}

object DeviceConsole:
  sealed trait Command
  final case class Input(line: String) extends Command
  private final case class ControllerListing(listing: Receptionist.Listing) extends Command

  def keypad: Behavior[Command] = Behaviors.setup { context =>
    val replies = context.spawn(Behaviors.receiveMessage[AlarmController.PinResult] { result =>
      val outcome = if result.accepted then "accepted" else "rejected"
      println(s"PIN $outcome. Alarm state: ${result.state}")
      Behaviors.same
    }, "pin-replies")

    console(context, "Enter a numeric PIN.") { (line, controller) =>
      if line.matches("[0-9]+") then controller ! AlarmController.EnterPin(line, replies)
      else println("Enter a numeric PIN.")
    }
  }

  def sensors: Behavior[Command] = Behaviors.setup { context =>
    val motion = context.spawn(sensor("motion-1", "motion"), "motion-1")
    val door = context.spawn(sensor("door-1", "door/window"), "door-1")

    console(context, "Type motion or door to trigger a sensor.") { (line, controller) =>
      line match
        case "motion" => motion ! controller
        case "door"   => door ! controller
        case _        => println("Type motion or door.")
    }
  }

  private def sensor(sensorId: String, kind: String): Behavior[ActorRef[AlarmController.Command]] =
    Behaviors.receiveMessage { controller =>
      controller ! AlarmController.SensorTriggered(sensorId, kind)
      Behaviors.same
    }

  private def console(context: ActorContext[Command], prompt: String)(
      sendInput: (String, ActorRef[AlarmController.Command]) => Unit
  ): Behavior[Command] =
    val updates = context.messageAdapter[Receptionist.Listing](ControllerListing.apply)
    context.system.receptionist ! Receptionist.Subscribe(AlarmController.Service, updates)
    println(s"Waiting for the alarm controller. $prompt")

    def running(controller: Option[ActorRef[AlarmController.Command]]): Behavior[Command] =
      Behaviors.receiveMessage {
        case ControllerListing(listing) =>
          val available = listing.serviceInstances(AlarmController.Service).toList match
            case List(ref) => Some(ref)
            case _         => None

          if controller != available then
            if available.isDefined then println(s"Controller ready. $prompt")
            else println("Controller unavailable.")

          running(available)

        case Input(line) =>
          controller match
            case Some(ref) => sendInput(line, ref)
            case None      => println("Controller unavailable. Try again when it is ready.")
          Behaviors.same
      }

    running(None)
