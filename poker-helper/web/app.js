// The web page. All the poker logic is in the Java files,
// this just shows what the server sends back.

var mode = "game";
var game = null;
var manualTip = null;
var timer = null;

// spots around the table: seat left, seat top, bet left, bet top
var spots = [
    [375, 335, 405, 312],
    [745, 250, 650, 270],
    [745, 70, 650, 140],
    [375, 2, 405, 120],
    [5, 70, 165, 140],
    [5, 250, 165, 270]
];

// which spots to use for each number of players (user is always at the bottom)
var layouts = {
    2: [0, 3],
    3: [0, 4, 2],
    4: [0, 5, 3, 1],
    5: [0, 5, 4, 2, 1],
    6: [0, 5, 4, 3, 2, 1]
};

function get(id) {
    return document.getElementById(id);
}

// suit letters to card symbols
function suit(s) {
    if (s == "s") return "\u2660\uFE0E";
    if (s == "h") return "\u2665\uFE0E";
    if (s == "d") return "\u2666\uFE0E";
    return "\u2663\uFE0E";
}

function cardName(c) {
    var r = c.charAt(0);
    if (r == "T") r = "10";
    return r + suit(c.charAt(1));
}

function cardBox(c) {
    if (c == "back") return '<div class="card back"></div>';
    if (!c) return '<div class="card blank"></div>';
    var color = "";
    if (c.charAt(1) == "h" || c.charAt(1) == "d") color = " redCard";
    return '<div class="card' + color + '">' + cardName(c) + '</div>';
}

function seatBox(spot, title, cards, note, style) {
    return '<div class="seat ' + style + '" style="left:' + spots[spot][0] + 'px; top:' + spots[spot][1] + 'px">'
        + '<div><b>' + title + '</b></div><div class="cards">' + cards + '</div><div>' + note + '</div></div>';
}

// send a request to the java server
function send(url) {
    clearTimeout(timer);
    fetch(url).then(function (res) {
        return res.json();
    }).then(function (data) {
        if (data.error) {
            alert(data.error);
            return;
        }
        game = data;
        if (mode == "game") {
            showGame();
            // let the bots play one at a time
            if (!game.over && game.turn != 0) {
                timer = setTimeout(function () { send("/step"); }, 700);
            }
        }
    }).catch(function () {
        get("advice").innerHTML = "Can't reach the server. Is the Java program running?";
    });
}

function showGame() {
    var layout = layouts[game.seats.length];
    var html = "";
    for (var i = 0; i < game.seats.length; i++) {
        var p = game.seats[i];
        var spot = layout[i];
        var cards = "";
        if (p.cards.length > 0) {
            cards = cardBox(p.cards[0]) + cardBox(p.cards[1]);
        } else if (p.dealt && !p.folded) {
            cards = cardBox("back") + cardBox("back");
        }
        var style = "";
        if (p.folded) style = "folded";
        if (game.turn == i) style = "myTurn";
        var title = p.name + " $" + p.stack;
        if (game.dealer == i) title += " (D)";
        html += seatBox(spot, title, cards, p.last, style);
        if (p.bet > 0) {
            html += '<div class="bet" style="left:' + spots[spot][2] + 'px; top:' + spots[spot][3] + 'px">$' + p.bet + '</div>';
        }
    }
    get("seats").innerHTML = html;

    var board = "";
    for (var i = 0; i < 5; i++) {
        board += cardBox(game.board[i]);
    }
    get("board").innerHTML = board;
    get("pot").innerHTML = "Pot: $" + game.pot;

    var lines = "";
    for (var i = 0; i < game.history.length; i++) {
        lines += "<div>" + game.history[i] + "</div>";
    }
    get("history").innerHTML = lines;
    get("history").scrollTop = get("history").scrollHeight;

    var myTurn = !game.over && game.turn == 0;
    get("deal").hidden = !game.over;
    get("moves").hidden = !myTurn;
    if (myTurn) {
        var s = get("slider");
        s.min = game.minRaise;
        s.max = game.max;
        s.value = game.minRaise;
        if (game.tip.move == "RAISE" || game.tip.move == "ALL IN") s.value = game.tip.amount;
        showAmount();
        var ids = ["slider", "min", "half", "full", "allIn", "raise"];
        for (var i = 0; i < ids.length; i++) {
            get(ids[i]).disabled = !game.canRaise;
        }
        get("fold").disabled = false;
        get("call").disabled = false;
        get("call").innerHTML = "Check";
        if (game.call > 0) get("call").innerHTML = "Call $" + game.call;
        showAdvice(game.tip);
    } else if (game.over) {
        get("advice").innerHTML = "Press Deal Hand to play. Advice shows up on your turn.";
    } else {
        get("advice").innerHTML = "Waiting for other players...";
    }
}

function showAmount() {
    get("amount").innerHTML = get("slider").value;
}

function percent(x) {
    return (x * 100).toFixed(1) + "%";
}

function row(name, value) {
    return "<tr><td>" + name + "</td><td>" + value + "</td></tr>";
}

