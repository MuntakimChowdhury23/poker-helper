// One seat at the table
public class Player {
    private String name;
    private double loose;      // how much a bot likes to gamble
    private int stack;
    private Card[] hand = new Card[2];
    private int bet;           // put in this betting round
    private int total;         // put in this whole hand
    private int actedAt;       // high bet when they last acted, -1 = not yet
    private int act;           // 0 nothing, 1 called, 2 raised
    private boolean folded;
    private String last = "";

    public Player(String name, int stack, double loose) {
        this.name = name;
        this.stack = stack;
        this.loose = loose;
    }

    public void newHand() {
        bet = 0;
        total = 0;
        actedAt = -1;
        act = 0;
        folded = false;
        last = "";
    }

    public void newRound() {
        bet = 0;
        actedAt = -1;
        if (!folded && stack > 0) {
            last = "";
        }
    }

    // move chips from the stack into the pot
    public int pay(int amount) {
        if (amount > stack) {
            amount = stack;
        }
        stack -= amount;
        bet += amount;
        total += amount;
        return amount;
    }

    // give back part of a bet nobody could match
    public void refund(int amount) {
        stack += amount;
        bet -= amount;
        total -= amount;
    }

    public void win(int amount) {
        stack += amount;
        last = "wins $" + amount;
    }

    public void fold() {
        folded = true;
    }

    public void setCard(int i, Card c) {
        hand[i] = c;
    }

    public void setStack(int s) { stack = s; }
    public void setActedAt(int b) { actedAt = b; }
    public void setAct(int a) { act = a; }
    public void setLast(String s) { last = s; }

    public String getName() { return name; }
    public double getLoose() { return loose; }
    public int getStack() { return stack; }
    public Card[] getHand() { return hand; }
    public int getBet() { return bet; }
    public int getTotal() { return total; }
    public int getActedAt() { return actedAt; }
    public int getAct() { return act; }
    public boolean isFolded() { return folded; }
    public String getLast() { return last; }

    public String toJson(boolean showCards, boolean dealt) {
        String cards = "";
        if (showCards) {
            cards = "\"" + hand[0] + "\",\"" + hand[1] + "\"";
        }
        return "{\"name\":\"" + name + "\",\"stack\":" + stack + ",\"bet\":" + bet
                + ",\"folded\":" + folded + ",\"dealt\":" + dealt
                + ",\"last\":\"" + last + "\",\"cards\":[" + cards + "]}";
    }
}
