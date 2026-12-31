import java.util.ArrayList;
import java.util.Random;

// Picks the move that wins the most chips on average (expected value)
public class Advisor {
    private Odds odds;

    public Advisor(Random r) {
        odds = new Odds(r);
    }

    public Advice advise(Spot s, int trials) {
        Advice a = new Advice();
        int opps = s.getActs().length;
        int call = Math.min(s.getToCall(), s.getStack());

        // against one opponent: any hand, then a strong hand
        odds.simulate(s.getHand(), s.getBoard(), new int[] {0}, Math.max(500, trials / 4));
        double any = odds.getEquity();
        odds.simulate(s.getHand(), s.getBoard(), new int[] {2}, Math.max(500, trials / 4));
        double strong = odds.getEquity();

        // against everyone: random hands, then hands that match the betting
        odds.simulate(s.getHand(), s.getBoard(), new int[opps], trials);
        double random = odds.getEquity();
        odds.simulate(s.getHand(), s.getBoard(), s.getActs(), trials);
        a.setSim(odds, random);
        double eq = odds.getEquity();

        // pot odds
        double need = 0;
        if (call > 0) {
            need = (double) call / (s.getPot() + call);
        }
        double callValue = eq * (s.getPot() + call) - call;

        // try some raise sizes and keep the best one
        int best = 0;
        double bestValue = -1000000000;
        int max = s.getMyBet() + s.getStack();
        if (s.getCanRaise() && max > s.getHighBet()) {
            int after = s.getPot() + call;
            int high = s.getHighBet();
            int[] sizes = {s.getMinRaise(), high + after / 2, high + after * 3 / 4, high + after, max};
            for (int i = 0; i < sizes.length; i++) {
                // round to half a big blind
                int step = Math.max(1, s.getBigBlind() / 2);
                int to = (sizes[i] + step / 2) / step * step;
                to = Math.max(to, s.getMinRaise());
                to = Math.min(to, max);
                // skip giant bets, this model isn't good enough for them
                if (to - s.getMyBet() > 3 * after) {
                    continue;
                }
                double value = raiseValue(s, to, any, strong);
                if (value > bestValue) {
                    bestValue = value;
                    best = to;
                }
            }
        }
        if (best == 0) {
            bestValue = 0;
        }
        a.setValues(need, callValue, bestValue);

        double fair = 1.0 / (opps + 1);   // what an average hand would get
        double other = Math.max(callValue, 0);
        if (call == 0) {
            other = eq * s.getPot();
        }

        if (best > 0 && eq > fair * 1.25 && bestValue > other * 1.05) {
            String move = "RAISE";
            if (best == max) {
                move = "ALL IN";
            }
            a.setMove(move, best, "Your equity of " + percent(eq) + " is well above average ("
                    + percent(fair) + "), so betting more should win the most chips.");
        } else if (call == 0) {
            a.setMove("CHECK", 0, "Checking is free, so don't fold. Your hand isn't strong enough to bet.");
        } else if (eq >= need) {
            a.setMove("CALL", call, "You have " + percent(eq) + " equity and only need "
                    + percent(need) + ", so calling makes chips over time.");
        } else {
            a.setMove("FOLD", 0, "You need " + percent(need) + " equity to call but only have "
                    + percent(eq) + ".");
        }
        addOuts(s, a);
        return a;
    }

    // Simple guess: bigger raises get fewer calls,
    // and the people who do call have better cards
    private double raiseValue(Spot s, int to, double any, double strong) {
        int opps = s.getActs().length;
        int put = to - s.getMyBet();
        int extra = to - s.getHighBet();
        double size = (double) extra / Math.max(1, s.getPot() + s.getToCall());
        double callChance = 1.0 / (1 + size);
        double allFold = Math.pow(1 - callChance, opps);
        double callers = Math.max(1, opps * callChance / Math.max(0.0001, 1 - allFold));
        double eq = Math.pow(any * callChance + strong * (1 - callChance), callers);
        double pot = s.getPot() + put + callers * extra;
        return allFold * s.getPot() + (1 - allFold) * (eq * pot - put);
    }

    private void addOuts(Spot s, Advice a) {
        Card[] me = s.getHand();
        ArrayList<Card> board = s.getBoard();
        if (board.size() == 0) {
            if (me[0].getRank() == me[1].getRank()) {
                a.setHandName("Pocket Pair");
            } else {
                a.setHandName("Starting Hand");
            }
            return;
        }
        Card[] all = new Card[board.size() + 2];
        all[0] = me[0];
        all[1] = me[1];
        for (int i = 0; i < board.size(); i++) {
            all[i + 2] = board.get(i);
        }
        a.setHandName(Eval.name(Eval.score(all)));

        ArrayList<Card> outs = Odds.outs(me, board);
        String text = "";
        for (Card c : outs) {
            text += c + " ";
        }
        int unknown = 50 - board.size();
        double next = 0;
        double river = 0;
        if (board.size() < 5) {
            next = Odds.chance(outs.size(), unknown, 1);
        }
        if (board.size() == 3) {
            river = Odds.chance(outs.size(), unknown, 2);
        }
        a.setOuts(outs.size(), text.trim(), next, river);
    }

    private String percent(double p) {
        return Math.round(p * 100) + "%";
    }
}
