// One playing card.
// rank is 2 to 14 (14 = ace), suit is 0 to 3
public class Card {
    private int rank;
    private int suit;

    public Card(int r, int s) {
        rank = r;
        suit = s;
    }

    // makes a card from text like "As" or "Td"
    public Card(String t) {
        if (t.length() != 2) {
            throw new IllegalArgumentException("Bad card: " + t);
        }
        rank = "23456789TJQKA".indexOf(t.charAt(0)) + 2;
        suit = "shdc".indexOf(t.charAt(1));
        if (rank < 2 || suit < 0) {
            throw new IllegalArgumentException("Bad card: " + t);
        }
    }

    public int getRank() {
        return rank;
    }

    public int getSuit() {
        return suit;
    }

    // number from 0 to 51, different for every card
    public int getId() {
        return suit * 13 + rank - 2;
    }

    public String toString() {
        return "" + "23456789TJQKA".charAt(rank - 2) + "shdc".charAt(suit);
    }
}
