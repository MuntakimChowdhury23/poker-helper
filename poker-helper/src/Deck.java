import java.util.ArrayList;
import java.util.Random;

// A normal deck of 52 cards
public class Deck {
    private ArrayList<Card> cards;
    private Random rand;

    public Deck(Random r) {
        rand = r;
        cards = new ArrayList<Card>();
        shuffle();
    }

    // put all 52 cards back and mix them up
    public void shuffle() {
        cards.clear();
        for (int s = 0; s < 4; s++) {
            for (int r = 2; r <= 14; r++) {
                cards.add(new Card(r, s));
            }
        }
        // swap each card with a random one below it
        for (int i = cards.size() - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            Card temp = cards.get(i);
            cards.set(i, cards.get(j));
            cards.set(j, temp);
        }
    }

    // take the top card
    public Card draw() {
        return cards.remove(cards.size() - 1);
    }
}
