import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

// No limit Texas Hold'em. Player 0 is the user.
public class Game {
    private static final int START = 10000;
    private static final int SMALL = 50;
    private static final int BIG = 100;

    private Player[] players;
    private ArrayList<Card> board = new ArrayList<Card>();
    private ArrayList<String> history = new ArrayList<String>();
    private Deck deck;
    private Bot bot;
    private int dealer = -1;
    private int turn = -1;        // -1 means nobody
    private int highBet;
    private int lastRaise;        // size of the last full raise
    private int round;            // 0 preflop, 1 flop, 2 turn, 3 river
    private int handNum;
    private boolean over = true;
    private boolean showdown;
    private Advice tip;

    public Game(int opps, Random r) {
        if (opps < 1) {
            opps = 1;
        }
        if (opps > 5) {
            opps = 5;
        }
        String[] names = {"You", "Alex", "Blake", "Casey", "Drew", "Evan"};
        double[] loose = {0, 0.2, 0.5, 0.35, 0.7, 0.1};
        players = new Player[opps + 1];
        for (int i = 0; i < players.length; i++) {
            players[i] = new Player(names[i], START, loose[i]);
        }
        deck = new Deck(r);
        bot = new Bot(r);
    }

    public Player getPlayer(int i) { return players[i]; }
    public int getNumPlayers() { return players.length; }
    public ArrayList<Card> getBoard() { return board; }
    public int getTurn() { return turn; }
    public int getDealer() { return dealer; }
    public boolean isOver() { return over; }

    public void deal() {
        if (!over) {
            return;
        }
        handNum++;
        over = false;
        showdown = false;
        round = 0;
        tip = null;
        board.clear();
        history.clear();
        deck.shuffle();
        history.add("Hand #" + handNum);
        for (Player p : players) {
            p.newHand();
            if (p.getStack() == 0) {
                p.setStack(START);
                history.add(p.getName() + " buys back in");
            }
        }
        dealer = after(dealer);

        // with only 2 players the dealer is the small blind
        int small = after(dealer);
        if (players.length == 2) {
            small = dealer;
        }
        int big = after(small);

        // one card at a time, starting left of the dealer
        for (int c = 0; c < 2; c++) {
            for (int i = 1; i <= players.length; i++) {
                players[(dealer + i) % players.length].setCard(c, deck.draw());
            }
        }
        postBlind(small, SMALL, "small blind");
        postBlind(big, BIG, "big blind");
        highBet = BIG;
        lastRaise = BIG;
        turn = findNext(big);
        if (turn < 0) {
            nextRound();
        }
    }

    private void postBlind(int i, int amount, String name) {
        int paid = players[i].pay(amount);
        players[i].setLast(name);
        history.add(players[i].getName() + " posts " + name + " $" + paid);
    }

    private int after(int i) {
        return (i + 1) % players.length;
    }

    // does this player still need to act?
    private boolean needsTurn(int i) {
        Player p = players[i];
        if (p.isFolded() || p.getStack() == 0) {
            return false;
        }
        if (p.getBet() < highBet) {
            return true;
        }
        return p.getActedAt() < 0 && othersWithChips(i) > 0;
    }

    private int othersWithChips(int i) {
        int n = 0;
        for (int j = 0; j < players.length; j++) {
            if (j != i && !players[j].isFolded() && players[j].getStack() > 0) {
                n++;
            }
        }
        return n;
    }

    private int findNext(int i) {
        for (int k = 1; k <= players.length; k++) {
            int j = (i + k) % players.length;
            if (needsTurn(j)) {
                return j;
            }
        }
        return -1;
    }

    public int toCall(int i) {
        return Math.min(highBet - players[i].getBet(), players[i].getStack());
    }

    public int minRaise(int i) {
        return Math.min(highBet + lastRaise, players[i].getBet() + players[i].getStack());
    }

    // going all in for less than a full raise does not let people raise again
    public boolean canRaise(int i) {
        Player p = players[i];
        boolean open = p.getActedAt() < 0 || highBet - p.getActedAt() >= lastRaise;
        return open && p.getBet() + p.getStack() > highBet && othersWithChips(i) > 0;
    }

    public int pot() {
        int total = 0;
        for (Player p : players) {
            total += p.getTotal();
        }
        return total;
    }

    public int playersLeft() {
        int n = 0;
        for (Player p : players) {
            if (!p.isFolded()) {
                n++;
            }
        }
        return n;
    }

