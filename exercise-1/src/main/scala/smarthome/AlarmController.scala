package smarthome

import org.apache.pekko.actor.typed.{ActorRef, Behavior}
import org.apache.pekko.actor.typed.receptionist.{Receptionist, ServiceKey}
import org.apache.pekko.actor.typed.scaladsl.Behaviors

import scala.concurrent.duration.FiniteDuration

trait ClusterMessage

object AlarmController:
  sealed trait Command
  final case class EnterPin(pin: String, replyTo: ActorRef[PinResult]) extends Command with ClusterMessage
  final case class SensorTriggered(sensorId: String, kind: String) extends Command with ClusterMessage
  final case class PinResult(accepted: Boolean, state: String) extends ClusterMessage
  private case object DelayElapsed extends Command

  val Service: ServiceKey[Command] = ServiceKey[Command]("alarm-controller")

  private enum State:
    case Recovery, Disarmed, ExitDelay, Armed, EntryDelay, Alarm

  def apply(pin: String, exitDelay: FiniteDuration, entryDelay: FiniteDuration): Behavior[Command] =
    Behaviors.setup { context =>
      import State.*

      context.system.receptionist ! Receptionist.Register(Service, context.self)
      context.log.info("Alarm state: Recovery")

      Behaviors.withTimers { timers =>
        def transition(current: State, next: State): Behavior[Command] =
          if current == next then Behaviors.same
          else
            timers.cancel(DelayElapsed)
            next match
              case ExitDelay  => timers.startSingleTimer(DelayElapsed, exitDelay)
              case EntryDelay => timers.startSingleTimer(DelayElapsed, entryDelay)
              case Alarm      => context.log.info("Siren on")
              case _          => ()

            if current == Alarm then context.log.info("Siren off")
            context.log.info(s"Alarm state: $next")
            running(next)

        def running(state: State): Behavior[Command] = Behaviors.receiveMessage {
          case EnterPin(entered, replyTo) =>
            val accepted = entered == pin
            val next = if accepted then state match
              case Disarmed  => ExitDelay
              case ExitDelay => ExitDelay
              case _         => Disarmed
            else state

            val behavior = transition(state, next)
            replyTo ! PinResult(accepted, next.toString)
            behavior

          case SensorTriggered(sensorId, kind) =>
            context.log.info(s"Sensor $sensorId ($kind) triggered in $state")
            if state == Armed then transition(state, EntryDelay) else Behaviors.same

          case DelayElapsed =>
            state match
              case ExitDelay  => transition(state, Armed)
              case EntryDelay => transition(state, Alarm)
              case _          => Behaviors.same
        }

        running(Recovery)
      }
    }
