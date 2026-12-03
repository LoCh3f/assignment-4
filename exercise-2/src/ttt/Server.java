package ttt;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class Server implements GameService {
    private static final Server SERVICE = new Server();

    private final ConcurrentMap<String, Game> games = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception {
        if (args.length > 1) {
            System.err.println("Usage: Server [port]");
            System.exit(1);
        }

        int port = args.length == 1 ? Integer.parseInt(args[0]) : Registry.REGISTRY_PORT;
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Choose a port from 1 to 65535.");
        }
        Registry registry = LocateRegistry.createRegistry(port);
        registry.bind(NAME, UnicastRemoteObject.exportObject(SERVICE, port));
        System.out.println("Tic-Tac-Toe server ready on port " + port + ".");
    }

    @Override
    public Seat createGame(String name) {
        String key = gameName(name);
        Game game = new Game();
        if (games.putIfAbsent(key, game) != null) {
            throw new IllegalArgumentException("A game with that name already exists.");
        }
        return game.creator;
    }

    @Override
    public Seat joinGame(String name) {
        return findGame(name).join();
    }

    @Override
    public Snapshot getState(String name) {
        return findGame(name).snapshot();
    }

    @Override
    public Snapshot play(String name, UUID player, int cell) {
        return findGame(name).play(player, cell);
    }

    private Game findGame(String name) {
        Game game = games.get(gameName(name));
        if (game == null) {
            throw new IllegalArgumentException("No game has that name.");
        }
        return game;
    }

    private static String gameName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Enter a game name.");
        }
        return name.strip();
    }
}