    // "to" is the total bet when raising
    public void act(String move, int to) {
        if (over || turn < 0) {
            throw new IllegalStateException("You can't act right now");
        }
        int i = turn;
        Player p = players[i];
        if (move.equals("ALL IN")) {
            to = p.getBet() + p.getStack();
            if (to > highBet) {
                move = "RAISE";
            } else {
                move = "CALL";
            }
        }

        if (move.equals("FOLD")) {
            p.fold();
            p.setLast("fold");
        } else if (move.equals("CHECK") && toCall(i) > 0) {
            throw new IllegalArgumentException("You can't check when there is a bet");
        } else if (move.equals("CHECK") || move.equals("CALL")) {
            int paid = p.pay(toCall(i));
            if (paid == 0) {
                p.setLast("check");
            } else {
                p.setLast("call $" + paid);
                p.setAct(Math.max(p.getAct(), 1));
            }
        } else if (move.equals("RAISE")) {
            if (!canRaise(i)) {
                throw new IllegalArgumentException("Raising is not allowed here");
            }
            int max = p.getBet() + p.getStack();
            if (to > max) {
                to = max;
            }
            if (to <= highBet || (to < highBet + lastRaise && to < max)) {
                throw new IllegalArgumentException("The smallest raise is to $" + minRaise(i));
            }
            if (to - highBet >= lastRaise) {
                lastRaise = to - highBet;
            }
            if (highBet == 0) {
                p.setLast("bet $" + to);
            } else {
                p.setLast("raise to $" + to);
            }
            highBet = to;
            p.pay(to - p.getBet());
            p.setAct(2);
        } else {
            throw new IllegalArgumentException("Unknown move");
        }

        if (p.getStack() == 0 && !p.isFolded()) {
            p.setLast(p.getLast() + " (all in)");
        }
        p.setActedAt(highBet);
        history.add(p.getName() + ": " + p.getLast());
        tip = null;

        if (playersLeft() == 1) {
            endHand();
        } else {
            turn = findNext(i);
            if (turn < 0) {
                nextRound();
            }
        }
    }

    // return the part of the biggest bet that nobody matched
    private void returnExtra() {
        int top = 0;
        for (int i = 1; i < players.length; i++) {
            if (players[i].getBet() > players[top].getBet()) {
                top = i;
            }
        }
        int second = 0;
        for (int i = 0; i < players.length; i++) {
            if (i != top) {
                second = Math.max(second, players[i].getBet());
            }
        }
        int extra = players[top].getBet() - second;
        if (extra > 0) {
            players[top].refund(extra);
        }
    }

    private void nextRound() {
        returnExtra();
        turn = -1;
        if (round == 3) {
            endHand();
            return;
        }
        for (Player p : players) {
            p.newRound();
        }
        highBet = 0;
        lastRaise = BIG;
        round++;
        deck.draw();   // burn a card like in a real game
        if (round == 1) {
            board.add(deck.draw());
            board.add(deck.draw());
            board.add(deck.draw());
            history.add("Flop: " + board);
        } else {
            board.add(deck.draw());
            if (round == 2) {
                history.add("Turn: " + board);
            } else {
                history.add("River: " + board);
            }
        }
        // stays -1 if everyone is all in, then step() deals the next card
        turn = findNext(dealer);
    }

    // one bot move, or one new card if nobody can bet
    public void step() {
        if (over || turn == 0) {
            return;
        }
        if (turn < 0) {
            nextRound();
            return;
        }
        int i = turn;
        bot.decide(getSpot(i), players[i].getLoose());
        String move = bot.getMove();
        int amount = bot.getAmount();
        if (move.equals("RAISE") || move.equals("ALL IN")) {
            if (canRaise(i)) {
                amount = Math.max(amount, minRaise(i));
            } else {
                move = "CALL";
            }
        }
        if (move.equals("CHECK") && toCall(i) > 0) {
            move = "CALL";
        }
        act(move, amount);
    }

