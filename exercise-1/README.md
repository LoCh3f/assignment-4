# Exercise 1 · Distributed Smart Home Alarm

Run the app with JDK 21 and sbt. In three terminals, change into `exercise-1` and start the keypad first. It is the cluster's seed node.

| Terminal | Command | Port |
| --- | --- | --- |
| Keypad | `sbt "run keypad"` | 2551 |
| Controller | `sbt "run controller"` | 2552 |
| Sensors | `sbt "run sensors"` | 2553 |

Wait for `Controller ready` in the keypad and sensor terminals. The controller prints state changes and simulates the siren with `Siren on` and `Siren off` messages.

## Try the alarm

1. Enter `1234` on the keypad to clear `Recovery` and reach `Disarmed`.
2. Enter `1234` again to arm the alarm. Wait for `Armed` in the controller terminal.
3. Type `motion` or `door` in the sensor terminal. Either starts `EntryDelay`.
4. Enter `1234` before the entry delay ends to disarm. To try the siren, repeat the arming sequence and let the entry delay expire. Enter `1234` to turn the siren off.
5. To try recovery, stop and restart the controller while keeping the other two nodes running. Wait for `Controller ready` again. In `Recovery`, sensor events are logged and an incorrect PIN leaves the controller in `Recovery`. Enter `1234` to return to `Disarmed`.

The demo PIN, 20-second exit delay, and 10-second entry delay are configured in [application.conf](src/main/resources/application.conf).
