// The result from the advisor
public class Advice {
    private String move;      // FOLD, CHECK, CALL, RAISE or ALL IN
    private int amount;
    private String reason;
    private String handName;
    private double win;
    private double tie;
    private double equity;
    private double randomEquity;
    private double needed;
    private double callValue;
    private double raiseValue;
    private int outs;
    private String outCards = "";
    private double nextCard;
    private double byRiver;
    private double[] types;

    public void setMove(String move, int amount, String reason) {
        this.move = move;
        this.amount = amount;
        this.reason = reason;
    }

    public void setSim(Odds o, double randomEquity) {
        win = o.getWin();
        tie = o.getTie();
        equity = o.getEquity();
        types = o.getTypes();
        this.randomEquity = randomEquity;
    }

    public void setValues(double needed, double callValue, double raiseValue) {
        this.needed = needed;
        this.callValue = callValue;
        this.raiseValue = raiseValue;
    }

    public void setHandName(String n) {
        handName = n;
    }

    public void setOuts(int outs, String outCards, double nextCard, double byRiver) {
        this.outs = outs;
        this.outCards = outCards;
        this.nextCard = nextCard;
        this.byRiver = byRiver;
    }

    public String getMove() { return move; }
    public int getAmount() { return amount; }
    public double getEquity() { return equity; }
    public double getNeeded() { return needed; }

    // turn it into JSON so the web page can read it
    public String toJson() {
        String list = "";
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                list += ",";
            }
            list += types[i];
        }
        return "{\"move\":\"" + move + "\",\"amount\":" + amount
                + ",\"reason\":\"" + reason + "\",\"handName\":\"" + handName
                + "\",\"win\":" + win + ",\"tie\":" + tie + ",\"equity\":" + equity
                + ",\"randomEquity\":" + randomEquity + ",\"needed\":" + needed
                + ",\"callValue\":" + callValue + ",\"raiseValue\":" + raiseValue
                + ",\"outs\":" + outs + ",\"outCards\":\"" + outCards
                + "\",\"nextCard\":" + nextCard + ",\"byRiver\":" + byRiver
                + ",\"types\":[" + list + "]}";
    }
}
