// Gives a hand of 5, 6 or 7 cards a score. Higher score wins.
// The score holds the hand type first and then 5 ranks to break ties.
public class Eval {
    private static final String[] NAMES = {"High Card", "Pair", "Two Pair",
        "Three of a Kind", "Straight", "Flush", "Full House",
        "Four of a Kind", "Straight Flush"};

    public static int score(Card[] h) {
        int[] count = new int[15];   // how many of each rank
        int[] suits = new int[4];    // how many of each suit
        boolean[] has = new boolean[15];

        for (int i = 0; i < h.length; i++) {
            count[h[i].getRank()]++;
            suits[h[i].getSuit()]++;
            has[h[i].getRank()] = true;
        }

        // check for a flush
        boolean flush = false;
        boolean[] fl = new boolean[15];
        for (int s = 0; s < 4; s++) {
            if (suits[s] >= 5) {
                flush = true;
                for (int i = 0; i < h.length; i++) {
                    if (h[i].getSuit() == s) {
                        fl[h[i].getRank()] = true;
                    }
                }
            }
        }

        if (flush && straight(fl) > 0) {
            return make(8, straight(fl), 0, 0, 0, 0);
        }

        // find four of a kind, three of a kind and pairs (ace first)
        int four = 0;
        int three = 0;
        int p1 = 0;
        int p2 = 0;
        for (int r = 14; r >= 2; r--) {
            if (count[r] == 4) {
                four = r;
            } else if (count[r] == 3 && three == 0) {
                three = r;
            } else if (count[r] >= 2 && p1 == 0) {
                p1 = r;
            } else if (count[r] >= 2 && p2 == 0) {
                p2 = r;
            }
        }

        if (four > 0) {
            return make(7, four, next(has, 15, four, 0), 0, 0, 0);
        }
        if (three > 0 && p1 > 0) {
            return make(6, three, p1, 0, 0, 0);
        }
        if (flush) {
            int a = next(fl, 15, 0, 0);
            int b = next(fl, a, 0, 0);
            int c = next(fl, b, 0, 0);
            int d = next(fl, c, 0, 0);
            int e = next(fl, d, 0, 0);
            return make(5, a, b, c, d, e);
        }
        if (straight(has) > 0) {
            return make(4, straight(has), 0, 0, 0, 0);
        }
        if (three > 0) {
            int a = next(has, 15, three, 0);
            int b = next(has, a, three, 0);
            return make(3, three, a, b, 0, 0);
        }
        if (p2 > 0) {
            return make(2, p1, p2, next(has, 15, p1, p2), 0, 0);
        }
        if (p1 > 0) {
            int a = next(has, 15, p1, 0);
            int b = next(has, a, p1, 0);
            int c = next(has, b, p1, 0);
            return make(1, p1, a, b, c, 0);
        }
        int a = next(has, 15, 0, 0);
        int b = next(has, a, 0, 0);
        int c = next(has, b, 0, 0);
        int d = next(has, c, 0, 0);
        int e = next(has, d, 0, 0);
        return make(0, a, b, c, d, e);
    }

    // hand type from 0 (high card) to 8 (straight flush)
    public static int type(int score) {
        return score / (15 * 15 * 15 * 15 * 15);
    }

    public static String name(int score) {
        int first = score / (15 * 15 * 15 * 15) % 15;
        if (type(score) == 8 && first == 14) {
            return "Royal Flush";
        }
        return NAMES[type(score)];
    }

    // returns the top card of a straight, or 0 if there isn't one
    private static int straight(boolean[] has) {
        int run = 0;
        for (int r = 14; r >= 1; r--) {
            boolean found;
            if (r == 1) {
                found = has[14];   // ace can also be low
            } else {
                found = has[r];
            }
            if (found) {
                run++;
                if (run == 5) {
                    return r + 4;
                }
            } else {
                run = 0;
            }
        }
        return 0;
    }

    // highest rank below "under" that isn't skip1 or skip2
    private static int next(boolean[] has, int under, int skip1, int skip2) {
        for (int r = under - 1; r >= 2; r--) {
            if (has[r] && r != skip1 && r != skip2) {
                return r;
            }
        }
        return 0;
    }

    private static int make(int type, int a, int b, int c, int d, int e) {
        int s = type;
        s = s * 15 + a;
        s = s * 15 + b;
        s = s * 15 + c;
        s = s * 15 + d;
        s = s * 15 + e;
        return s;
    }
}
