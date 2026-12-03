package ttt;

import java.util.UUID;

import ttt.GameService.Seat;
import ttt.GameService.Snapshot;
import ttt.GameService.Status;

final class Game {
    private static final int[][] WINNING_LINES = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
        {0, 4, 8}, {2, 4, 6}
    };

    final Seat creator = new Seat('X', UUID.randomUUID());

    private final char[] board = ".........".toCharArray();
    private Seat opponent;
    private Status status = Status.WAITING;

    synchronized Seat join() {
        if (opponent != null) {
            throw new IllegalStateException("The game already has two players.");
        }

        opponent = new Seat('O', UUID.randomUUID());
        status = Status.X_TURN;
        return opponent;
    }

    synchronized Snapshot snapshot() {
        return new Snapshot(new String(board), status);
    }

    synchronized Snapshot play(UUID player, int cell) {
        char mark = markFor(player);
        if (status == Status.WAITING) {
            throw new IllegalStateException("The game is waiting for an opponent.");
        }
        if (status.isFinished()) {
            throw new IllegalStateException("The game has finished.");
        }
        if (!status.isTurn(mark)) {
            throw new IllegalStateException("It is not your turn.");
        }
        if (cell < 1 || cell > board.length) {
            throw new IllegalArgumentException("Choose a cell from 1 to 9.");
        }
        if (board[cell - 1] != '.') {
            throw new IllegalArgumentException("That cell is already occupied.");
        }

        board[cell - 1] = mark;
        String updatedBoard = new String(board);
        if (hasWon(mark)) {
            status = mark == 'X' ? Status.X_WON : Status.O_WON;
        } else if (updatedBoard.indexOf('.') == -1) {
            status = Status.DRAW;
        } else {
            status = mark == 'X' ? Status.O_TURN : Status.X_TURN;
        }
        return new Snapshot(updatedBoard, status);
    }

    private char markFor(UUID player) {
        if (creator.token().equals(player)) {
            return creator.mark();
        }
        if (opponent != null && opponent.token().equals(player)) {
            return opponent.mark();
        }
        throw new IllegalArgumentException("Unknown player for this game.");
    }

    private boolean hasWon(char mark) {
        for (int[] line : WINNING_LINES) {
            if (board[line[0]] == mark && board[line[1]] == mark && board[line[2]] == mark) {
                return true;
            }
        }
        return false;
    }
}
