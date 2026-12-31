import java.util.ArrayList;

// Everything a player is allowed to know on their turn
public class Spot {
    private Card[] hand;
    private ArrayList<Card> board;
    private int[] acts;        // one per opponent still in
    private int pot;
    private int toCall;
    private int myBet;         // already put in this round
    private int highBet;
    private int stack;
    private int minRaise;      // smallest total you can raise to
    private int bigBlind;
    private boolean canRaise;

    public Spot(Card[] hand, ArrayList<Card> board, int[] acts) {
        this.hand = hand;
        this.board = board;
        this.acts = acts;
        canRaise = true;
    }

    public void setChips(int pot, int toCall, int stack, int bigBlind) {
        this.pot = pot;
        this.toCall = toCall;
        this.stack = stack;
        this.bigBlind = bigBlind;
    }

    public void setBets(int myBet, int highBet, int minRaise, boolean canRaise) {
        this.myBet = myBet;
        this.highBet = highBet;
        this.minRaise = minRaise;
        this.canRaise = canRaise;
    }

    public Card[] getHand() { return hand; }
    public ArrayList<Card> getBoard() { return board; }
    public int[] getActs() { return acts; }
    public int getPot() { return pot; }
    public int getToCall() { return toCall; }
    public int getMyBet() { return myBet; }
    public int getHighBet() { return highBet; }
    public int getStack() { return stack; }
    public int getMinRaise() { return minRaise; }
    public int getBigBlind() { return bigBlind; }
    public boolean getCanRaise() { return canRaise; }
}
