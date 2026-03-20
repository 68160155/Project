public class Game {
    public static void main(String[] args) {
        AbstractGame game = new Sudoku();
        game.startGame();
    }
}