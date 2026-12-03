package ttt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

import ttt.GameService.Seat;
import ttt.GameService.Snapshot;

public final class Client {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 2 || args.length > 4 || !(args[0].equals("create") || args[0].equals("join"))) {
            System.err.println("Usage: Client <create|join> <game name> [host] [port]");
            System.exit(1);
        }

        String name = args[1].strip();
        String host = args.length >= 3 ? args[2] : "127.0.0.1";
        try {
            int port = args.length == 4 ? Integer.parseInt(args[3]) : Registry.REGISTRY_PORT;
            GameService service = (GameService) LocateRegistry.getRegistry(host, port).lookup(GameService.NAME);
            Seat seat = args[0].equals("create") ? service.createGame(name) : service.joinGame(name);
            System.out.printf("Playing %s in %s.%n", seat.mark(), name);
            runGame(service, name, seat);
        } catch (RemoteException | NotBoundException error) {
            System.err.println("RMI error: " + error.getMessage());
            System.exit(1);
        } catch (IllegalArgumentException | IllegalStateException error) {
            System.err.println(error.getMessage());
            System.exit(1);
        }
    }

    private static void runGame(GameService service, String name, Seat seat)
            throws IOException, InterruptedException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in));
        Snapshot state = service.getState(name);
        Snapshot displayed = null;

        while (true) {
            if (!state.equals(displayed)) {
                printBoard(state);
                displayed = state;
            }
            if (state.status().isFinished()) {
                return;
            }
            if (!state.status().isTurn(seat.mark())) {
                Thread.sleep(500);
                state = service.getState(name);
                continue;
            }

            System.out.print("Choose a cell (1-9): ");
            System.out.flush();
            String line = input.readLine();
            if (line == null) {
                return;
            }
            try {
                state = service.play(name, seat.token(), Integer.parseInt(line.strip()));
            } catch (NumberFormatException error) {
                System.out.println("Enter a number from 1 to 9.");
            } catch (IllegalArgumentException | IllegalStateException error) {
                System.out.println(error.getMessage());
                state = service.getState(name);
            }
        }
    }

    private static void printBoard(Snapshot state) {
        char[] cells = state.board().toCharArray();
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == '.') {
                cells[i] = (char) ('1' + i);
            }
        }
        System.out.printf("%n %c | %c | %c%n---+---+---%n %c | %c | %c%n---+---+---%n %c | %c | %c%n",
                cells[0], cells[1], cells[2], cells[3], cells[4], cells[5], cells[6], cells[7], cells[8]);
        System.out.println(switch (state.status()) {
            case WAITING -> "Waiting for an opponent.";
            case X_TURN -> "X to move.";
            case O_TURN -> "O to move.";
            case X_WON -> "X wins.";
            case O_WON -> "O wins.";
            case DRAW -> "Draw.";
        });
    }
}
