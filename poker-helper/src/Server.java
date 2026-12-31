import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Random;

// Small web server that comes with Java. Main program.
public class Server implements HttpHandler {
    private Game game = new Game(5, new Random());
    private Manual manual = new Manual();

    public static void main(String[] args) throws IOException {
        InetSocketAddress addr = new InetSocketAddress("127.0.0.1", 8080);
        HttpServer server = HttpServer.create(addr, 0);
        server.createContext("/", new Server());
        server.start();
        System.out.println("Open http://localhost:8080 in your browser");
    }

    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        HashMap<String, String> data = readQuery(ex.getRequestURI().getRawQuery());

        if (path.equals("/")) {
            sendFile(ex, "index.html", "text/html");
        } else if (path.equals("/style.css")) {
            sendFile(ex, "style.css", "text/css");
        } else if (path.equals("/app.js")) {
            sendFile(ex, "app.js", "text/javascript");
        } else {
            String reply;
            try {
                reply = run(path, data);
            } catch (IllegalArgumentException e) {
                reply = "{\"error\":\"" + e.getMessage().replace("\"", "'") + "\"}";
            } catch (IllegalStateException e) {
                reply = "{\"error\":\"" + e.getMessage() + "\"}";
            }
            send(ex, "application/json", reply.getBytes("UTF-8"));
        }
    }

    private String run(String path, HashMap<String, String> data) {
        if (path.equals("/manual")) {
            return manual.getAdvice(data);
        }
        if (path.equals("/new")) {
            game = new Game(Integer.parseInt(data.get("opps")), new Random());
        } else if (path.equals("/deal")) {
            game.deal();
        } else if (path.equals("/step")) {
            game.step();
        } else if (path.equals("/act")) {
            if (game.getTurn() != 0) {
                throw new IllegalStateException("It is not your turn");
            }
            game.act(data.get("move"), Integer.parseInt(data.get("to")));
        } else if (!path.equals("/state")) {
            throw new IllegalArgumentException("Unknown request");
        }
        return game.toJson();
    }

    private HashMap<String, String> readQuery(String q) throws IOException {
        HashMap<String, String> map = new HashMap<String, String>();
        if (q == null) {
            return map;
        }
        String[] parts = q.split("&");
        for (int i = 0; i < parts.length; i++) {
            String[] pair = parts[i].split("=");
            if (pair.length == 2) {
                map.put(pair[0], URLDecoder.decode(pair[1], "UTF-8"));
            }
        }
        return map;
    }

    private void sendFile(HttpExchange ex, String name, String type) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get("web", name));
        send(ex, type, bytes);
    }

    private void send(HttpExchange ex, String type, byte[] bytes) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        OutputStream out = ex.getResponseBody();
        out.write(bytes);
        out.close();
    }
}
