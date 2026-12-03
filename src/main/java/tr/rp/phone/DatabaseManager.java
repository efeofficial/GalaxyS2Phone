package tr.rp.phone;

import java.io.File;
import java.sql.*;
import java.util.*;

public class DatabaseManager {
    private Connection connection;

    public DatabaseManager(GalaxyS2Plugin plugin) {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            File dbFile = new File(plugin.getDataFolder(), "phone_data.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            createTables();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTables() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (uuid TEXT PRIMARY KEY, name TEXT, phone_number TEXT UNIQUE, silent INTEGER DEFAULT 0)");
            st.execute("CREATE TABLE IF NOT EXISTS messages (id INTEGER PRIMARY KEY AUTOINCREMENT, sender TEXT, receiver TEXT, content TEXT, timestamp LONG)");
            st.execute("CREATE TABLE IF NOT EXISTS ads (id INTEGER PRIMARY KEY AUTOINCREMENT, author TEXT, title TEXT, price DOUBLE, timestamp LONG)");
            st.execute("CREATE TABLE IF NOT EXISTS social_posts (id INTEGER PRIMARY KEY AUTOINCREMENT, author TEXT, caption TEXT, likes INTEGER DEFAULT 0, timestamp LONG)");
            st.execute("CREATE TABLE IF NOT EXISTS snake_scores (uuid TEXT PRIMARY KEY, name TEXT, high_score INTEGER DEFAULT 0)");
        }
    }

    public String getOrCreatePhoneNumber(UUID uuid, String name) {
        try {
            PreparedStatement ps = connection.prepareStatement("SELECT phone_number FROM users WHERE uuid = ?");
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("phone_number");

            String newNumber = "555-" + (1000 + new Random().nextInt(9000));
            PreparedStatement ins = connection.prepareStatement("INSERT INTO users (uuid, name, phone_number) VALUES (?, ?, ?)");
            ins.setString(1, uuid.toString());
            ins.setString(2, name);
            ins.setString(3, newNumber);
            ins.executeUpdate();
            return newNumber;
        } catch (SQLException e) {
            e.printStackTrace();
            return "555-0000";
        }
    }

    public boolean isSilent(UUID uuid) {
        try {
            PreparedStatement ps = connection.prepareStatement("SELECT silent FROM users WHERE uuid = ?");
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("silent") == 1;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public void toggleSilent(UUID uuid) {
        try {
            boolean current = isSilent(uuid);
            PreparedStatement ps = connection.prepareStatement("UPDATE users SET silent = ? WHERE uuid = ?");
            ps.setInt(1, current ? 0 : 1);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void saveMessage(String sender, String receiver, String content) {
        try {
            PreparedStatement ps = connection.prepareStatement("INSERT INTO messages (sender, receiver, content, timestamp) VALUES (?, ?, ?, ?)");
            ps.setString(1, sender);
            ps.setString(2, receiver);
            ps.setString(3, content);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String> getMessagesFor(String phoneNumber) {
        List<String> list = new ArrayList<>();
        try {
            PreparedStatement ps = connection.prepareStatement("SELECT sender, content FROM messages WHERE receiver = ? ORDER BY id DESC LIMIT 10");
            ps.setString(1, phoneNumber);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add("§e[" + rs.getString("sender") + "]: §f" + rs.getString("content"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void saveAd(String author, String title, double price) {
        try {
            PreparedStatement ps = connection.prepareStatement("INSERT INTO ads (author, title, price, timestamp) VALUES (?, ?, ?, ?)");
            ps.setString(1, author);
            ps.setString(2, title);
            ps.setDouble(3, price);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String> getAds() {
        List<String> list = new ArrayList<>();
        try {
            Statement st = connection.createStatement();
            ResultSet rs = st.executeQuery("SELECT author, title, price FROM ads ORDER BY id DESC LIMIT 10");
            while (rs.next()) {
                list.add("§6" + rs.getString("title") + " §7- §a$" + rs.getDouble("price") + " §8(" + rs.getString("author") + ")");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void savePost(String author, String caption) {
        try {
            PreparedStatement ps = connection.prepareStatement("INSERT INTO social_posts (author, caption, timestamp) VALUES (?, ?, ?)");
            ps.setString(1, author);
            ps.setString(2, caption);
            ps.setLong(3, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String[]> getPosts() {
        List<String[]> list = new ArrayList<>();
        try {
            Statement st = connection.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, author, caption, likes FROM social_posts ORDER BY id DESC LIMIT 10");
            while (rs.next()) {
                list.add(new String[]{
                    String.valueOf(rs.getInt("id")),
                    rs.getString("author"),
                    rs.getString("caption"),
                    String.valueOf(rs.getInt("likes"))
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void likePost(int postId) {
        try {
            PreparedStatement ps = connection.prepareStatement("UPDATE social_posts SET likes = likes + 1 WHERE id = ?");
            ps.setInt(1, postId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void updateSnakeScore(UUID uuid, String name, int score) {
        try {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO snake_scores (uuid, name, high_score) VALUES (?, ?, ?) " +
                "ON CONFLICT(uuid) DO UPDATE SET high_score = MAX(high_score, excluded.high_score)"
            );
            ps.setString(1, uuid.toString());
            ps.setString(2, name);
            ps.setInt(3, score);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public int getSnakeHighScore(UUID uuid) {
        try {
            PreparedStatement ps = connection.prepareStatement("SELECT high_score FROM snake_scores WHERE uuid = ?");
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("high_score");
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public Connection getConnection() { return connection; }

    public void close() {
        try { if (connection != null && !connection.isClosed()) connection.close(); }
        catch (SQLException ignored) {}
    }
}
