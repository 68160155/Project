public abstract class AbstractGame {

    protected String gameName;

    public AbstractGame(String gameName) {
        this.gameName = gameName;
    }

    public abstract void startGame();
    public abstract void resetGame();
}