function showAdvice(t) {
    if (mode == "game" && !get("showAdvice").checked) {
        get("advice").innerHTML = "Advice is hidden. Make your guess, then check the box to see it.";
        return;
    }
    var title = t.move;
    if (t.move == "CALL" || t.move == "ALL IN") title += " $" + t.amount;
    if (t.move == "RAISE") title += " to $" + t.amount;

    var html = '<div id="move">' + title + '</div><p>' + t.reason + '</p><table>';
    html += row("Your hand", t.handName);
    html += row("Equity (your share of pot)", percent(t.equity));
    html += row("Win chance", percent(t.win));
    html += row("Tie chance", percent(t.tie));
    html += row("Equity vs random cards", percent(t.randomEquity));
    html += row("Equity needed to call", percent(t.needed));
    if (t.needed > 0) html += row("Average chips from calling", Math.round(t.callValue));
    if (t.raiseValue != 0) html += row("Raise value (rough guess)", Math.round(t.raiseValue));
    if (t.nextCard > 0) {
        html += row("Outs", t.outs);
        html += row("Hit on next card", percent(t.nextCard));
    }
    if (t.byRiver > 0) html += row("Hit by the river", percent(t.byRiver));
    html += "</table>";

    if (t.outCards != "") {
        var list = t.outCards.split(" ");
        for (var i = 0; i < list.length; i++) {
            list[i] = cardName(list[i]);
        }
        html += "<p>Out cards: " + list.join(" ") + "</p>";
    }

    var names = ["High card", "Pair", "Two pair", "Three of a kind", "Straight",
        "Flush", "Full house", "Four of a kind", "Straight flush"];
    html += "<h2>Final hand chances</h2><table>";
    for (var i = 0; i < names.length; i++) {
        html += row(names[i], percent(t.types[i]));
    }
    html += "</table>";
    get("advice").innerHTML = html;
}

// manual mode

function fillCardLists() {
    var lists = document.querySelectorAll(".mine, .com");
    var ranks = "AKQJT98765432";
    var suits = "shdc";
    for (var i = 0; i < lists.length; i++) {
        var html = '<option value="">--</option>';
        for (var s = 0; s < 4; s++) {
            for (var r = 0; r < 13; r++) {
                var c = ranks.charAt(r) + suits.charAt(s);
                html += '<option value="' + c + '">' + cardName(c) + '</option>';
            }
        }
        lists[i].innerHTML = html;
        lists[i].onchange = manualChanged;
    }
}

function values(name) {
    var lists = document.querySelectorAll(name);
    var out = [];
    for (var i = 0; i < lists.length; i++) {
        out.push(lists[i].value);
    }
    return out;
}

function showManual() {
    var mine = values(".mine");
    var com = values(".com");
    var opps = Number(get("mOpps").value);
    if (opps < 1) opps = 1;
    if (opps > 5) opps = 5;   // only room for 5 on the screen
    var layout = layouts[opps + 1];

    var html = seatBox(0, "You", cardBox(mine[0]) + cardBox(mine[1]), "", "");
    for (var i = 1; i <= opps; i++) {
        html += seatBox(layout[i], "Opponent " + i, cardBox("back") + cardBox("back"), "", "");
    }
    get("seats").innerHTML = html;

    var board = "";
    for (var i = 0; i < 5; i++) {
        board += cardBox(com[i]);
    }
    get("board").innerHTML = board;
    get("pot").innerHTML = "Pot: $" + Number(get("mPot").value);

    if (manualTip == null) {
        get("advice").innerHTML = "Pick your cards, fill in the numbers and press Get Advice.";
    } else {
        showAdvice(manualTip);
    }
}

// old advice doesn't apply after the inputs change
function manualChanged() {
    manualTip = null;
    showManual();
}

function askAdvice() {
    var url = "/manual?hand=" + values(".mine").join(",")
        + "&board=" + values(".com").filter(Boolean).join(",")
        + "&opps=" + get("mOpps").value + "&pot=" + get("mPot").value
        + "&call=" + get("mCall").value + "&stack=" + get("mStack").value
        + "&big=" + get("mBig").value + "&bet=" + get("mBet").value
        + "&act=" + get("mAct").value;

    fetch(url).then(function (res) {
        return res.json();
    }).then(function (data) {
        if (data.error) {
            alert(data.error);
            return;
        }
        manualTip = data.tip;
        showManual();
    });
}

function setMode(m) {
    mode = m;
    clearTimeout(timer);
    get("gameControls").hidden = m != "game";
    get("historyBox").hidden = m != "game";
    get("manualControls").hidden = m != "manual";
    get("gameTab").className = "";
    get("manualTab").className = "";
    get(m + "Tab").className = "on";
    if (m == "game") {
        send("/state");
    } else {
        showManual();
    }
}

function move(m, to) {
    // turn buttons off so a double click doesn't send twice
    get("fold").disabled = true;
    get("call").disabled = true;
    get("raise").disabled = true;
    send("/act?move=" + encodeURIComponent(m) + "&to=" + to);
}

function setSlider(x) {
    x = Math.max(game.minRaise, Math.min(game.max, x));
    get("slider").value = x;
    showAmount();
}

get("gameTab").onclick = function () { setMode("game"); };
get("manualTab").onclick = function () { setMode("manual"); };
get("deal").onclick = function () { send("/deal"); };
get("newTable").onclick = function () { send("/new?opps=" + get("opps").value); };
get("showAdvice").onchange = showGame;
get("slider").oninput = showAmount;
get("fold").onclick = function () { move("FOLD", 0); };
get("call").onclick = function () {
    if (game.call > 0) move("CALL", 0);
    else move("CHECK", 0);
};
get("raise").onclick = function () { move("RAISE", get("slider").value); };
get("min").onclick = function () { setSlider(game.minRaise); };
get("half").onclick = function () { setSlider(game.highBet + Math.round((game.pot + game.call) / 2)); };
get("full").onclick = function () { setSlider(game.highBet + game.pot + game.call); };
get("allIn").onclick = function () { setSlider(game.max); };
get("form").oninput = manualChanged;
get("ask").onclick = askAdvice;
get("clear").onclick = function () {
    var lists = document.querySelectorAll(".mine, .com");
    for (var i = 0; i < lists.length; i++) {
        lists[i].value = "";
    }
    manualChanged();
};

fillCardLists();
setMode("game");
