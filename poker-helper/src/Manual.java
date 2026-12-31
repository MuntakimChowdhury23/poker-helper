import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

// Manual mode: the user types in the cards and chip amounts
public class Manual {

    public String getAdvice(HashMap<String, String> data) {
        ArrayList<Card> hand = readCards(data.get("hand"));
        ArrayList<Card> board = readCards(data.get("board"));
        if (hand.size() != 2) {
            throw new IllegalArgumentException("Pick both of your cards");
        }
        int n = board.size();
        if (n == 1 || n == 2 || n > 5) {
            throw new IllegalArgumentException("The board needs 0, 3, 4 or 5 cards");
        }

        // the same card can't be in two places
        ArrayList<Card> all = new ArrayList<Card>(hand);
        all.addAll(board);
        boolean[] used = new boolean[52];
        for (Card c : all) {
            if (used[c.getId()]) {
                throw new IllegalArgumentException(c + " is used twice");
            }
            used[c.getId()] = true;
        }

        int opps = readNumber(data, "opps", 1, 8);
        int pot = readNumber(data, "pot", 0, 10000000);
        int call = readNumber(data, "call", 0, 10000000);
        int stack = readNumber(data, "stack", 1, 10000000);
        int big = readNumber(data, "big", 1, 10000000);
        int bet = readNumber(data, "bet", 0, 10000000);
        int act = readNumber(data, "act", 0, 2);
        if (call > pot) {
            throw new IllegalArgumentException("The pot has to include the bet you are calling");
        }

        int[] acts = new int[opps];
        if (act > 0) {
            for (int i = 0; i < opps; i++) {
                acts[i] = 1;
            }
            acts[0] = act;   // at most one raiser
        }

        Card[] me = {hand.get(0), hand.get(1)};
        Spot s = new Spot(me, board, acts);
        s.setChips(pot, call, stack, big);
        int high = bet + call;
        int min = Math.min(high + Math.max(call, big), bet + stack);
        s.setBets(bet, high, min, true);

        Advisor a = new Advisor(new Random());
        return "{\"tip\":" + a.advise(s, 20000).toJson() + "}";
    }

    private ArrayList<Card> readCards(String text) {
        ArrayList<Card> list = new ArrayList<Card>();
        if (text == null) {
            return list;
        }
        String[] parts = text.split(",");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].length() > 0) {
                list.add(new Card(parts[i]));
            }
        }
        return list;
    }

    private int readNumber(HashMap<String, String> data, String key, int low, int high) {
        int x;
        try {
            x = Integer.parseInt(data.get(key));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a whole number for " + key);
        }
        if (x < low || x > high) {
            throw new IllegalArgumentException(key + " must be from " + low + " to " + high);
        }
        return x;
    }
}
