# Exercise 2 · Distributed Tic-Tac-Toe

From `exercise-2`, compile with JDK 21.

```sh
javac -d out src/ttt/*.java
```

Run the server and each player in a separate terminal, from the same directory.

| Terminal | Command |
| --- | --- |
| Server | `java -Djava.rmi.server.hostname=127.0.0.1 -cp out ttt.Server` |
| Player X | `java -cp out ttt.Client create demo` |
| Player O | `java -cp out ttt.Client join demo` |

X starts once O joins. Enter the number displayed in a free cell when it is your turn. The board refreshes automatically while you wait. Use a different game name to play again on the same server.

For separate machines on the same network, set `java.rmi.server.hostname` to the server's reachable address and add that address after the game name in each client command. The server defaults to port `1099`. To change it, pass the port after `ttt.Server` and after the host in both client commands.
