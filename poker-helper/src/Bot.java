import java.util.Random;

// A computer player. It only gets a Spot so it can't see other cards.
public class Bot {
    private Random rand;
    private Advisor advisor;
    private String move;
    private int amount;

    public Bot(Random r) {
        rand = r;
        advisor = new Advisor(r);
    }

    public String getMove() {
        return move;
    }

    public int getAmount() {
        return amount;
    }

    public void decide(Spot s, double loose) {
        Advice a = advisor.advise(s, 600);
        move = a.getMove();
        amount = a.getAmount();

        // change things up so the bots are not too predictable
        boolean cheap = s.getToCall() <= s.getBigBlind() * 3;
        if (move.equals("FOLD") && cheap && a.getEquity() + loose * 0.12 > a.getNeeded()) {
            move = "CALL";
        } else if (move.equals("FOLD") && s.getToCall() <= s.getBigBlind() && rand.nextDouble() < loose) {
            move = "CALL";
        } else if (move.equals("RAISE") && rand.nextDouble() < 0.4) {
            move = "CALL";
        } else if (move.equals("CHECK") && s.getCanRaise() && rand.nextDouble() < 0.08) {
            move = "RAISE";   // bluff
            amount = Math.max(s.getMinRaise(), s.getHighBet() + s.getPot() / 2);
        }
    }
}
