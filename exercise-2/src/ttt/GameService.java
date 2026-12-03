package ttt;

import java.io.Serializable;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.UUID;

public interface GameService extends Remote {
    String NAME = "TicTacToe";

    Seat createGame(String name) throws RemoteException;

    Seat joinGame(String name) throws RemoteException;

    Snapshot getState(String name) throws RemoteException;

    Snapshot play(String name, UUID player, int cell) throws RemoteException;

    record Seat(char mark, UUID token) implements Serializable {}

    record Snapshot(String board, Status status) implements Serializable {}

    enum Status {
        WAITING, X_TURN, O_TURN, X_WON, O_WON, DRAW;

        public boolean isTurn(char mark) {
            return (this == X_TURN && mark == 'X') || (this == O_TURN && mark == 'O');
        }

        public boolean isFinished() {
            return this == X_WON || this == O_WON || this == DRAW;
        }
    }
}