    public Spot getSpot(int i) {
        Player p = players[i];
        int[] acts = new int[playersLeft() - 1];
        int k = 0;
        for (int j = 0; j < players.length; j++) {
            if (j != i && !players[j].isFolded()) {
                acts[k] = players[j].getAct();
                k++;
            }
        }
        // a short stack can only win up to what it puts in from each player
        int call = toCall(i);
        int pot = 0;
        for (Player q : players) {
            if (call < p.getStack()) {
                pot += q.getTotal();
            } else {
                pot += Math.min(q.getTotal(), p.getTotal() + call);
            }
        }
        Spot s = new Spot(p.getHand(), board, acts);
        s.setChips(pot, call, p.getStack(), BIG);
        s.setBets(p.getBet(), highBet, minRaise(i), canRaise(i));
        return s;
    }

    // pay the winners, including side pots
    private void endHand() {
        returnExtra();
        over = true;
        turn = -1;
        showdown = playersLeft() > 1;
        int[] score = new int[players.length];

        if (showdown) {
            for (int i = 0; i < players.length; i++) {
                Player p = players[i];
                if (!p.isFolded()) {
                    Card[] h = new Card[7];
                    h[0] = p.getHand()[0];
                    h[1] = p.getHand()[1];
                    for (int k = 0; k < 5; k++) {
                        h[k + 2] = board.get(k);
                    }
                    score[i] = Eval.score(h);
                    history.add(p.getName() + " shows " + h[0] + " " + h[1] + " - " + Eval.name(score[i]));
                }
            }
        }

        // each different all in amount makes its own pot
        ArrayList<Integer> levels = new ArrayList<Integer>();
        for (Player p : players) {
            if (!p.isFolded() && !levels.contains(p.getTotal())) {
                levels.add(p.getTotal());
            }
        }
        Collections.sort(levels);

        int[] won = new int[players.length];
        int prev = 0;
        for (int k = 0; k < levels.size(); k++) {
            int level = levels.get(k);
            int money = 0;
            for (Player p : players) {
                int in = p.getTotal();
                if (k < levels.size() - 1) {
                    in = Math.min(in, level);
                }
                money += Math.max(0, in - Math.min(p.getTotal(), prev));
            }

            // start left of the dealer so extra chips go to the right person
            int best = -1;
            ArrayList<Integer> winners = new ArrayList<Integer>();
            for (int d = 1; d <= players.length; d++) {
                int i = (dealer + d) % players.length;
                if (!players[i].isFolded() && players[i].getTotal() >= level) {
                    if (score[i] > best) {
                        best = score[i];
                        winners.clear();
                    }
                    if (score[i] == best) {
                        winners.add(i);
                    }
                }
            }
            for (int j = 0; j < winners.size(); j++) {
                int share = money / winners.size();
                if (j < money % winners.size()) {
                    share++;
                }
                won[winners.get(j)] += share;
            }
            prev = level;
        }

        for (int i = 0; i < players.length; i++) {
            if (won[i] > 0) {
                players[i].win(won[i]);
                String text = players[i].getName() + " wins $" + won[i];
                if (showdown) {
                    text += " with " + Eval.name(score[i]);
                }
                history.add(text);
            }
        }
    }

    // everything the web page needs. bot cards are only sent at showdown
    public String toJson() {
        String seats = "";
        for (int i = 0; i < players.length; i++) {
            boolean dealt = handNum > 0;
            boolean show = dealt && (i == 0 || (showdown && !players[i].isFolded()));
            if (i > 0) {
                seats += ",";
            }
            seats += players[i].toJson(show, dealt);
        }
        String cards = "";
        for (int i = 0; i < board.size(); i++) {
            if (i > 0) {
                cards += ",";
            }
            cards += "\"" + board.get(i) + "\"";
        }
        String lines = "";
        for (int i = 0; i < history.size(); i++) {
            if (i > 0) {
                lines += ",";
            }
            lines += "\"" + history.get(i) + "\"";
        }
        String json = "{\"seats\":[" + seats + "],\"board\":[" + cards + "],\"history\":["
                + lines + "],\"pot\":" + pot() + ",\"turn\":" + turn + ",\"over\":" + over
                + ",\"dealer\":" + dealer;

        if (!over && turn == 0) {
            // only work out the advice once per turn
            if (tip == null) {
                Advisor a = new Advisor(new Random());
                tip = a.advise(getSpot(0), 20000);
            }
            int max = players[0].getBet() + players[0].getStack();
            json += ",\"call\":" + toCall(0) + ",\"minRaise\":" + minRaise(0)
                    + ",\"highBet\":" + highBet + ",\"max\":" + max
                    + ",\"canRaise\":" + canRaise(0) + ",\"tip\":" + tip.toJson();
        }
        return json + "}";
    }
}
