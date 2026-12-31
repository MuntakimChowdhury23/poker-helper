import java.util.ArrayList;
import java.util.Random;

// The probability math. It only looks at your cards and the board,
// never at the other players' cards.
public class Odds {
    private Random rand;
    private double win;
    private double tie;
    private double equity;
    private double[] types = new double[9];   // chance of ending with each hand type

    public Odds(Random r) {
        rand = r;
    }

    public double getWin() {
        return win;
    }

    public double getTie() {
        return tie;
    }

    public double getEquity() {
        return equity;
    }

    public double[] getTypes() {
        return types.clone();
    }

    // every card that is not in your hand or on the board
    public static ArrayList<Card> unseen(Card[] me, ArrayList<Card> board) {
        boolean[] used = new boolean[52];
        for (Card c : me) {
            used[c.getId()] = true;
        }
        for (Card c : board) {
            used[c.getId()] = true;
        }
        ArrayList<Card> list = new ArrayList<Card>();
        for (int s = 0; s < 4; s++) {
            for (int r = 2; r <= 14; r++) {
                Card c = new Card(r, s);
                if (!used[c.getId()]) {
                    list.add(c);
                }
            }
        }
        return list;
    }

    // Monte Carlo simulation: deal the unknown cards many times and count wins.
    // acts has one number per opponent: 0 = anything, 1 = called, 2 = raised
    public void simulate(Card[] me, ArrayList<Card> board, int[] acts, int trials) {
        ArrayList<Card> left = unseen(me, board);
        int opps = acts.length;
        int wins = 0;
        int ties = 0;
        double share = 0;
        int[] counts = new int[9];

        for (int t = 0; t < trials; t++) {
            int used = 0;   // how many cards from "left" are dealt this time
            Card[][] hands = new Card[opps][2];
            for (int p = 0; p < opps; p++) {
                // redraw if the cards don't match how this player bet
                for (int i = 0; i < 20; i++) {
                    pick(left, used);
                    pick(left, used + 1);
                    if (fits(left.get(used), left.get(used + 1), board, acts[p])) {
                        break;
                    }
                }
                hands[p][0] = left.get(used);
                hands[p][1] = left.get(used + 1);
                used += 2;
            }

            // finish the board
            Card[] full = new Card[5];
            for (int i = 0; i < 5; i++) {
                if (i < board.size()) {
                    full[i] = board.get(i);
                } else {
                    pick(left, used);
                    full[i] = left.get(used);
                    used++;
                }
            }

            int mine = Eval.score(join(me[0], me[1], full));
            counts[Eval.type(mine)]++;

            int best = 0;
            int same = 0;
            for (int p = 0; p < opps; p++) {
                int s = Eval.score(join(hands[p][0], hands[p][1], full));
                if (s > best) {
                    best = s;
                }
                if (s == mine) {
                    same++;
                }
            }
            if (mine > best) {
                wins++;
                share += 1;
            } else if (mine == best) {
                ties++;
                share += 1.0 / (same + 1);   // split pot
            }
        }

        win = (double) wins / trials;
        tie = (double) ties / trials;
        equity = share / trials;
        for (int i = 0; i < 9; i++) {
            types[i] = (double) counts[i] / trials;
        }
    }

    // swap a random undealt card into position i
    private void pick(ArrayList<Card> list, int i) {
        int j = i + rand.nextInt(list.size() - i);
        Card temp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, temp);
    }

    // two hole cards plus the board in one array
    private static Card[] join(Card a, Card b, Card[] board) {
        Card[] h = new Card[board.length + 2];
        h[0] = a;
        h[1] = b;
        for (int i = 0; i < board.length; i++) {
            h[i + 2] = board[i];
        }
        return h;
    }

    // would someone who bet like this probably hold these cards?
    private boolean fits(Card a, Card b, ArrayList<Card> board, int act) {
        if (act == 0) {
            return true;
        }
        boolean good;
        if (board.size() == 0) {
            int need = 5;
            if (act == 2) {
                need = 8;
            }
            good = chen(a, b) >= need;
        } else {
            Card[] bd = board.toArray(new Card[0]);
            good = Eval.type(Eval.score(join(a, b, bd))) > Eval.type(Eval.score(bd));
        }
        // people bluff sometimes so bad hands get through now and then
        double bluff = 0.4;
        if (act == 2) {
            bluff = 0.15;
        }
        return good || rand.nextDouble() < bluff;
    }

    // the Chen formula, a known way to rate 2 starting cards
    private static double chen(Card a, Card b) {
        int hi = Math.max(a.getRank(), b.getRank());
        int lo = Math.min(a.getRank(), b.getRank());
        double v = hi / 2.0;
        if (hi == 14) {
            v = 10;
        } else if (hi == 13) {
            v = 8;
        } else if (hi == 12) {
            v = 7;
        } else if (hi == 11) {
            v = 6;
        }
        if (hi == lo) {
            return Math.max(v * 2, 5);
        }
        if (a.getSuit() == b.getSuit()) {
            v += 2;
        }
        int gap = hi - lo - 1;
        if (gap == 1) {
            v -= 1;
        } else if (gap == 2) {
            v -= 2;
        } else if (gap == 3) {
            v -= 4;
        } else if (gap >= 4) {
            v -= 5;
        }
        if (gap <= 1 && hi < 12) {
            v += 1;
        }
        return v;
    }

    // "outs" are the cards that would make your hand better on the next deal
    public static ArrayList<Card> outs(Card[] me, ArrayList<Card> board) {
        ArrayList<Card> list = new ArrayList<Card>();
        if (board.size() < 3 || board.size() > 4) {
            return list;
        }
        Card[] bd = board.toArray(new Card[0]);
        int now = Eval.type(Eval.score(join(me[0], me[1], bd)));

        for (Card c : unseen(me, board)) {
            Card[] more = new Card[bd.length + 1];
            for (int i = 0; i < bd.length; i++) {
                more[i] = bd[i];
            }
            more[bd.length] = c;
            int mine = Eval.type(Eval.score(join(me[0], me[1], more)));
            int shared = Eval.type(Eval.score(more));

            boolean pairsBoard = false;
            for (Card b : board) {
                if (b.getRank() == c.getRank()) {
                    pairsBoard = true;
                }
            }
            if (me[0].getRank() == c.getRank() || me[1].getRank() == c.getRank()) {
                pairsBoard = false;
            }
            // two pair made only by the board pairing helps everyone
            if (mine > now && mine > shared && !(pairsBoard && mine == 2)) {
                list.add(c);
            }
        }
        return list;
    }

    // chance of hitting one of your outs when "cards" more cards are dealt
    public static double chance(int outs, int unknown, int cards) {
        double miss = 1;
        for (int i = 0; i < cards; i++) {
            miss *= (double) (unknown - outs - i) / (unknown - i);
        }
        return 1 - miss;
    }
}
