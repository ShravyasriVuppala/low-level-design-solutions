class TicTacToe {

    private final char[][] board;
    private final int size;

    private final char player1;
    private final char player2;
    private char currentPlayer;

    TicTacToe(int size, char player1, char player2) {
        this.size = size;
        this.board = new char[size][size];
        this.player1 = player1;
        this.player2 = player2;
        this.currentPlayer = player1;
    }

    boolean makeMove(int row, int col) {

        // Validate position
        if (row < 0 || row >= size || col < 0 || col >= size) {
            return false;
        }

        // Cell already occupied
        if (board[row][col] != '\0') {
            return false;
        }

        // Make the move
        board[row][col] = currentPlayer;

        if (checkWin(row, col, currentPlayer)) {
            System.out.println(currentPlayer + " wins!");
            return true;
        }

        // Switch player
        currentPlayer =
                currentPlayer == player1 ? player2 : player1;

        return true;
    }

    boolean checkWin(int row, int col, char player) {

        // Check row
        boolean win = true;

        for (int c = 0; c < size; c++) {
            if (board[row][c] != player) {
                win = false;
                break;
            }
        }

        if (win) {
            return true;
        }

        // Check column
        win = true;

        for (int r = 0; r < size; r++) {
            if (board[r][col] != player) {
                win = false;
                break;
            }
        }

        if (win) {
            return true;
        }

        // Main diagonal
        if (row == col) {
            win = true;
            for (int i = 0; i < size; i++) {
                if (board[i][i] != player) {
                    win = false;
                    break;
                }
            }
            if (win) {
                return true;
            }
        }

        // Anti-diagonal
        if (row + col == size - 1) {
            win = true;
            for (int i = 0; i < size; i++) {
                if (board[i][size - 1 - i] != player) {
                    win = false;
                    break;
                }
            }
            if (win) {
                return true;
            }
        }

        return false;
    }
}